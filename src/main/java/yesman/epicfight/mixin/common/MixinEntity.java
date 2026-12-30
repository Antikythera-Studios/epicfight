package yesman.epicfight.mixin.common;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.Animator;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.impl.VanillaEntityEventHooks;
import yesman.epicfight.api.event.types.entity.EntityRemovedEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.IEpicFightEntityPatchHolder;
import yesman.epicfight.world.capabilities.IPersistentEntityData;
import yesman.epicfight.world.capabilities.entitypatch.EntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.EntityPatchPersistence;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.api.extension.EntityExtension;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.provider.AttachmentEntityPatchProvider;
import net.minecraft.world.entity.EntityDimensions;

@Mixin(value = Entity.class)
public abstract class MixinEntity implements IEpicFightEntityPatchHolder, IPersistentEntityData, EntityExtension {
    @Shadow
    private boolean onGround;

    @Unique
    private AttachmentEntityPatchProvider epicfight$entityPatchProvider;

    @Unique
    private CompoundTag epicfight$persistentData = new CompoundTag();

    @Override
    public AttachmentEntityPatchProvider epicfight$getEntityPatchProvider() {
        return epicfight$entityPatchProvider;
    }

    @Override
    public void epicfight$setEntityPatchProvider(AttachmentEntityPatchProvider provider) {
        this.epicfight$entityPatchProvider = provider;
    }

    @Override
    public CompoundTag epicfight$getPersistentData() {
        return epicfight$persistentData;
    }

     /// Stores when {@link #onGround} was lastly true
     ///
     /// 'onGround' has a noise data while ticking, that it judges the entity is not on a ground
     /// due to floating point errors. So the raw data is unreliable. Thankfully, I found
     /// the "not-on-ground" noise wouldn't persist for 2 or even a tick so I could apply a guard ticks
     /// to distinguish the value is caused by actual player jumps or the noise.
     ///
     /// Normally, when a player jumps, the variable becomes false and persists for around 5-6 ticks.
     /// I thought the reasonable compromise was 4 ticks. In internal tests, it worked as intended
     /// but we need to gather more exclusive cases, or wait until Minecraft provides reliable
     /// access when player touches a around after jumping
    @Unique
    private int lastOnGroundTick;
    

	
	// On NeoForge, Entity.onAddedToLevel() is a patched method that fires when an entity
	// is added to the level's entity storage. Fabric doesn't have this method, so this
	// injection is silently skipped (defaultRequire=0). The onAddedToLevel() behavior is
	// instead handled by the Fabric entity join handlers in MixinClientLevel and EpicFightFabric.
	@Inject(at = @At(value = "TAIL"), method = "onAddedToLevel()V", remap = false, require = 0)
	private void epicfight$onAddedToLevel(CallbackInfo callbackInfo) {
		Entity self = (Entity)((Object)this);
		EntityPatch<?> entitypatch = safeGetEntityPatch(self);

		if (entitypatch != null) {
			try { entitypatch.onAddedToLevel(); } catch (Throwable ignored) {}
		}
	}

	/// Fires Epic Fight's onConstruct hook at the end of Entity constructor.
	/// On NeoForge this was EntityEvent.EntityConstructing. On Fabric we inject directly.
	@Inject(at = @At(value = "TAIL"), method = "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;)V")
	private void epicfight$onEntityConstructed(net.minecraft.world.entity.EntityType<?> type, net.minecraft.world.level.Level level, CallbackInfo callbackInfo) {
		Entity self = (Entity)((Object)this);
		try {
			VanillaEntityEventHooks.onConstruct(self);
		} catch (Throwable e) {
			yesman.epicfight.EpicFight.LOGGER.warn("[EpicFight] onConstruct failed for {}: {}", self.getClass().getSimpleName(), e.getMessage());
		}
	}
	
	@Inject(at = @At(value = "HEAD"), method = "lerpMotion(Lnet/minecraft/world/phys/Vec3;)V", cancellable = true)
	public void epicfight$lerpMotion(Vec3 movement, CallbackInfo callback) {
		Entity self = (Entity)(Object)this;

		// Remove the delta movement from the server while playing animation with REMOVE_DELTA_MOVEMENT property set as true
		safeGetPatch(self, LivingEntityPatch.class).ifPresent(entitypatch -> {
			Animator animator = entitypatch.getAnimator();
			if (animator != null) {
				AnimationPlayer player = animator.getPlayerFor(null);
				if (player != null && player.getRealAnimation() != null) {
					player.getRealAnimation().get().getProperty(ActionAnimationProperty.REMOVE_DELTA_MOVEMENT).ifPresent(remove -> {
						if (remove) {
							callback.cancel();
						}
					});
				}
			}
		});
	}
	
	@ModifyVariable(method = "turn(DD)V", at = @At("HEAD"), ordinal = 0, argsOnly = true)
	private double epicfight$turnParam1(double yRot) {
		Entity e = (Entity)(Object)this;
		PlayerPatch<?> playerpatch = safeGetEntityPatch(e, PlayerPatch.class);

		if (playerpatch != null) {
			return playerpatch.checkYTurn(yRot);
		}

		return yRot;
	}

	@ModifyVariable(method = "turn(DD)V", at = @At("HEAD"), ordinal = 1, argsOnly = true)
	private double epicfight$turnParam2(double xRot) {
		Entity e = (Entity)(Object)this;
		PlayerPatch<?> playerpatch = safeGetEntityPatch(e, PlayerPatch.class);

		if (playerpatch != null) {
			return playerpatch.checkXTurn(xRot);
		}

		return xRot;
	}

