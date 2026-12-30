package yesman.epicfight.api.client.camera;

import com.mojang.datafixers.util.Pair;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;


import org.apache.commons.lang3.mutable.MutableBoolean;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import yesman.epicfight.api.animation.property.MoveCoordFunctions;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.client.animation.AnimationSubFileReader;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.camera.*;
import yesman.epicfight.api.client.input.InputManager;
import yesman.epicfight.api.client.input.action.EpicFightInputAction;
import yesman.epicfight.api.client.input.action.MinecraftInputAction;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.client.events.engine.RenderEngine;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.config.ClientConfig;
import yesman.epicfight.network.EpicFightNetworkManager;
import yesman.epicfight.network.client.CPSetPlayerTarget;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.EntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.CapabilityItem.ZoomInType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;


/// Provides access to Epic Fight's camera and third-person systems, including
/// lock-on functionality, zoom controls, camera rotation, and entity focusing.
///
/// This API can be used to integrate with Epic Fight's custom third-person
/// camera or by addons to extend its functionality, modify camera variables,
/// and provide explicit support for directional animations (e.g., fixing
/// first-person view while climbing ladders).
public final class EpicFightCameraAPI {
    private static final EpicFightCameraAPI INSTANCE = new EpicFightCameraAPI();
    private static final int MAX_ZOOM_TICK = 8;
    private static final Vector3f CAMERA_ROTATION_EULER = new Vector3f();
    private static final OpenMatrix4f PLAYER_ROTATION = new OpenMatrix4f();

    public static EpicFightCameraAPI getInstance() {
        return INSTANCE;
    }

    private final Minecraft minecraft;
    private final Set<ItemUseAnimation> tpsItemAnimations = Set.of(ItemUseAnimation.BLOCK, ItemUseAnimation.BOW,
        ItemUseAnimation.SPEAR, ItemUseAnimation.TRIDENT, ItemUseAnimation.CROSSBOW);

    // Camera zoom parameters to activate the cemera TPS position in third-person back
    private boolean zoomingIn;
    private int zoomTick = 0;
    private int zoomOutDelay = 0;

    // Camera rotations for TPS mode and lock-on
    private float cameraXRotO;
    private float cameraXRot;
    private float cameraYRotO;
    private float cameraYRot;
    private boolean couplingYRot;
    @Nullable
    private LocalPlayer cameraOwner;

    // First-person view limit
    private float fpvXRotO;
    private float fpvXRot;
    private float fpvYRotO;
    private float fpvYRot;
    private int fpvLerpTick = -1;
    private int maxFpvLerpTick;

    /// Temporary storage for crosshair destination in TPS mode
    ///
    /// This field directly injects to [Minecraft#hitResult] in each frame when TPS mode is activated
    @Nullable
    private HitResult crosshairHitResult;

    /// An entity targeted by the crosshair
    ///
    /// This doesn't replace [Minecraft#crosshairPickEntity] since their usages are disparate
    ///
    /// Entities picked by [#crosshairHitResult] filtered by [#predicateFocusableEntity]
    @Nullable
    private LivingEntity focusingEntity;

    // Camera lock-on
    private boolean lockingOnTarget;
    private double accumulatedX;
    private int quickShiftDelay;

    // Singleton
    private EpicFightCameraAPI() {
        this.minecraft = Minecraft.getInstance();
    }

    @ApiStatus.Internal
    public void resetForLevelChange() {
        this.cameraOwner = null;
        this.crosshairHitResult = null;
        this.focusingEntity = null;
        this.lockingOnTarget = false;
        this.couplingYRot = false;
        this.accumulatedX = 0;
        this.quickShiftDelay = 0;
        this.zoomingIn = false;
        this.zoomTick = 0;
        this.zoomOutDelay = 0;
        this.fpvLerpTick = -1;
    }

    /// Returns if the camera is TPS mode
    /// When zooming ranged weapons or TPS mode is turned on by config
    public boolean isTPSMode() {
        if (this.minecraft.options.getCameraType() == CameraType.THIRD_PERSON_BACK && ClientConfig.getTpsActivationType().shouldSwitch(this)) {
            ActivateTPSCamera event = new ActivateTPSCamera(this);
            EpicFightClientEventHooks.Camera.ACTIVATE_TPS_CAMERA.post(event);
            return !event.isCanceled();
        }

        return false;
    }

    public boolean isFirstPerson() {
        return this.minecraft.options.getCameraType() == CameraType.FIRST_PERSON;
    }

    public boolean isZooming() {
        return this.zoomTick > 0;
    }

    public int zoomCount() {
        return this.zoomTick;
    }

    public void zoomIn() {
        if (!this.zoomingIn) {
            this.zoomingIn = true;
            this.zoomTick = this.zoomTick == 0 ? 1 : this.zoomTick;
        }
    }

    public void zoomOut(int zoomOutTicks) {
        if (this.zoomingIn) {
            this.zoomingIn = false;
            this.zoomOutDelay = zoomOutTicks;
        }
    }

    public float getCameraXRotO() {
        return this.cameraXRotO;
    }

    public float getCameraYRotO() {
        return this.cameraYRotO;
    }

    public float getCameraXRot() {
        return this.cameraXRot;
    }

    public float getCameraYRot() {
        return this.cameraYRot;
    }

    public void setCameraXRot(float xRot) {
        this.cameraXRot = xRot;
    }

    public void setCameraYRot(float yRot) {
        this.cameraYRot = yRot;
    }

    public void setCameraRotations(float xRot, float yRot, boolean syncOld) {
        this.cameraXRot = xRot;
        this.cameraYRot = yRot;

        if (syncOld) {
            this.cameraXRotO = this.cameraXRot;
            this.cameraYRotO = this.cameraYRot;
        }
    }

