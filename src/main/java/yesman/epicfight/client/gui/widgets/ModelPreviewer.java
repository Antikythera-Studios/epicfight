package yesman.epicfight.client.gui.widgets;

import com.google.common.collect.Lists;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.api.animation.*;
import yesman.epicfight.api.animation.types.*;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.animation.ClientAnimator;
import yesman.epicfight.api.client.animation.Layer;
import yesman.epicfight.api.client.animation.property.ClientAnimationProperties;
import yesman.epicfight.api.client.animation.property.TrailInfo;
import yesman.epicfight.api.client.model.Mesh;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.client.model.SoftBodyTranslatable;
import yesman.epicfight.api.client.physics.cloth.ClothSimulatable;
import yesman.epicfight.api.client.physics.cloth.ClothSimulator;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.physics.PhysicsSimulator;
import yesman.epicfight.api.physics.SimulatableObject;
import yesman.epicfight.api.physics.SimulationTypes;
import yesman.epicfight.api.physics.bezier.CubicBezierCurve;
import yesman.epicfight.api.utils.math.*;
import yesman.epicfight.client.gui.widgets.common.AnchoredWidget;
import yesman.epicfight.client.gui.widgets.common.ModelPreviewPane;
import yesman.epicfight.client.particle.AnimationTrailParticle;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.generated.LangKeys;
import yesman.epicfight.main.EpicFightSharedConstants;
import yesman.epicfight.world.capabilities.entitypatch.Faction;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.damagesource.StunType;

import java.util.*;

public class ModelPreviewer extends AbstractContainerWidget implements AnchoredWidget {
	private final List<AssetAccessor<? extends StaticAnimation>> animationsToPlay = new ArrayList<> ();
	private final List<CustomTrailParticle> trailParticles = new ArrayList<> ();
    private final List<TrailInfo> trailInfoList = new ArrayList<> ();

	private final CheckBox showColliderCheckbox;
	private final CheckBox showItemCheckbox;
	private final CheckBox showTrailCheckbox;

	private double zoom = -3.0D;
    private float xRot = 0.0F;
    private float yRotO = 180.0F;
    private float yRot = 180.0F;
    private float xMove = 0.0F;
    private float yMove = 0.0F;
	private int index;
	private float attackTimeBegin;
	private float attackTimeEnd;

    @Nullable
	private FakeEntityPatch entitypatch;
    @Nullable
	private NoEntityAnimator animator;
    @Nullable
	private AssetAccessor<? extends SkinnedMesh> mesh;
    @Nullable
	private AssetAccessor<? extends Armature> armature;
    @Nullable
	private Identifier figureTexture;

    @Nullable
	private Joint colliderJoint;
    @Nullable
	private Collider collider;
    @Nullable
	private Item item;

    @Nullable
	private Vec4f backgroundClearColor;
	private boolean cameraMoveEnabled = true;
	private boolean cameraRotationEnabled = true;
	private boolean zoomingCameraEnabled = true;

    @Nullable
    private ClothSimulator clothSimulator;
    @Nullable
    private SoftBodyTranslatable cloakMesh;
    @Nullable
    private Identifier cloakTexture;
	private Vec3f cloakColor = new Vec3f(1.0F, 1.0F, 1.0F);

	public ModelPreviewer(
        Font font,
        int x1,
        int x2,
        int y1,
        int y2,
        AnchoredWidget.HorizontalAnchorType horizontalAnchor,
        AnchoredWidget.VerticalAnchorType verticalAnchor,
        @Nullable AssetAccessor<? extends Armature> armature,
        @Nullable AssetAccessor<? extends SkinnedMesh> mesh
    ) {
		super(x1, y1, x2, y2, Component.literal(""));
		
		if (armature != null) {
			this.entitypatch = new FakeEntityPatch(armature.get());
			this.animator = new NoEntityAnimator(this.entitypatch);
			this.entitypatch.initAnimator(this.animator);
		}
		
		this.x1 = x1;
		this.x2 = x2;
		this.y1 = y1;
		this.y2 = y2;
		this.horizontalAnchorType = horizontalAnchor;
		this.verticalAnchorType = verticalAnchor;
		this.mesh = mesh;
		this.armature = armature;

        this.showColliderCheckbox = new CheckBox(
            font,
            0,
            60,
            0,
            10,
            AnchoredWidget.HorizontalAnchorType.RIGHT_WIDTH,
            AnchoredWidget.VerticalAnchorType.TOP_HEIGHT,
            () -> false,
            val -> {},
            Component.translatable(LangKeys.GUI_WIDGET_MODEL_PREVIEWER_COLLIDER),
            true
        );

        this.showItemCheckbox = new CheckBox(
            font,
            0,
            40,
            0,
            10,
            AnchoredWidget.HorizontalAnchorType.RIGHT_WIDTH,
            AnchoredWidget.VerticalAnchorType.TOP_HEIGHT,
            () -> false,
            val -> {},
            Component.translatable(LangKeys.GUI_WIDGET_MODEL_PREVIEWER_ITEM),
            true
        );

        this.showTrailCheckbox = new CheckBox(
            font,
            0,
            40,
            0,
            10,
            AnchoredWidget.HorizontalAnchorType.RIGHT_WIDTH,
            AnchoredWidget.VerticalAnchorType.TOP_HEIGHT,
            () -> false,
            val -> {},
            Component.translatable(LangKeys.GUI_WIDGET_MODEL_PREVIEWER_TRAIL),
            true
        );


	}