	/// Maintain this mixin until neoforge provides an event hook when entity is removed
    /// [Entity#remove(net.minecraft.world.entity.Entity.RemovalReason)]
	@Inject(at = @At(value = "HEAD"), method = "remove(Lnet/minecraft/world/entity/Entity$RemovalReason;)V")
	public void epicfight$remove(Entity.RemovalReason reason, CallbackInfo callback) {
		Entity self = (Entity)(Object)this;
        LivingEntityPatch<?> entitypatch = safeGetEntityPatch(self, LivingEntityPatch.class);

        if (entitypatch != null) {
            try {
                EpicFightEventHooks.Entity.ON_REMOVED.postWithListener(new EntityRemovedEvent(reason, entitypatch), entitypatch.getEventListener());
            } catch (Throwable ignored) {}
        }
    }
	
	@WrapOperation(
		method = "saveWithoutId(Lnet/minecraft/world/level/storage/ValueOutput;)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;addAdditionalSaveData(Lnet/minecraft/world/level/storage/ValueOutput;)V")
	)
	private void epicfight$saveWithoutId(Entity self, ValueOutput output, Operation<Void> original) {
		original.call(self, output);
		safeGetPatch(self, EntityPatch.class).ifPresent(patch -> {
			CompoundTag data = new CompoundTag();
			patch.writeData(data);
			EntityPatchPersistence.writePatch(output, data);
		});
		EntityPatchPersistence.writePersistent(output, this.epicfight$persistentData);
	}

	@WrapOperation(
		method = "load(Lnet/minecraft/world/level/storage/ValueInput;)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;readAdditionalSaveData(Lnet/minecraft/world/level/storage/ValueInput;)V")
	)
	private void epicfight$load(Entity self, ValueInput input, Operation<Void> original) {
		original.call(self, input);
		safeGetPatch(self, EntityPatch.class).ifPresent(patch ->
			patch.readData(EntityPatchPersistence.readPatch(input)));
		this.epicfight$persistentData = EntityPatchPersistence.readPersistent(input);
	}

    /// EntityEvent.Size — fires when an entity's dimensions are refreshed, allows modifying the size
    /// On NeoForge this was EntityEvent.Size. On Fabric we inject into refreshDimensions.
    @Inject(at = @At(value = "HEAD"), method = "refreshDimensions()V")
    private void epicfight$refreshDimensions(CallbackInfo callbackInfo) {
        Entity self = (Entity)(Object)this;
        VanillaEntityEventHooks.onSizingEntity(self, dimensions -> {
            // We can't directly set the new size here without a more complex mixin,
            // but the onSizingEntity hook handles EnderDragon specially via the scaler
            // In practice, the EnderDragon size is handled by the entity itself
        });
    }

    /// EntityMountEvent — fires when an entity starts riding
    @Inject(at = @At(value = "TAIL"), method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z")
    private void epicfight$startRiding(Entity entity, boolean force, boolean sendEvent, CallbackInfoReturnable<Boolean> info) {
        if (info.getReturnValue()) {
            Entity self = (Entity)(Object)this;
            VanillaEntityEventHooks.onEntityMount(self, entity, true);
        }
    }

    @WrapOperation(
        method = "removeVehicle()V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;removePassenger(Lnet/minecraft/world/entity/Entity;)V")
    )
    private void epicfight$removeVehicle(Entity vehicle, Entity passenger, Operation<Void> original) {
        original.call(vehicle, passenger);
        VanillaEntityEventHooks.onEntityMount(passenger, vehicle, false);
    }

    /// Called when setting [Entity#onGround()] according to the player's movement
    ///
    /// The onGround variable is synced from a server to a client. [ServerGamePacketListenerImpl#handleMovePlayer]
    @Inject(at = @At(value = "HEAD"), method = "setOnGroundWithMovement(ZZLnet/minecraft/world/phys/Vec3;)V")
    public void epicfight$setOnGroundWithMovement(boolean pOnGround, boolean horizontalCollision, Vec3 pMovement, CallbackInfo callbackInfo) {
        Entity self = (Entity)(Object)this;

        if (onGround) lastOnGroundTick = self.tickCount;

        if (!onGround && pOnGround) { // When a player touches a ground from air.
            if (self.tickCount - lastOnGroundTick >= 4) { // 4 ticks are noise guard for floating point calculation error
                try {
                    EpicFightCapabilities.<LivingEntity, LivingEntityPatch<LivingEntity>>getParameterizedEntityPatch(self, LivingEntity.class, LivingEntityPatch.class).ifPresent(entitypatch -> {
                        entitypatch.onFall((float) entitypatch.getOriginal().fallDistance, 1.0F);
                    });
                } catch (Throwable ignored) {}
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends EntityPatch<?>> T safeGetEntityPatch(Entity entity, Class<T> type) {
        try { return EpicFightCapabilities.getEntityPatch(entity, type); } catch (Throwable e) { return null; }
    }

    private static EntityPatch<?> safeGetEntityPatch(Entity entity) {
        try { return EpicFightCapabilities.getEntityPatch(entity, EntityPatch.class); } catch (Throwable e) { return null; }
    }

    private static <T extends EntityPatch<?>> java.util.Optional<T> safeGetPatch(Entity entity, Class<T> type) {
        try { return EpicFightCapabilities.getUnparameterizedEntityPatch(entity, type); } catch (Throwable e) { return java.util.Optional.empty(); }
    }

    /*
    /// Useful mixin to debug y rotation, especially for action animations
    @Inject(at = @At(value = "HEAD"), method = "setYRot()V")
    private void epicfight$setYRot(float pYRot, CallbackInfo callbackInfo) {
        if (Float.isFinite(pYRot)) {
            if (!Minecraft.getInstance().isPaused()) {
                System.out.println("set YRot " + pYRot + ((Entity)(Object)this).level().isClientSide());
                new Exception().printStackTrace();
            }
        }
    }*/
}