    /// You can manually couple the player look vector into the camera's
    ///
    /// This is a scoped state that developers have to call decoupling method again, or the player
    /// will look at the crosshair forever.
    ///
    /// Alternatively, if you want to focus the player to crosshair for specific item use, you can
    /// consider registering [EpicFightClientEventHooks.Camera#ITEM_USED_WHEN_DECOUPLED] for better maintenance
    ///
    /// @param flag 	whether the player should follow the camera view
    public void setCouplingState(boolean flag) {
        if (this.isTPSMode()) {
            this.couplingYRot = flag;
        } else {
            this.couplingYRot = true;
        }
    }

    /// Returns the player-camera coupling state
    public boolean getCouplingState() {
        return this.couplingYRot;
    }

    /// Returns the x rotation of the forward vector of the camera
    public float getForwardXRot() {
        return this.isTPSMode() ? this.cameraXRot : this.minecraft.player.getXRot();
    }

    /// Returns the y rotation of the forward vector of the camera
    public float getForwardYRot() {
        return this.isTPSMode() ? this.cameraYRot : this.minecraft.player.getYRot();
    }

    /// Fixes the first-person rotation to destination with a given lerping time
    /// Normally used to center the first-person angle defined in [AnimationSubFileReader.PovSettings.ViewLimit]
    public void fixFpvRotation(float xRot, float yRot, int lerpTick) {
        if (this.minecraft.player == null) return;

        this.fpvXRotO = Mth.wrapDegrees(this.minecraft.player.getXRot());
        this.fpvXRot = Mth.wrapDegrees(xRot);
        this.fpvYRotO = Mth.wrapDegrees(this.minecraft.player.getYRot());
        this.fpvYRot = Mth.wrapDegrees(yRot);
        this.fpvLerpTick = lerpTick;
        this.maxFpvLerpTick = lerpTick;
    }

    public float getLerpedFpvXRot(float partialTick) {
        float delta = ((this.fpvLerpTick / (float)this.maxFpvLerpTick) + (1.0F - partialTick) * (1.0F / 5.0F));
        return Mth.rotLerp(delta, this.fpvXRot, this.fpvXRotO);
    }

    public float getLerpedFpvYRot(float partialTick) {
        float delta = ((this.fpvLerpTick / (float)this.maxFpvLerpTick) + (1.0F - partialTick) * (1.0F / 5.0F));
        return Mth.rotLerp(delta, this.fpvYRot, this.fpvYRotO);
    }

    public boolean isLerpingFpv() {
        return this.fpvLerpTick > -1;
    }

    @Nullable
    public HitResult getCrosshairHitResult() {
        return this.crosshairHitResult;
    }

    @Nullable
    public LivingEntity getFocusingEntity() {
        return this.focusingEntity;
    }

    public Minecraft getMinecraft() {
        return this.minecraft;
    }

    /// Activates or deactivates camera lock-on to the entity that is focused by crosshair scan.
    public void setLockOn(boolean flag) {
        if (this.lockingOnTarget == flag) {
            return;
        }

        boolean newlyFoundFocusingEntity = false;

        // Search a next target when trying to lock there is no focusing entity
        if (flag && this.focusingEntity == null) {
            newlyFoundFocusingEntity = this.setNextLockOnTarget(0, false, false);
        }

        if (!flag || this.focusingEntity != null) {
            boolean eventCanceled;

            if (flag) {
                LockOnEvent.Start lockOnEvent = new LockOnEvent.Start(this, this.focusingEntity);
                EpicFightClientEventHooks.Camera.LOCK_ON_START.post(lockOnEvent);
                eventCanceled = lockOnEvent.isCanceled();

                if (eventCanceled && newlyFoundFocusingEntity) {
                    this.setFocusingEntity(null);
                }
            } else {
                LockOnEvent.Release lockOnEvent = new LockOnEvent.Release(this, this.focusingEntity);
                EpicFightClientEventHooks.Camera.LOCK_ON_RELEASED.post(lockOnEvent);
                eventCanceled = lockOnEvent.isCanceled();
            }

            if (!eventCanceled) {
                this.lockingOnTarget = flag;
            }

            if (flag && newlyFoundFocusingEntity) {
                this.sendTargeting(this.focusingEntity);
            }

            // Sycn the camera rotation according to the camera mode
            if (!this.isTPSMode()) {
                if (!flag) {
                    this.minecraft.player.setXRot(this.cameraXRot);
                } else {
                    this.setCameraRotations(this.minecraft.player.getXRot(), this.minecraft.player.getYRot(), true);
                }
            }
        }
    }

    public void toggleLockOn() {
        this.setLockOn(!this.lockingOnTarget);
    }

    public boolean isLockingOnTarget() {
        return this.lockingOnTarget;
    }

    public int getFocusingEntityPickRange() {
        if (this.minecraft.player == null) return 0;

        return ClientConfig.entityFocusingRange;
    }

    public boolean setNextLockOnTarget(int direction) {
        return this.setNextLockOnTarget(direction, false, true);
    }