	public void setMesh(AssetAccessor<? extends SkinnedMesh> mesh) {
		this.mesh = mesh;
	}

	public void setFigureTexture(Identifier texture) {
		this.figureTexture = texture;
	}

	public void initCloakInfo(SoftBodyTranslatable cloakMesh, Identifier cloakTexture, @Nullable ClothSimulator.ClothObjectBuilder builder) {
		this.cloakMesh = cloakMesh;
		this.cloakTexture = cloakTexture;
		
		if (builder != null) {
			this.clothSimulator = new ClothSimulator();
			this.clothSimulator.runWhen(ClothSimulator.MODELPREVIEWER_CLOAK, cloakMesh, builder, () -> true);
		}
	}

	public void removeCloak() {
		if (this.clothSimulator != null) {
			this.clothSimulator.stop(ClothSimulator.MODELPREVIEWER_CLOAK);
			this.clothSimulator = null;
		}
		
		this.cloakMesh = null;
		this.cloakTexture = null;
	}
	
	public void setCloakColor(int colorCode) {
		float b = (colorCode & 255) / 255.0F;
		float g = ((colorCode & 65280) >> 8) / 255.0F;
		float r = ((colorCode & 16711680) >> 16) / 255.0F;
		
		this.cloakColor = new Vec3f(r, g, b);
	}
	
	public void setCloakColor(float r, float g, float b) {
		this.cloakColor = new Vec3f(r, g, b);
	}
	
	public Vec3f getCloakColor() {
		return this.cloakColor;
	}

    @Nullable
	public SoftBodyTranslatable getCloakMesh() {
		return this.cloakMesh;
	}
	
	public void setCloakTexture(Identifier cloakTexture) {
		this.cloakTexture = cloakTexture;
	}

    @Nullable
	public Identifier getCloakTexture() {
		return this.cloakTexture;
	}

    @Nullable
	public AssetAccessor<? extends Armature> getArmature() {
		return this.armature;
	}

    @Nullable
	public AssetAccessor<? extends SkinnedMesh> getMesh() {
		return this.mesh;
	}

    @Nullable
	public Animator getAnimator() {
		return this.animator;
	}
	
	public void setCameraTransform(double zoom, float xRot, float yRot, float xMove, float yMove) {
		this.zoom = zoom;
		this.xRot = xRot;
		this.yRotO = yRot;
		this.yRot = yRot;
		this.xMove = xMove;
		this.yMove = yMove;
	}
	
	public void setCollider(Collider collider) {
		this.collider = collider;
	}
	
	public void setCollider(Collider collider, Joint joint) {
		this.collider = collider;
		this.colliderJoint = joint;
	}
	
	public void setColliderJoint(Joint joint) {
		this.colliderJoint = joint;
	}
	
	public void setTrailInfo(TrailInfo... trailInfos) {
		this.trailInfoList.clear();
        Collections.addAll(this.trailInfoList, trailInfos);
	}
	
	public void setItemToRender(Item item) {
		this.item = item;
	}
	
	public void setAttackTimeBegin(float attackTimeBegin) {
		this.attackTimeBegin = attackTimeBegin;
	}
	
	public void setAttackTimeEnd(float attackTimeEnd) {
		this.attackTimeEnd = attackTimeEnd;
	}
	
	public void setBackgroundClearColor(Vec4f clearColor) {
		this.backgroundClearColor = clearColor;
	}
	
	public void enableCameraControll(boolean enable) {
		this.cameraMoveEnabled = enable;
		this.cameraRotationEnabled = enable;
		this.zoomingCameraEnabled = enable;
	}
	
	public void enableCameraMove(boolean enable) {
		this.cameraMoveEnabled = enable;
	}
	
	public void enableCameraRotation(boolean enable) {
		this.cameraRotationEnabled = enable;
	}
	
	public void enableZoomingCamera(boolean enable) {
		this.zoomingCameraEnabled = enable;
	}
	
	public void addAnimationToPlay(AssetAccessor<? extends StaticAnimation> animation) {
        // Blocks crashes for exceptional cases
        if (animation == null) {
            return;
        }

		if (this.index == -1) {
			this.index = 0;
		}
		
		this.animationsToPlay.add(animation);
        if (this.animator != null) this.animator.playAnimation(animation, 0.0F);
	}

	public void removeAnimationPlayingAnimation(AssetAccessor<? extends StaticAnimation> animation) {
		this.animationsToPlay.remove(animation);
	}
	