    /// Find a new target on the screen based on the direction
    ///
    /// @param direction 	            determines which direction it will start to find a new target
    /// 							    -1: right
    /// 							     1: left
    /// 							     0: not considering a direction
    /// @param necessarilyLockingOn 	whether it allows searching target when it's not locking
    /// @param sendChange			    whether it sends the switched focusing entity or not
    ///
    /// @return 				true when found new lock-on target, else false
    public boolean setNextLockOnTarget(int direction, boolean necessarilyLockingOn, boolean sendChange) {
        var player = this.minecraft.player;
        var level = this.minecraft.level;
        var camera = this.minecraft.gameRenderer.mainCamera();
        if ((!this.lockingOnTarget && necessarilyLockingOn) || player == null || level == null
            || !camera.isInitialized() || camera.entity() != player) {
            return false;
        }

        List<Entity> entitiesInLevel = new ArrayList<>();
        level.entitiesForRendering().forEach(entitiesInLevel::add);
        Vec3 cameraPosition = camera.position();
        Matrix4f projection = camera.getViewRotationProjectionMatrix(new Matrix4f());
        double range = this.getFocusingEntityPickRange();
        double rangeSqr = range * range;
        float partialTick = camera.getCameraEntityPartialTicks(this.minecraft.getDeltaTracker());
        Frustum frustum = yesman.epicfight.client.renderer.EpicFightFrustumHolder.get();
        Optional<Pair<LivingEntity, Float>> next = entitiesInLevel.stream()
            .filter(entity -> this.predicateFocusableEntity(entity)
                && (entity != this.focusingEntity)
                && entity.distanceToSqr(player) < rangeSqr
                && (frustum == null || entity.hasIndirectPassenger(player)
                    || this.minecraft.getEntityRenderDispatcher().shouldRender(entity, frustum,
                        cameraPosition.x, cameraPosition.y, cameraPosition.z, partialTick))
                && MathUtils.canBeSeen(entity, player, range))
            .map(entity -> {
                var relative = entity.getBoundingBox().getCenter().subtract(cameraPosition);
                var clip = new Vector4f((float) relative.x, (float) relative.y, (float) relative.z, 1).mul(projection);
                // The public direction argument uses positive values for screen-left.
                float horizontal = clip.w > 0 ? -clip.x / clip.w : Float.NaN;
                return Pair.of((LivingEntity) entity, horizontal);
            })
            .filter(pair -> Math.abs(pair.getSecond()) <= 1
                && (direction == 0 || Math.signum(pair.getSecond()) == Math.signum(direction)))
            .min((first, second) -> Float.compare(Math.abs(first.getSecond()), Math.abs(second.getSecond())));

        next.ifPresent(pair -> {
            this.setFocusingEntity(pair.getFirst());
            if (sendChange) {
                this.sendTargeting(pair.getFirst());
            }
        });

        return next.isPresent();
    }

    /// Aligns the player's look to have same rotations as camera
    /// @param noInterpolation	 resets old rotation values to new rotations
    /// @param syncBodyRot       whether tosync body rotation too. if you want natural movement give it false
    /// @param syncToServer      whether to send a packet to synchronize rotations right away, consider not to send
    ///                          packets if you call this method in each tick for optimized networking
    public void alignPlayerLookToCameraRotation(boolean noInterpolation, boolean syncBodyRot, boolean syncToServer) {
        if (this.minecraft.player == null) return;

        this.minecraft.player.setXRot(this.cameraXRot);
        this.minecraft.player.setYRot(this.cameraYRot);
        this.minecraft.player.setYHeadRot(this.cameraYRot);
        if (syncBodyRot) this.minecraft.player.setYBodyRot(this.cameraYRot);

        if (noInterpolation) {
            this.minecraft.player.xRotO = this.cameraXRot;
            this.minecraft.player.yRotO = this.cameraYRot;
            this.minecraft.player.yHeadRotO = this.cameraYRot;
            if (syncBodyRot) this.minecraft.player.yBodyRotO = this.cameraYRot;
        }

        if (syncToServer) {
            this.minecraft.player.connection.send(
                new ServerboundMovePlayerPacket.Rot(
                    this.cameraYRot,
                    this.cameraXRot,
                    this.minecraft.player.onGround(),
                    this.minecraft.player.horizontalCollision
                )
            );
        }
    }

    /// Sets the player to look at the crosshair's destination
    ///
    /// Comapred to [#alignPlayerLookToCameraRotation], this method makes the player to look at the crosshair so
    /// there will be a decouple if the desination of the camera is too close.
    ///
    /// Consider using [#alignPlayerLookToCameraRotation] if you just want to couple the player rotation with the
    /// camera.
    ///
    /// @param noInterpolation	 resets old rotation values to new rotations
    /// @param syncBodyRot       whether tosync body rotation too. if you want natural movement give it false
    /// @param syncToServer      whether to send a packet to synchronize rotations right away, consider not sending
    ///                          packets if you call this method in each tick for optimized networking
    public void alignPlayerLookToCrosshair(boolean noInterpolation, boolean syncBodyRot, boolean syncToServer) {
        if (this.minecraft.player == null) return;

        // If crosshairHitResult is null, aligns to camera rotation
        if (this.crosshairHitResult == null) {
            this.alignPlayerLookToCameraRotation(noInterpolation, syncBodyRot, syncToServer);
            return;
        }

        Vec3 fromEyeToDest = this.crosshairHitResult.getLocation().subtract(this.minecraft.player.getEyePosition());
        float xRot = (float)MathUtils.getXRotOfVector(fromEyeToDest);
        float yRot = (float)MathUtils.getYRotOfVector(fromEyeToDest);

        this.minecraft.player.setXRot(xRot);
        this.minecraft.player.setYRot(yRot);
        this.minecraft.player.setYHeadRot(yRot);
        if (syncBodyRot) this.minecraft.player.setYBodyRot(yRot);

        if (noInterpolation) {
            this.minecraft.player.xRotO = xRot;
            this.minecraft.player.yRotO = yRot;
            this.minecraft.player.yHeadRotO = yRot;
            if (syncBodyRot) this.minecraft.player.yBodyRotO = yRot;
        }

        if (syncToServer) {
            this.minecraft.player.connection.send(
                new ServerboundMovePlayerPacket.Rot(
                    yRot,
                    xRot,
                    this.minecraft.player.onGround(),
                    this.minecraft.player.horizontalCollision
                )
            );
        }
    }

    /// Returns a rotated movement vector for @param relative, scaled by @param magnitude
    public Vec3 getRelativeMove(Vec3 relative, float magnitude) {
        return Entity.getInputVector(relative, magnitude, this.isTPSMode() && !this.lockingOnTarget ? this.cameraYRot : this.minecraft.player.getYRot());
    }

    /// Returns whether apply the entity outliner for current target & player's next behavior
    /// Appearing outline means the player will do Epic Fight attack instead of vanilla swings to hit entities or break blocks
    public boolean shouldHighlightTarget(@NotNull Entity entity) {
        // Checks the giant rule for target entity outline: config option, in-game state, and focusing entity
        if (!ClientConfig.enableTargetEntityGuide || this.minecraft.player == null || (entity != this.focusingEntity)) return false;

        /// When the outline is disabled by [EntityPatch#isOutlineVisible]
        if (!EpicFightCapabilities.getUnparameterizedEntityPatch(entity, EntityPatch.class).map(entitypatch -> entitypatch.isOutlineVisible(this.minecraft.player)).orElse(false)) {
            return false;
        }

        // When lock-on is activated, always apply the outliner
        if (this.lockingOnTarget) {
            return true;
        }

        // Resolve the active combat item across both hands so the outliner rule (and the
        // implicit "this player is in combat stance, treat block hits as attack targets")
        // covers offhand-only mirror mode too.
        net.minecraft.world.item.ItemStack combatItem;
        if (ClientConfig.combatCategorizedItems.contains(this.minecraft.player.getMainHandItem().getItem())) {
            combatItem = this.minecraft.player.getMainHandItem();
        } else if (ClientConfig.combatCategorizedItems.contains(this.minecraft.player.getOffhandItem().getItem())) {
            combatItem = this.minecraft.player.getOffhandItem();
        } else {
            combatItem = net.minecraft.world.item.ItemStack.EMPTY;
        }

        if (!combatItem.isEmpty()) {
            BlockHitResult blockHitResult = RenderEngine.asBlockHitResult(this.minecraft.hitResult);

            // For the combat preferred items, checks if the holding item is the fastest tool to dig the block (e.g. sword <=> cobweb block)
            if (blockHitResult != null) {
                BlockPos bp = ((BlockHitResult)this.minecraft.hitResult).getBlockPos();
                BlockState bs = this.minecraft.level.getBlockState(bp);
                return !combatItem.canDestroyBlock(bs, this.minecraft.player.level(), bp, this.minecraft.player) || !combatItem.isCorrectToolForDrops(bs);
            }

            return true;
        } else {
            // if hit result is not a block (missed or entity)
            return RenderEngine.hitResultNotEquals(this.minecraft.hitResult, HitResult.Type.BLOCK);
        }
    }

    /// This method called when camera turns both in first-person and thrid-person.
    /// @return whether cancel the classic turn that rotates player head and camera at the same time
    @ApiStatus.Internal
    public boolean turnCamera(double dy, double dx) {
        if (this.minecraft.player == null || this.minecraft.getCameraEntity() != this.minecraft.player) {
            return false;
        }

        MutableBoolean cancel = new MutableBoolean(false);

        EpicFightCapabilities.getUnparameterizedEntityPatch(this.minecraft.player, LocalPlayerPatch.class).ifPresent(playerpatch -> {
            cancel.setValue(this.isTPSMode() || this.lockingOnTarget);

            if (cancel.booleanValue()) {
                float modifier = !this.lockingOnTarget || InputManager.isActionActive(EpicFightInputAction.LOCK_ON_SHIFT_FREELY) ? 0.15F : (ClientConfig.lockOnSnapping ? 0.005F : 0.0F);
                this.setCameraRotations(Math.clamp(this.cameraXRot + (float)dx * modifier, -90.0F, 90.0F), this.cameraYRot + (float)dy * modifier, false);

                if (ClientConfig.lockOnSnapping && this.quickShiftDelay <= 0) {
                    this.accumulatedX += -dy * 0.15F;

                    if (Math.abs(this.accumulatedX) > 20.0D && this.lockingOnTarget) {
                        this.setNextLockOnTarget(Mth.sign(this.accumulatedX), true, true);
                        this.accumulatedX = 0.0D;
                        this.quickShiftDelay = 4;
                    }
                }

                this.accumulatedX *= 0.98D;
            }
        });

        return cancel.booleanValue();
    }

    /// An update task that is conducted before the client tick starts
    @ApiStatus.Internal
    public void preClientTick() {
        this.cameraXRotO = this.cameraXRot;
        this.cameraYRotO = this.cameraYRot;

        // Process zoom tick for ranged weapons to locate camera at TPS position
        if (this.zoomTick > 0) {
            // Removes zoom out standby tick first
            if (this.zoomOutDelay > 0) {
                this.zoomOutDelay--;
            } else {
                this.zoomTick += this.zoomingIn ? 1 : - 1;
                this.zoomTick = Math.min(MAX_ZOOM_TICK, this.zoomTick);
            }
        }

        if (this.quickShiftDelay > 0) --this.quickShiftDelay;
    }