	public void clearAnimations() {
		this.index = -1;
		this.animationsToPlay.clear();

        if (this.animator != null) {
            this.animator.playAnimation(Animations.EMPTY_ANIMATION, 0.0F);

            this.animator.iterAllLayers((layer) -> {
                layer.off(this.animator.getEntityPatch());
            });

            this.animator.playAnimation(Animations.OFF_ANIMATION_HIGHEST, 0.0F);
            this.animator.playAnimation(Animations.OFF_ANIMATION_MIDDLE, 0.0F);
            this.animator.playAnimation(Animations.OFF_ANIMATION_LOWEST, 0.0F);
        }
	}

	public void restartAnimations() {
		this.index = 0;
		
		if (this.animationsToPlay.isEmpty()) {
			this.index = -1;
			return;
		}
		
		if (this.animator != null) this.animator.playAnimation(this.animationsToPlay.getFirst(), 0.0F);
	}
	
	public void tick() {
		if (this.animator != null) {
			this.animator.tick();
		}
		
		this.yRotO = this.yRot;
		this.trailParticles.forEach(CustomTrailParticle::tick);
		this.trailParticles.removeIf(trail -> !trail.isAlive());
		
		if (this.entitypatch != null && this.clothSimulator != null) {
			this.clothSimulator.tick(this.entitypatch);
		}
	}

    @Override
    protected int contentHeight() {
        return this.getHeight();
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return List.of(this.showColliderCheckbox, this.showItemCheckbox, this.showTrailCheckbox);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!this.isMouseOver(event.x(), event.y())) return false;
        if (event.button() == InputConstants.MOUSE_BUTTON_MIDDLE) return this.cameraMoveEnabled;
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        this.playDownSound(Minecraft.getInstance().getSoundManager());