    /// An update task that is conducted after the client tick ends, where all the player states are updated
    @ApiStatus.Internal
    public void postClientTick() {
        if (this.minecraft.isPaused() || this.minecraft.player == null) return;

        EpicFightCapabilities.getUnparameterizedEntityPatch(this.minecraft.player, LocalPlayerPatch.class).ifPresent(playerpatch -> {
            // Handle camera zoom in/out
            CapabilityItem mainhandItemCap = playerpatch.getAdvancedHoldingItemCapability(InteractionHand.MAIN_HAND);
            CapabilityItem offhandItemCap = playerpatch.getAdvancedHoldingItemCapability(InteractionHand.OFF_HAND);
            CapabilityItem.ZoomInType rangeWeaponZoomInType =
                mainhandItemCap.isEmpty() || mainhandItemCap.getZoomInType() == ZoomInType.NONE
                    ? offhandItemCap.getZoomInType() : mainhandItemCap.getZoomInType();

            switch (rangeWeaponZoomInType) {
                case ALWAYS -> {
                    this.zoomIn();
                }
                case USE_TICK -> {
                    if (playerpatch.getOriginal().getUseItemRemainingTicks() > 0) {
                        this.zoomIn();
                    } else {
                        this.zoomOut(8);
                    }
                }
                case AIMING -> {
                    if (playerpatch.getClientAnimator().isAiming()) {
                        this.zoomIn();
                    } else {
                        this.zoomOut(8);
                    }
                }
                case CUSTOM -> {} //Zoom manually handled
                default -> {
                    this.zoomOut(1);
                }
            }
        });

        // Calculate camera based ray trace result
        double pickRange = this.minecraft.options.renderDistance().get() * 16.0D;
        Camera mainCamera = this.minecraft.gameRenderer.mainCamera();
        Vec3 cameraPos = mainCamera.position();
        Vec3 lookVec = new Vec3(mainCamera.forwardVector());
        LocalPlayer localPlayer = this.minecraft.player;
        if (!mainCamera.isInitialized() || mainCamera.entity() != localPlayer) {
            this.crosshairHitResult = null;
            return;
        }

        Vec3 blockRayEnd = cameraPos.add(lookVec.scale(pickRange));
        this.crosshairHitResult = localPlayer.level().clip(new ClipContext(cameraPos, blockRayEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, localPlayer));

        int focusingRange = this.getFocusingEntityPickRange();
        double entityRangeSqr = Math.min(this.crosshairHitResult.getLocation().distanceToSqr(cameraPos), (double) focusingRange * focusingRange);
        Vec3 entityRayEnd = cameraPos.add(lookVec.scale(Math.sqrt(entityRangeSqr)));
        AABB searchBox = new AABB(cameraPos, entityRayEnd).inflate(1);
        EntityHitResult entityHitResult = ProjectileUtil.getEntityHitResult(localPlayer, cameraPos, entityRayEnd,
            searchBox, entity -> !entity.isSpectator() && entity.isPickable(), entityRangeSqr);

        if (entityHitResult != null) {
            this.crosshairHitResult = entityHitResult;

            if ((entityHitResult.getEntity() != this.focusingEntity)) {
                if (entityHitResult.getEntity() instanceof LivingEntity livingentity) {
                    if (!(entityHitResult.getEntity() instanceof ArmorStand) && (!this.lockingOnTarget || InputManager.isActionActive(EpicFightInputAction.LOCK_ON_SHIFT_FREELY))) {
                        this.setFocusingEntity(livingentity);
                    }
                } else if (entityHitResult.getEntity() instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragonPart enderDragonPart) {
                    Entity parent = enderDragonPart.parentMob;

                    if (parent instanceof LivingEntity parentLivingEntity && (!this.lockingOnTarget || InputManager.isActionActive(EpicFightInputAction.LOCK_ON_SHIFT_FREELY))) {
                        this.setFocusingEntity(parentLivingEntity);
                    }
                } else {
                    this.setLockOn(false);
                    this.setFocusingEntity(null);
                }

                if (this.focusingEntity != null) {
                    this.sendTargeting(this.focusingEntity);
                }
            }
        }

        boolean tpsMode = this.isTPSMode();

        if (tpsMode) {
            Vec3 view = new Vec3(mainCamera.forwardVector());

            // If the hit result is in front of the player based on to camera, set missed.
            if (view.dot(this.crosshairHitResult.getLocation().subtract(localPlayer.getEyePosition()).normalize()) < -0.1D) {
                this.crosshairHitResult = BlockHitResult.miss(cameraPos.add(lookVec.x * 50.0D, lookVec.y * 50.0D, lookVec.z * 50.0D), Direction.UP, BlockPos.ZERO);

                if (!this.lockingOnTarget && this.focusingEntity != null) {
                    this.setFocusingEntity(null);
                    this.sendTargeting(null);
                }
            }

            // If the ray target is in front of the player based on to camera, set missed.
            if (this.focusingEntity != null) {
                double dot = view.dot(this.focusingEntity.getEyePosition().subtract(localPlayer.getEyePosition()));

                if (dot < -0.1D) {
                    if (!this.lockingOnTarget) {
                        this.setFocusingEntity(null);
                        this.sendTargeting(null);
                    }
                }
            }
        }

        // Tick the target entity
        if (this.focusingEntity != null) {
            if (this.lockingOnTarget && !this.focusingEntity.isAlive()) {
                boolean releaseLockOn = !ClientConfig.lockOnSnapping || !this.setNextLockOnTarget(0, true, true);

                // Searches a new lock-on target when current target is dead
                if (releaseLockOn) {
                    this.setLockOn(false);
                }
            } else {
                double distance = this.minecraft.player.distanceToSqr(this.focusingEntity.position());
                double maxLockOnDistance = focusingRange * focusingRange;

                if (
                    // Target is invisible
                    this.focusingEntity.isInvisibleTo(localPlayer) ||
                        // Distance too far
                        distance > maxLockOnDistance ||
                        // Has no line of sight
                        !MathUtils.canBeSeen(this.focusingEntity, localPlayer, focusingRange) ||
                        // Angle between look vec and to target too wide
                        !this.lockingOnTarget &&
                            this.focusingEntity.position().subtract(mainCamera.position()).normalize() // camera position -> focusing entity feet
                                .dot(new Vec3(mainCamera.forwardVector())) < Mth.clampedLerp(0.8D, 0.96D, Mth.inverseLerp(Math.clamp(distance, 9.0D, 64.0D), 9.0D, 64.0D))
                ) {
                    if (this.lockingOnTarget) {
                        this.setLockOn(false);
                    }

                    this.setFocusingEntity(null);
                    this.sendTargeting(null);
                }
            }
        }

        if (this.isFirstPerson() && this.isLerpingFpv()) {
            this.fpvLerpTick--;

            // When lerping ends, sync the player rotation to lerping destination
            if (!this.isLerpingFpv()) {
                this.minecraft.player.setXRot(this.fpvXRot);
                this.minecraft.player.setYRot(this.fpvYRot);
            }
        } else if (!this.isTPSMode() && !this.lockingOnTarget) {
            // Sync camera rotation when camera coupled to player's view
            this.cameraXRot = this.minecraft.player.getXRot();
            this.cameraYRot = this.minecraft.player.getYRot();
        } else {
            // We do assume playerpatch is never null, but check the null for the crash resistancy
            @Nullable
            LocalPlayerPatch playerpatch = EpicFightCapabilities.getEntityPatch(localPlayer, LocalPlayerPatch.class);
            float clamp = 30.0F;
            float desiredXRot = 0.0F;
            float desiredYRot = 0.0F;

            // Handle camera lock-on
            if (this.focusingEntity != null && this.lockingOnTarget && !this.isLerpingFpv() && !InputManager.isActionActive(EpicFightInputAction.LOCK_ON_SHIFT_FREELY)) {
                Vec3 lockEnd;
                Vec3 lockStart;

                if (tpsMode) {
                    double toTargetDistanceSqr = localPlayer.position().distanceToSqr(this.focusingEntity.position());

                    // Lerp the start and end location of the camera arm for lock-on based on the distance between the player and the focusing entity
                    lockStart = MathUtils.lerpVector(localPlayer.getEyePosition(), cameraPos, (float)Mth.clampedMap(toTargetDistanceSqr, 1.0F, 18.0F, 0.2F, 1.0F));
                    lockEnd = MathUtils.lerpVector(this.focusingEntity.getEyePosition(), this.focusingEntity.getBoundingBox().getCenter(), (float)Mth.clampedMap(toTargetDistanceSqr, 0.0F, 18.0F, 0.5F, 1.0F));
                } else {
                    lockStart = localPlayer.getEyePosition();
                    lockEnd = this.focusingEntity.getEyePosition();
                }

                Vec3 toTarget = lockEnd.subtract(lockStart);
                float xRot = (float)MathUtils.getXRotOfVector(toTarget);
                float yRot = (float)MathUtils.getYRotOfVector(toTarget);

                CameraType cameraType = this.minecraft.options.getCameraType();
                if (!cameraType.isFirstPerson()) xRot = Math.clamp(xRot, -clamp, clamp);
                xRot += (cameraType.isFirstPerson() || tpsMode ? 0.0F : 30.0F + xRot * 0.5F);

                float xLerp = Math.clamp(Mth.wrapDegrees(xRot - this.cameraXRot) * 0.4F, -clamp, clamp);
                float yLerp = Math.clamp(Mth.wrapDegrees(yRot - this.cameraYRot) * 0.4F, -clamp, clamp);
                Vec3 playerToTarget = lockEnd.subtract(localPlayer.getEyePosition());
                this.setCameraRotations(this.cameraXRot + xLerp, this.cameraYRot + yLerp, false);

                desiredXRot = (float)MathUtils.getXRotOfVector(playerToTarget);
                desiredYRot = (float)MathUtils.getYRotOfVector(playerToTarget);
            } else if (this.lockingOnTarget && InputManager.isActionActive(EpicFightInputAction.LOCK_ON_SHIFT_FREELY)) {
                desiredXRot = this.cameraXRot;
                desiredYRot = this.cameraYRot;
            } else if (tpsMode) { // Handle camera tps rotation
                CoupleTPSCamera coupleCameraEvent = this.predicateCouplingPlayer();
                boolean shouldCoupling = coupleCameraEvent.shouldCoupleCamera();

                // The player follows the camera look when the head rotation is not clamped by body rotation
                // This gives a slight control of the player's head within the allowed angles
                if (Mth.abs(Mth.wrapDegrees(this.cameraYRot - localPlayer.yBodyRot)) <= 51.0F || shouldCoupling) {
                    if (coupleCameraEvent.isOnlyMoving()) {
                        Vec2 movemoventPulse = localPlayer.input.getMoveVector();
                        desiredYRot = this.cameraYRot + (float)MathUtils.getYRotOfVector(new Vec3((double)movemoventPulse.x, 0.0D, (double)movemoventPulse.y));
                        // No head x rotation while moving in a modified direction from the camera looking
                        desiredXRot = desiredYRot == this.cameraYRot ? this.cameraXRot : 0.0F;
                    } else {
                        Vec3 toHitResult;

                        if (this.lockingOnTarget) {
                            toHitResult = this.focusingEntity.getEyePosition();
                        } else if (this.crosshairHitResult.getType() == HitResult.Type.MISS) {
                            // Determines lookscale based on x rotation for parabola-trajectory projectiles
                            double delta = Math.clamp(localPlayer.getXRot(), -30.0F, 0.0F) / -30.0F;
                            double lookVecScale = Mth.clampedLerp(30.0D, 75.0D, delta);
                            toHitResult = cameraPos.add(lookVec.scale(lookVecScale));
                        } else {
                            toHitResult = this.crosshairHitResult.getLocation();
                        }

                        toHitResult = toHitResult.subtract(localPlayer.getEyePosition());
                        desiredXRot = (float)MathUtils.getXRotOfVector(toHitResult);
                        desiredYRot = shouldCoupling ? (Math.abs(this.cameraXRot) > 80.0F ? this.cameraYRot : (float)MathUtils.getYRotOfVector(toHitResult)) : this.cameraYRot;
                    }
                } else {
                    desiredXRot = 0.0F;
                    desiredYRot = localPlayer.yBodyRot;
                    clamp = 15.0F;
                }
            }

            if (this.focusingEntity != null && this.lockingOnTarget) {
                LockOnEvent.Tick lockOnEventTick = new LockOnEvent.Tick(this, this.focusingEntity, desiredXRot, desiredYRot);
                EpicFightClientEventHooks.Camera.LOCK_ON_TICK.post(lockOnEventTick);
                desiredXRot = lockOnEventTick.getModifiedXRot();
                desiredYRot = lockOnEventTick.getModifiedYRot();
            }

            // Turns the player to desired rotation, based on the player state and camera setup
            if (
                (playerpatch == null || !playerpatch.getEntityState().turningLocked() || playerpatch.getEntityState().lookTarget()) &&
                (tpsMode || this.minecraft.options.getCameraType() == CameraType.THIRD_PERSON_BACK && this.lockingOnTarget)
            ) {
                float xDelta = Math.clamp(Mth.wrapDegrees(desiredXRot - localPlayer.getXRot()), -clamp, clamp);
                float yDelta = Math.clamp(Mth.wrapDegrees(desiredYRot - localPlayer.getYRot()), -clamp, clamp);
                localPlayer.setXRot(localPlayer.getXRot() + xDelta);
                localPlayer.setYRot(localPlayer.getYRot() + yDelta);
            }
        }
    }

    /// Prepares the combat camera before the native projection and culling run.
    @ApiStatus.Internal
    public BuildCameraTransform.Pre setupCamera(Camera camera, float partialTick) {
        var event = new BuildCameraTransform.Pre(this, camera, partialTick);
        var player = this.minecraft.player;
        if (player == null || camera.entity() != player) {
            event.cancel();
            return event;
        }

        if (this.cameraOwner != player) {
            this.cameraOwner = player;
            this.setCameraRotations(player.getXRot(), player.getYRot(), true);
        }

        EpicFightClientEventHooks.Camera.BUILD_TRANSFORM_PRE.post(event);
        if (event.isCanceled() || event.isVanillaCameraSetupCanceled()) {
            return event;
        }

        CameraType cameraType = this.minecraft.options.getCameraType();
        if (this.isTPSMode()) {
            float partialZoom = this.zoomTick == 0 ? 0 : Math.clamp(
                this.zoomTick + (this.zoomingIn ? partialTick : -partialTick), 0, MAX_ZOOM_TICK - 1);
            float blend = ClientConfig.getTpsActivationType() == ClientConfig.TPSActivationType.ON_AIMING
                ? partialZoom / (MAX_ZOOM_TICK - 1) : 1;
            float pitch = Mth.rotLerp(blend, player.getViewXRot(partialTick), Mth.rotLerp(partialTick, this.cameraXRotO, this.cameraXRot));
            float yaw = Mth.rotLerp(blend, player.getViewYRot(partialTick), Mth.rotLerp(partialTick, this.cameraYRotO, this.cameraYRot));
            var eye = cameraEyePosition(camera, player, partialTick);
            var shoulder = new Vec3(ClientConfig.cameraHorizontalLocation * .2, ClientConfig.cameraVerticalLocation * .2, 0)
                .yRot(-yaw * Mth.DEG_TO_RAD);
            double distance = ClientConfig.cameraZoom * .5 - partialZoom * .1;
            Vec3 desired = eye.add(shoulder).subtract(Vec3.directionFromRotation(pitch, yaw).scale(distance));

            if (blend < 1) {
                var vanilla = eye.subtract(Vec3.directionFromRotation(player.getViewXRot(partialTick), player.getViewYRot(partialTick))
                    .scale(followDistance(player)));
                desired = vanilla.lerp(desired, blend);
            }

            setCameraTransform(camera, yaw, pitch, CombatCameraCollision.clip(player, eye, desired));
            event.setVanillaCameraSetupCanceled(true);
        } else if (this.lockingOnTarget && this.focusingEntity != null) {
            if (cameraType == CameraType.THIRD_PERSON_BACK) {
                float pitch = Mth.rotLerp(partialTick, this.cameraXRotO, this.cameraXRot);
                float yaw = Mth.rotLerp(partialTick, this.cameraYRotO, this.cameraYRot);
                var eye = cameraEyePosition(camera, player, partialTick);
                var destination = eye.subtract(Vec3.directionFromRotation(pitch, yaw).scale(followDistance(player)));
                setCameraTransform(camera, yaw, pitch, CombatCameraCollision.clip(player, eye, destination));
                event.setVanillaCameraSetupCanceled(true);
            } else if (cameraType.isFirstPerson()) {
                if (!InputManager.isActionActive(EpicFightInputAction.LOCK_ON_SHIFT_FREELY)) {
                    player.setXRot(Mth.rotLerp(partialTick, this.cameraXRotO, this.cameraXRot));
                    player.setYRot(Mth.rotLerp(partialTick, this.cameraYRotO, this.cameraYRot));
                } else {
                    this.cameraXRot = player.getXRot();
                    this.cameraYRot = player.getYRot();
                }
            }
        }
        return event;
    }