        if (this.animator != null) {
            if (this.item != null && this.showItemCheckbox.mouseClicked(event, doubleClick)) return true;
            if (!this.trailInfoList.isEmpty() && this.showTrailCheckbox.mouseClicked(event, doubleClick)) return true;
            if (this.collider != null && this.showColliderCheckbox.mouseClicked(event, doubleClick)) return true;
        }
        return this.cameraRotationEnabled;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!this.isMouseOver(event.x(), event.y())) return false;
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && this.cameraRotationEnabled) {
            this.xRot = (float) Math.clamp(this.xRot + dy * 2.5, -30, 45);
            this.yRot += (float) (dx * 2.5);
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_MIDDLE && this.cameraMoveEnabled) {
            this.xMove += (float) (dx * 0.015 * -this.zoom);
            this.yMove -= (float) (dy * 0.015 * -this.zoom);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double xScroll, double yScroll) {
        if (!this.zoomingCameraEnabled || yScroll == 0 || !this.isMouseOver(x, y)) return false;
        this.zoom = Math.clamp(this.zoom + yScroll * 0.5, -20, -0.5);
        return true;
    }

    private void submitScene(PoseStack pose, SubmitNodeCollector collector, float frameTime) {
        SkinnedMesh figure = this.mesh == null ? null : this.mesh.get();
        Armature armature = this.entitypatch == null ? null : this.entitypatch.getArmature();
        Pose animationPose = this.animator == null ? null : this.animator.getPose(frameTime);
        if (figure != null) {
            figure.initialize();
            RenderType layer = ModelPreviewPane.modelLayer(this.figureTexture);
            if (armature == null || animationPose == null) {
                ModelPreviewPane.submitUnposed(pose, collector, figure, layer, 0.9411F, 0.9411F, 0.9411F);
            } else {
                var transforms = armature.getPoseAsTransformMatrix(animationPose, false);
                figure.submit(pose, collector, layer, LightCoordsUtil.FULL_BRIGHT,
                    0.9411F, 0.9411F, 0.9411F, 1, OverlayTexture.NO_OVERLAY, armature, transforms);
            }
        }

        if (armature != null && animationPose != null) {
            Joint hand = armature.searchJointByName("Tool_R");
            if (this.item != null && this.showItemCheckbox.getWidgetValue() && hand != null) {
                OpenMatrix4f transform = new OpenMatrix4f().translate(0, 0, -0.13F).rotateDeg(-90, Vec3f.X_AXIS)
                    .mulFront(armature.getBoundTransformFor(animationPose, hand));
                pose.pushPose();
                MathUtils.mulStack(pose, transform);
                ModelPreviewPane.submitItem(pose, collector, this.item);
                pose.popPose();
            }
            if (this.showTrailCheckbox.getWidgetValue()) {
                for (CustomTrailParticle trail : this.trailParticles) trail.submitPreview(pose, collector, frameTime);
            }
            if (this.collider != null && this.showColliderCheckbox.getWidgetValue()) {
                this.submitColliders(pose, collector, armature, frameTime);
            }
        }

        ModelPreviewPane.submitCloak(pose, collector, this.cloakMesh, this.cloakTexture, this.cloakColor,
            this.clothSimulator, this.entitypatch, animationPose, frameTime);
    }

    private void submitColliders(PoseStack pose, SubmitNodeCollector collector, Armature armature, float frameTime) {
        AnimationPlayer player = this.animator.getPlayerFor(null);
        float elapsed = Mth.lerp(frameTime, player.getPrevElapsedTime(), player.getElapsedTime());
        if (this.colliderJoint != null) {
            int color = elapsed >= this.attackTimeBegin && elapsed <= this.attackTimeEnd ? 0xFFFF0000 : -1;
            this.collider.submitPreview(pose, collector, armature, this.colliderJoint,
                this.animator.getPose(0), this.animator.getPose(1), frameTime, color);
        } else if (player.getAnimation().get() instanceof AttackAnimation animation) {
            Phase phase = animation.getPhaseByTime(elapsed);
            Pose previous = animation.getRawPose(player.getPrevElapsedTime());
            Pose current = animation.getRawPose(player.getElapsedTime());
            for (AttackAnimation.JointColliderPair pair : phase.getColliders()) {
                pair.getSecond().submitPreview(pose, collector, armature, pair.getFirst(), previous, current, frameTime, -1);
            }
        }
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        // Preview animations keep progressing even while the world is paused.
        float frameTime = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        ModelPreviewPane.extract(graphics, this.getRectangle(), this.backgroundClearColor,
            this.zoom, this.xRot, this.yRot, this.xMove, this.yMove,
            (pose, collector) -> this.submitScene(pose, collector, frameTime));
        if (this.animator == null) return;

        int top = this.getY() + 6;
        int right = this.getRight() - 2;
        if (!this.trailInfoList.isEmpty()) {
            right -= this.showTrailCheckbox.getWidth();
            this.showTrailCheckbox.setPosition(right, top);
            this.showTrailCheckbox.extractRenderState(graphics);
        }
        if (this.item != null) {
            right -= this.showItemCheckbox.getWidth();
            this.showItemCheckbox.setPosition(right, top);
            this.showItemCheckbox.extractRenderState(graphics);
        }
        if (this.collider != null) {
            right -= this.showColliderCheckbox.getWidth();
            this.showColliderCheckbox.setPosition(right, top);
            this.showColliderCheckbox.extractRenderState(graphics);
        }
    }

	@Override
	protected void updateWidgetNarration(NarrationElementOutput narrationElementInput) {
		narrationElementInput.add(NarratedElementType.TITLE, this.createNarrationMessage());
	}

	public void onDestroy() {
		this.trailParticles.clear();
	}

	public class FakeEntityPatch extends LivingEntityPatch<LivingEntity> implements SimulatableObject, ClothSimulatable {
		public FakeEntityPatch(Armature armature) {
			super(null);
			this.armature = armature.deepCopy();
		}
		
		public void setAnimator() {
			this.animator = ModelPreviewer.this.animator;
		}
		
		@Override
		public void initAnimator(Animator animator) {
			this.animator = animator;
		}
		
		@Override
		public void updateMotion(boolean considerInaction) {
			
		}

        @Nullable
		@Override
		public AssetAccessor<? extends StaticAnimation> getHitAnimation(StunType stunType) {
			return null;
		}
		
		@Override
		public boolean isLogicalClient() {
			return true;
		}
		
		@Override
		public void cancelItemUse() {
		}
		
		@Override
		public float getAttackDirectionPitch(float partialTick) {
			return 0.0F;
		}
		
		@Override
		public OpenMatrix4f getModelMatrix(float partialTicks) {
			return MathUtils.getModelMatrixIntegral(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, partialTicks, 1.0F, 1.0F, 1.0F);
		}
		
		@Override
		public void poseTick(DynamicAnimation animation, Pose pose, float time, float partialTicks) {
		}
		
		@Override
		public void updateEntityState() {
		}
		
		@Override
		public boolean invalid() {
			return false;
		}
		
		@Override
		public Vec3 getObjectVelocity() {
			return Vec3.ZERO;
		}
		
		@Override
		public Vec3 getAccurateCloakLocation(float partialFrame) {
			return Vec3.ZERO;
		}
		
		@Override
		public Vec3 getAccuratePartialLocation(float partialFrame) {
			return Vec3.ZERO;
		}
		
		@Override
		public float getAccurateYRot(float partialFrame) {
			return ModelPreviewer.this.yRot;
		}
		
		@Override
		public float getYRotDelta(float partialFrame) {
			return ModelPreviewer.this.yRot - ModelPreviewer.this.yRotO;
		}
		
		@Override
		public float getYRot() {
			return ModelPreviewer.this.yRot;
		}
		
		@Override
		public float getYRotO() {
			return ModelPreviewer.this.yRotO;
		}
		
		@Override
		public <SIM extends PhysicsSimulator<?, ?, ?, ?, ?>> Optional<SIM> getSimulator(SimulationTypes<?, ?, ?, ?, ?, SIM> simulationType) {
			return Optional.empty();
		}

		@Override
		public float getScale() {
			return 1.0F;
		}

		@Override
		public Animator getSimulatableAnimator() {
			return this.animator;
		}

		@Override
		public float getGravity() {
			return 9.8F;
		}

        @Nullable
		@Override
		public ClothSimulator getClothSimulator() {
			return null;
		}

        @Nullable
		@Override
		public Faction getFaction() {
			return null;
		}

		@Override
		public boolean isFakeEntity() {
			return true;
		}
	}
	
	public class NoEntityAnimator extends ClientAnimator {
		public NoEntityAnimator(LivingEntityPatch<?> entitypatch) {
			super(entitypatch, NoEntityBaseLayer::new);
		}
		
		@Override
		public void tick() {
			this.baseLayer.update(this.entitypatch);
			
			if (this.baseLayer.animationPlayer.isEnd() && this.baseLayer.getNextAnimation() == null) {
				AssetAccessor<? extends StaticAnimation> toPlay = index > -1 && index < animationsToPlay.size() ? animationsToPlay.get(index) : Animations.EMPTY_ANIMATION;
				this.baseLayer.playAnimation(toPlay, this.entitypatch, 0.0F);
				
				if (!trailInfoList.isEmpty()) {
					for (TrailInfo trailInfo : trailInfoList) {
						if (trailInfo.playable()) {
							CustomTrailParticle trail = new CustomTrailParticle(entitypatch.getArmature().searchJointByName(trailInfo.joint()), toPlay, trailInfo);
							trailParticles.add(trail);
						} else {
							toPlay.get().getProperty(ClientAnimationProperties.TRAIL_EFFECT).ifPresent(trailInfos -> {
								for (TrailInfo info : trailInfos) {
									if (info.hand() != InteractionHand.MAIN_HAND) {
										continue;
									}
									
									TrailInfo combinedTrailInfo = trailInfo.overwrite(info);
									
									if (combinedTrailInfo.playable()) {
										CustomTrailParticle trail = new CustomTrailParticle(entitypatch.getArmature().searchJointByName(combinedTrailInfo.joint()), toPlay, combinedTrailInfo);
										trailParticles.add(trail);
									}
								}
							});
						}
					}
				}
				
				index = animationsToPlay.isEmpty() ? 0 : (index + 1) % animationsToPlay.size();
			}
		}

        @Nullable
		public LivingEntityPatch<?> getEntityPatch() {
			return this.entitypatch;
		}
		
		static class NoEntityAnimationPlayer extends AnimationPlayer {
			@Override
			public void tick(LivingEntityPatch<?> entitypatch) {
				DynamicAnimation nowPlay = this.getAnimation().get();
				
				this.prevElapsedTime = this.elapsedTime;
				this.elapsedTime += EpicFightSharedConstants.A_TICK * (this.isReversed() && nowPlay.canBePlayedReverse() ? -1.0F : 1.0F);
				
				if (this.elapsedTime >= nowPlay.getTotalTime()) {
					if (nowPlay.isRepeat()) {
						this.prevElapsedTime = 0;
						this.elapsedTime %= nowPlay.getTotalTime();
					} else {
						this.elapsedTime = nowPlay.getTotalTime();
						this.isEnd = true;
					}
				} else if (this.elapsedTime < 0) {
					if (nowPlay.isRepeat()) {
						this.prevElapsedTime = nowPlay.getTotalTime();
						this.elapsedTime = nowPlay.getTotalTime() + this.elapsedTime;
					} else {
						this.elapsedTime = 0.0F;
						this.isEnd = true;
					}
				}
			}
			
			@Override
			public void begin(AssetAccessor<? extends DynamicAnimation> animation, LivingEntityPatch<?> entitypatch) {
			}
			
			@Override
			public Pose getCurrentPose(LivingEntityPatch<?> entitypatch, float partialTicks) {
				return this.play.get().getRawPose(this.prevElapsedTime + (this.elapsedTime - this.prevElapsedTime) * partialTicks);
			}
		}
		
		static class NoEntityLayer extends Layer {
			public NoEntityLayer(Priority priority) {
				super(priority, NoEntityAnimationPlayer::new);
			}
			
			public void playAnimation(AssetAccessor<? extends StaticAnimation> nextAnimation, LivingEntityPatch<?> entitypatch, float convertTimeModifier) {
				Pose lastPose = entitypatch.getAnimator().getPose(1.0F);
				this.resume();
				
				if (!nextAnimation.get().isMetaAnimation()) {
					this.setLinkAnimation(nextAnimation, entitypatch, lastPose, convertTimeModifier);
					this.linkAnimation.putOnPlayer(this.animationPlayer, entitypatch);
					this.nextAnimation = nextAnimation;
				}
			}
			
			@Override
			public void playAnimationInstantly(AssetAccessor<? extends DynamicAnimation> nextAnimation, LivingEntityPatch<?> entitypatch) {
				this.resume();
				nextAnimation.get().putOnPlayer(this.animationPlayer, entitypatch);
				this.nextAnimation = null;
			}
			
			@Override
			protected void setLinkAnimation(AssetAccessor<? extends StaticAnimation> nextAnimation, LivingEntityPatch<?> entitypatch, Pose lastPose, float convertTimeModifier) {
				Pose currentPose = this.animationPlayer.getAnimation().get().getRawPose(this.animationPlayer.getElapsedTime());
				Pose nextAnimationPose = nextAnimation.get().getRawPose(0.0F);
				float totalTime = nextAnimation.get().getTransitionTime();
				
				AssetAccessor<? extends DynamicAnimation> fromAnimation = this.animationPlayer.isEmpty() ? entitypatch.getClientAnimator().baseLayer.animationPlayer.getAnimation() : this.animationPlayer.getAnimation();
				
				if (fromAnimation instanceof LinkAnimation fromLinkAnimation) {
					fromAnimation = fromLinkAnimation.getFromAnimation();
				}
				
				this.linkAnimation.getAnimationClip().reset();
				this.linkAnimation.setTotalTime(totalTime);
				this.linkAnimation.setConnectedAnimations(fromAnimation, nextAnimation);
				
				Map<String, JointTransform> data1 = currentPose.getJointTransformData();
				Map<String, JointTransform> data2 = nextAnimationPose.getJointTransformData();
				
				for (String jointName : data1.keySet()) {
					if (data1.containsKey(jointName) && data2.containsKey(jointName)) {
						Keyframe[] keyframes = new Keyframe[2];
						keyframes[0] = new Keyframe(0.0F, data1.get(jointName));
						keyframes[1] = new Keyframe(totalTime, data2.get(jointName));
						TransformSheet sheet = new TransformSheet(keyframes);
						this.linkAnimation.getAnimationClip().addJointTransform(jointName, sheet);
					}
				}
				
				this.animationPlayer.setPlayAnimation(this.linkAnimation);
			}
			
			public void update(LivingEntityPatch<?> entitypatch) {
				if (this.paused) {
					this.animationPlayer.setElapsedTime(this.animationPlayer.getElapsedTime());
				} else {
					this.animationPlayer.tick(entitypatch);
				}
				
				if (!this.paused && this.animationPlayer.isEnd()) {
					if (this.nextAnimation != null) {
						this.nextAnimation.get().putOnPlayer(this.animationPlayer, entitypatch);
						this.nextAnimation = null;
					} else {
						if (this.animationPlayer.getAnimation() instanceof LayerOffAnimation) {
							this.animationPlayer.getAnimation().get().end(entitypatch, Animations.EMPTY_ANIMATION, true);
						} else {
							this.off(entitypatch);
						}
					}
				}
			}
			
			public Pose getEnabledPose(LivingEntityPatch<?> entitypatch, float partialTick) {
				DynamicAnimation animation = this.animationPlayer.getAnimation().get();
				Pose pose = animation.getRawPose(this.animationPlayer.getPrevElapsedTime() + (this.animationPlayer.getElapsedTime() - this.animationPlayer.getPrevElapsedTime()) * partialTick);
				pose.disableJoint(entry -> !animation.hasTransformFor(entry.getKey()));
				
				return pose;
			}
			
			public void off(LivingEntityPatch<?> entitypatch) {
				if (!this.isDisabled() && !(this.animationPlayer.getAnimation() instanceof LayerOffAnimation)) {
					float convertTime = entitypatch.getClientAnimator().baseLayer.animationPlayer.getAnimation().get().getTransitionTime();
					setLayerOffAnimation(this.animationPlayer.getAnimation(), this.getEnabledPose(entitypatch, 1.0F), this.layerOffAnimation, convertTime);
					this.playAnimationInstantly(this.layerOffAnimation, entitypatch);
				}
			}
		}
		
		static class NoEntityBaseLayer extends Layer.BaseLayer {
			public NoEntityBaseLayer() {
				super(NoEntityAnimationPlayer::new);
				
				this.compositeLayers.clear();
				
				for (Priority priority : Priority.values()) {
					this.compositeLayers.computeIfAbsent(priority, NoEntityLayer::new);
				}
				
				this.baseLayerPriority = Priority.LOWEST;
			}
			
			@Override
			public void playAnimation(AssetAccessor<? extends StaticAnimation> nextAnimation, LivingEntityPatch<?> entitypatch, float convertTimeModifier) {
                this.baseLayerPriority = nextAnimation.get().getPriority();
				this.offCompositeLayersLowerThan(entitypatch, nextAnimation);
				
				Pose lastPose = entitypatch.getAnimator().getPose(1.0F);
				this.resume();
				
				if (!nextAnimation.get().isMetaAnimation()) {
					this.setLinkAnimation(nextAnimation, entitypatch, lastPose, convertTimeModifier);
					this.linkAnimation.putOnPlayer(this.animationPlayer, entitypatch);
					entitypatch.updateEntityState();
					this.nextAnimation = nextAnimation;
				}
			}
			
			@Override
			public void playAnimationInstantly(AssetAccessor<? extends DynamicAnimation> nextAnimation, LivingEntityPatch<?> entitypatch) {
				this.resume();
				nextAnimation.get().putOnPlayer(this.animationPlayer, entitypatch);
				this.nextAnimation = null;
			}
			
			@Override
			protected void playLivingAnimation(AssetAccessor<? extends StaticAnimation> nextAnimation, LivingEntityPatch<?> entitypatch) {
				this.resume();
				
				if (!nextAnimation.get().isMetaAnimation()) {
					this.concurrentLinkAnimation.acceptFrom(this.animationPlayer.getAnimation().get().getRealAnimation(), nextAnimation, this.animationPlayer.getElapsedTime());
					this.concurrentLinkAnimation.putOnPlayer(this.animationPlayer, entitypatch);
					this.nextAnimation = nextAnimation;
				}
			}
			
			@Override
			public void update(LivingEntityPatch<?> entitypatch) {
				if (this.paused) {
					this.animationPlayer.setElapsedTime(this.animationPlayer.getElapsedTime());
				} else {
					this.animationPlayer.tick(entitypatch);
				}
				
				if (!this.paused && this.animationPlayer.isEnd()) {
					if (this.nextAnimation != null) {
						this.nextAnimation.get().putOnPlayer(this.animationPlayer, entitypatch);
						this.nextAnimation = null;
					} else {
						if (this.animationPlayer.getAnimation() instanceof LayerOffAnimation) {
							this.animationPlayer.getAnimation().get().end(entitypatch, Animations.EMPTY_ANIMATION, true);
						} else {
							this.off(entitypatch);
						}
					}
				}
				
				for (Layer layer : this.compositeLayers.values()) {
					layer.update(entitypatch);
				}
			}
			
			@Override
			protected void setLinkAnimation(AssetAccessor<? extends StaticAnimation> nextAnimation, LivingEntityPatch<?> entitypatch, Pose lastPose, float convertTimeModifier) {
				Pose currentPose = this.animationPlayer.getAnimation().get().getRawPose(this.animationPlayer.getElapsedTime());
				Pose nextAnimationPose = nextAnimation.get().getRawPose(0.0F);
				float totalTime = nextAnimation.get().getTransitionTime();
				
				AssetAccessor<? extends DynamicAnimation> fromAnimation = this.animationPlayer.isEmpty() ? entitypatch.getClientAnimator().baseLayer.animationPlayer.getAnimation() : this.animationPlayer.getAnimation();
				
				if (fromAnimation instanceof LinkAnimation fromLinkAnimation) {
					fromAnimation = fromLinkAnimation.getFromAnimation();
				}
				
				this.linkAnimation.getAnimationClip().reset();
				this.linkAnimation.setTotalTime(totalTime);
				this.linkAnimation.setConnectedAnimations(fromAnimation, nextAnimation);
				
				Map<String, JointTransform> data1 = currentPose.getJointTransformData();
				Map<String, JointTransform> data2 = nextAnimationPose.getJointTransformData();
				
				for (String jointName : data1.keySet()) {
					if (data1.containsKey(jointName) && data2.containsKey(jointName)) {
						Keyframe[] keyframes = new Keyframe[2];
						keyframes[0] = new Keyframe(0.0F, data1.get(jointName));
						keyframes[1] = new Keyframe(totalTime, data2.get(jointName));
						TransformSheet sheet = new TransformSheet(keyframes);
						this.linkAnimation.getAnimationClip().addJointTransform(jointName, sheet);
					}
				}
				
				this.animationPlayer.setPlayAnimation(this.linkAnimation);
			}
			
			public void offCompositeLayerLowerThan(LivingEntityPatch<?> entitypatch, StaticAnimation nextAnimation) {
				for (Priority p : nextAnimation.getPriority().lowersAndEqual()) {
					if (p == Priority.LOWEST && !nextAnimation.isMainFrameAnimation()) {
						continue;
					}
					
					this.compositeLayers.get(p).off(entitypatch);
				}
			}

            @Nullable
			public Layer getLayer(Priority priority) {
				return this.compositeLayers.get(priority);
			}
		}
	}
	
	class CustomTrailParticle extends AnimationTrailParticle {
        @SuppressWarnings("deprecation")
        protected CustomTrailParticle(Joint joint, AssetAccessor<? extends StaticAnimation> animation, TrailInfo trailInfo) {
            super(entitypatch.getArmature(), entitypatch, joint, animation, trailInfo);
        }

        @Override
        public void tick() {
            AnimationPlayer animPlayer = animator.getPlayerFor(null);
            this.trailEdges.removeIf(v -> !v.isAlive());

            if (this.shouldRemove) {
                if (this.lifetime-- == 0) {
                    this.remove();
                }
            } else {
                if (this.animation != animPlayer.getRealAnimation() || animPlayer.getElapsedTime() > this.trailInfo.endTime()) {
                    this.shouldRemove = true;
                    this.lifetime = this.trailInfo.trailLifetime();
                }
            }

            if (this.trailInfo.fadeTime() > 0.0F && this.trailInfo.endTime() < animPlayer.getElapsedTime()) {
                return;
            }

            boolean isTrailInvisible = animPlayer.getAnimation().get().isLinkAnimation() || animPlayer.getElapsedTime() <= this.trailInfo.startTime();
            boolean isFirstTrail = this.trailEdges.isEmpty();
            boolean needCorrection = (!isTrailInvisible && isFirstTrail);

            if (needCorrection) {
                float startCorrection = Math.max((this.trailInfo.startTime() - animPlayer.getPrevElapsedTime()) / (animPlayer.getElapsedTime() - animPlayer.getPrevElapsedTime()), 0.0F);
                this.startEdgeCorrection = this.trailInfo.interpolateCount() * 2 * startCorrection;
            }

            TrailInfo trailInfo = this.trailInfo;
            Pose prevPose = this.owner.getAnimator().getPose(0.0F);
            Pose middlePose = this.owner.getAnimator().getPose(0.5F);
            Pose currentPose = this.owner.getAnimator().getPose(1.0F);
            OpenMatrix4f prevJointTf = entitypatch.getArmature().getBoundTransformFor(prevPose, this.joint);
            OpenMatrix4f middleJointTf = entitypatch.getArmature().getBoundTransformFor(middlePose, this.joint);
            OpenMatrix4f currentJointTf = entitypatch.getArmature().getBoundTransformFor(currentPose, this.joint);
            Vec3 prevStartPos = OpenMatrix4f.transform(prevJointTf, trailInfo.start());
            Vec3 prevEndPos = OpenMatrix4f.transform(prevJointTf, trailInfo.end());
            Vec3 middleStartPos = OpenMatrix4f.transform(middleJointTf, trailInfo.start());
            Vec3 middleEndPos = OpenMatrix4f.transform(middleJointTf, trailInfo.end());
            Vec3 currentStartPos = OpenMatrix4f.transform(currentJointTf, trailInfo.start());
            Vec3 currentEndPos = OpenMatrix4f.transform(currentJointTf, trailInfo.end());

            List<Vec3> finalStartPositions;
            List<Vec3> finalEndPositions;
            boolean visibleTrail;

            if (isTrailInvisible) {
                finalStartPositions = Lists.newArrayList();
                finalEndPositions = Lists.newArrayList();
                finalStartPositions.add(prevStartPos);
                finalStartPositions.add(middleStartPos);
                finalEndPositions.add(prevEndPos);
                finalEndPositions.add(middleEndPos);

                this.invisibleTrailEdges.clear();
                visibleTrail = false;
            } else {
                List<Vec3> startPosList = Lists.newArrayList();
                List<Vec3> endPosList = Lists.newArrayList();
                TrailEdge edge1;
                TrailEdge edge2;

                if (isFirstTrail) {
                    int lastIdx = this.invisibleTrailEdges.size() - 1;
                    edge1 = this.invisibleTrailEdges.get(lastIdx);
                    edge2 = new TrailEdge(prevStartPos, prevEndPos, -1);
                } else {
                    edge1 = this.trailEdges.get(this.trailEdges.size() - (this.trailInfo.interpolateCount() / 2 + 1));
                    edge2 = this.trailEdges.get(this.trailEdges.size() - 1);
                    edge2.lifetime++;
                }

                startPosList.add(edge1.start);
                endPosList.add(edge1.end);
                startPosList.add(edge2.start);
                endPosList.add(edge2.end);
                startPosList.add(middleStartPos);
                endPosList.add(middleEndPos);
                startPosList.add(currentStartPos);
                endPosList.add(currentEndPos);

                finalStartPositions = CubicBezierCurve.getBezierInterpolatedPoints(startPosList, 1, 3, this.trailInfo.interpolateCount());
                finalEndPositions = CubicBezierCurve.getBezierInterpolatedPoints(endPosList, 1, 3, this.trailInfo.interpolateCount());

                if (!isFirstTrail) {
                    finalStartPositions.remove(0);
                    finalEndPositions.remove(0);
                }

                visibleTrail = true;
            }

            this.makeTrailEdges(finalStartPositions, finalEndPositions, visibleTrail ? this.trailEdges : this.invisibleTrailEdges);
        }

	}

    private int x1;
    private int x2;
    private int y1;
    private int y2;
    private final AnchoredWidget.HorizontalAnchorType horizontalAnchorType;
    private final AnchoredWidget.VerticalAnchorType verticalAnchorType;

    @Override
    public int getX1() {
        return this.x1;
    }

    @Override
    public int getX2() {
        return this.x2;
    }

    @Override
    public int getY1() {
        return this.y1;
    }

    @Override
    public int getY2() {
        return this.y2;
    }

    @Override
    public void setX1(int i) {
        this.x1 = i;
    }

    @Override
    public void setX2(int i) {
        this.x2 = i;
    }

    @Override
    public void setY1(int i) {
        this.y1 = i;
    }

    @Override
    public void setY2(int i) {
        this.y2 = i;
    }

    @Override
    public HorizontalAnchorType getHorizontalAnchorType() {
        return this.horizontalAnchorType;
    }

    @Override
    public VerticalAnchorType getVerticalAnchorType() {
        return this.verticalAnchorType;
    }

    @Override
    public void relocate(ScreenRectangle screenRectangle) {
        AnchoredWidget.super.relocate(screenRectangle);
        this.showColliderCheckbox.relocate(screenRectangle);
        this.showItemCheckbox.relocate(screenRectangle);
        this.showTrailCheckbox.relocate(screenRectangle);

    }

	public void sysoutTranslationInfo() {
		System.out.println("x move: " + this.xMove +" y move: "+ this.yMove +" x rot: "+ this.xRot +" y rot: "+ this.yRot +" zoom: "+ this.zoom);
	}
}