    private static Vec3 cameraEyePosition(Camera camera, LocalPlayer player, float partialTick) {
        return player.getPosition(partialTick).add(0, Mth.lerp(partialTick, camera.eyeHeightOld, camera.eyeHeight), 0);
    }

    private static double followDistance(LocalPlayer player) {
        double distance = player.getScale() * player.getAttributeValue(Attributes.CAMERA_DISTANCE);
        if (player.getVehicle() instanceof LivingEntity mount) {
            distance = Math.max(distance, mount.getScale() * mount.getAttributeValue(Attributes.CAMERA_DISTANCE));
        }
        return distance;
    }

    private static void setCameraTransform(Camera camera, float yaw, float pitch, Vec3 position) {
        camera.setRotation(yaw, pitch);
        camera.setPosition(position.x, position.y, position.z);
    }

    /// First person camera correction (ported from NeoForge ComputeCameraAnglesEvent)
    /// Must be called AFTER vanilla camera setup so it can modify the final camera state
    @ApiStatus.Internal
    public void computeCameraAngles(Camera camera, float partialTick) {
        if (ClientConfig.enableFirstPersonCameraMove && this.minecraft.options.getCameraType().isFirstPerson()) {
            LocalPlayerPatch playerpatch = EpicFightCapabilities.ClientModule.getCachedLocalPlayerPatch();

            if (playerpatch != null && playerpatch.isEpicFightMode() && !playerpatch.getFirstPersonLayer().isOff()) {
                if (this.isLerpingFpv()) {
                    float xRot = this.getLerpedFpvXRot(partialTick);
                    float yRot = this.getLerpedFpvYRot(partialTick);
                    camera.entity().setXRot(xRot);
                    camera.entity().setYRot(yRot);
                    camera.setRotation(yRot, xRot);
                } else {
                    AnimationSubFileReader.PovSettings.ViewLimit viewLimit = playerpatch.getPovSettings().viewLimit();

                    if (viewLimit != null) {
                        float pitch = camera.xRot();
                        float yaw = camera.yRot();
                        float clampedXRot = Math.clamp(pitch, viewLimit.xRotMin(), viewLimit.xRotMax());
                        float bodyY = MathUtils.findNearestRotation(yaw, playerpatch.getYRot());
                        float clampedYRot = Math.clamp(yaw, bodyY + viewLimit.yRotMin(), bodyY + viewLimit.yRotMax());

                        if (Float.compare(clampedXRot, pitch) != 0 || Float.compare(clampedYRot, yaw) != 0) {
                            this.fixFpvRotation(clampedXRot, playerpatch.getYRot(), 5);
                        }
                    }
                }

                if (playerpatch.hasCameraAnimation()) {
                    float time = Mth.lerp(partialTick, playerpatch.getFirstPersonLayer().animationPlayer.getPrevElapsedTime(), playerpatch.getFirstPersonLayer().animationPlayer.getElapsedTime());
                    JointTransform cameraTransform;

                    if (playerpatch.getFirstPersonLayer().animationPlayer.getAnimation().get().isLinkAnimation() || playerpatch.getPovSettings() == null) {
                        cameraTransform = playerpatch.getFirstPersonLayer().getLinkCameraTransform().getInterpolatedTransform(time);
                    } else {
                        cameraTransform = playerpatch.getPovSettings().cameraTransform().getInterpolatedTransform(time);
                    }

                    float xRot = playerpatch.getOriginal().getXRot();
                    float yRot = playerpatch.getOriginal().getYRot();

                    Vec3f translation = OpenMatrix4f.transform3v(OpenMatrix4f.ofRotationDegree(yRot, Vec3f.Y_AXIS, PLAYER_ROTATION).rotate(xRot, Vec3f.X_AXIS), cameraTransform.translation(), null);
                    Quaternionf rot = cameraTransform.rotation();
                    rot.getEulerAnglesXYZ(CAMERA_ROTATION_EULER);

                    CAMERA_ROTATION_EULER.x = (float)Math.toDegrees(CAMERA_ROTATION_EULER.x);
                    CAMERA_ROTATION_EULER.y = (float)Math.toDegrees(CAMERA_ROTATION_EULER.y);
                    CAMERA_ROTATION_EULER.z = (float)Math.toDegrees(CAMERA_ROTATION_EULER.z);

                    camera.move(translation.x, translation.y, translation.z);
                    camera.setRotation(camera.yRot() + CAMERA_ROTATION_EULER.y, camera.xRot() + CAMERA_ROTATION_EULER.x);
                }
            }
        }
    }
    @ApiStatus.Internal
    public void fireCameraBuildPost(Camera camera, float partialTick) {
        EpicFightClientEventHooks.Camera.BUILD_TRANSFORM_POST.post(new BuildCameraTransform.Post(this, camera, partialTick));
    }

    /// Returns a new basis for [LivingEntity#yRotHead] instead of coupling it to [Entity#getYRot].
    ///
    /// The `player` argument must be a [LocalPlayer].
    ///
    /// This method takes a [Player] instead of [LocalPlayer] because casting
    /// to the client-only [LocalPlayer] inside a mixin (e.g., in [LivingEntity])
    /// would crash a dedicated server when the class loader resolves that client-only type.
    @ApiStatus.Internal
    public float getYRotForHead(Player player) {
        if (!player.isLocalPlayer()) {
            throw new IllegalArgumentException("Must pass a LocalPlayer to getYRotForHead(Player)");
        }

        if (!this.isTPSMode()) {
            return player.getYRot();
        }

        CoupleTPSCamera coupleCamera = this.predicateCouplingPlayer();

        if (coupleCamera.shouldCoupleCamera()) {
            return coupleCamera.isOnlyMoving() ? player.getYRot() : this.cameraYRot;
        } else {
            return Mth.abs(Mth.wrapDegrees(this.cameraYRot - player.yBodyRot)) <= 51.0F ? this.cameraYRot : player.getYRot();
        }
    }

    @ApiStatus.Internal
    public void onItemUseEvent(Player player, PlayerPatch<?> playerpatch, ItemStack itemstack, InteractionHand hand) {
        if (this.isTPSMode()) EpicFightClientEventHooks.Camera.ITEM_USED_WHEN_DECOUPLED.post(new ItemUsedInDecoupledCamera(this, player, playerpatch, itemstack, hand));
    }

    /// Sets the currently focuing entity picked by crosshair
    ///
    /// A focused entity has outline and twists [MoveCoordFunctions] based on the distance
    ///
    /// Focused entity must be a hurable target
    private void setFocusingEntity(LivingEntity entity) {
        if (this.predicateFocusableEntity(entity)) {
            this.focusingEntity = entity;
        } else {
            this.focusingEntity = null;
        }
    }

    private boolean predicateFocusableEntity(Entity entity) {
        return entity instanceof LivingEntity livingEntity && !entity.isSpectator() && entity.isPickable() && entity.isAlive() && (entity != this.minecraft.player) && this.minecraft.player.canAttack(livingEntity);
    }

    private CoupleTPSCamera predicateCouplingPlayer() {
        // We do assume playerpatch is never null, but check the null for the crash resistancy
        @Nullable
        LocalPlayerPatch playerpatch = EpicFightCapabilities.getEntityPatch(this.minecraft.player, LocalPlayerPatch.class);

        CoupleTPSCamera coupleTPSCameraEvent = new CoupleTPSCamera(
            this,
            InputManager.getInputState(this.minecraft.player.input).getMoveVector().lengthSquared() > 0.0F,                             // When moving
            InputManager.isActionActive(MinecraftInputAction.ATTACK_DESTROY),                                                           // When pressing left button
            this.minecraft.player.isUsingItem() && tpsItemAnimations.contains(this.minecraft.player.getUseItem().getUseAnimation()),    // When using an item with pre-defined use animations
            this.isZooming(),                                                                                                           // When zooming
            (playerpatch == null || playerpatch.isHoldingAny()),                                                                        // When holding a skill
            this.couplingYRot                                                                                                           // When the player rotation is manually coupled
        );

        EpicFightClientEventHooks.Camera.COUPLE_CAMERA.post(coupleTPSCameraEvent);

        return coupleTPSCameraEvent;
    }

    private void sendTargeting(@Nullable LivingEntity target) {
        EpicFightNetworkManager.sendToServer(new CPSetPlayerTarget(target == null ? -1 : target.getId()));
    }
}
