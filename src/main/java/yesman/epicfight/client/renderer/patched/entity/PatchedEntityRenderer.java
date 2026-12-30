package yesman.epicfight.client.renderer.patched.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector4f;


import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.render.PrepareModelEvent;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.client.model.HumanoidEquipmentPose;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.QuaternionUtils;
import yesman.epicfight.api.utils.math.Vec2i;
import yesman.epicfight.client.mesh.HumanoidMesh;
import yesman.epicfight.mixin.client.MixinLivingEntityRenderer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public abstract class PatchedEntityRenderer<E extends LivingEntity, T extends LivingEntityPatch<E>, R extends EntityRenderer<? super E, ?>, AM extends SkinnedMesh> {
    public void submitLiving(E entity, T entityPatch, RenderLivingPreEvent event, boolean showVanillaModel) {
        if (!(event.getRenderer() instanceof LivingEntityRenderer<?, ?, ?>) || entityPatch.getArmature() == null) {
            return;
        }
        if (event.getState() instanceof AvatarRenderState avatar && avatar.isSpectator) {
            return;
        }
        var accessor = (MixinLivingEntityRenderer) event.getRenderer();
        boolean visible = accessor.invokeIsBodyVisible(event.getState());
        boolean translucent = !visible && !event.getState().isInvisibleToPlayer;
        RenderType layer = this.selectRenderType(event, visible, translucent);

        AssetAccessor<AM> meshProvider = this.getMeshProvider(entityPatch);
        AM mesh = meshProvider == null ? null : meshProvider.get();
        if (mesh == null) {
            return;
        }

        Armature armature = entityPatch.getArmature();
        float partialTick = event.getPartialTick();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        try {
            this.mulPoseStack(pose, armature, entity, entityPatch, partialTick);
            this.setArmaturePose(entityPatch, armature, partialTick);
            OpenMatrix4f[] poses = armature.getPoseMatrices();
            if (layer != null) {
                mesh.initialize();
                if (event.getState() instanceof AvatarRenderState avatar && mesh instanceof HumanoidMesh humanoid) {
                    applyAvatarVisibility(humanoid, avatar);
                }
                this.submitBody(entity, entityPatch, event, mesh, layer, translucent, armature, poses);
                if (!showVanillaModel) {
                    event.replaceModel();
                }
            }

            if (!entity.isSpectator()) {
                if (event.getState() instanceof AvatarRenderState avatar) {
                    HumanoidEquipmentPose.begin(avatar, pose, armature, poses, false);
                    try {
                        this.submitLayers(entity, entityPatch, event, poses);
                    } finally {
                        HumanoidEquipmentPose.end(avatar);
                    }
                } else {
                    this.submitLayers(entity, entityPatch, event, poses);
                }
                if (!event.isGuiPreview() && Minecraft.getInstance().debugEntries.isCurrentlyEnabled(DebugScreenEntries.ENTITY_HITBOXES)) {
                    entityPatch.getClientAnimator().renderDebuggingInfoForAllLayers(pose, event.getCollector(), partialTick);
                }
            }
        } finally {
            pose.popPose();
        }
    }

    protected RenderType selectRenderType(RenderLivingPreEvent event, boolean visible, boolean translucent) {
        return ((MixinLivingEntityRenderer) event.getRenderer())
            .invokeGetRenderType(event.getState(), visible, translucent, event.getState().appearsGlowing());
    }

    protected void submitBody(E entity, T patch, RenderLivingPreEvent event, AM mesh, RenderType layer,
                              boolean translucent, Armature armature, OpenMatrix4f[] poses) {
        var collector = event.getCollector();
        var pose = event.getPoseStack();
        int light = event.getPackedLight();
        float partialTick = event.getPartialTick();
        var prepare = new PrepareModelEvent(this, mesh, patch, collector, pose, light, partialTick);
        if (EpicFightClientEventHooks.Render.PREPARE_MODEL_TO_RENDER.post(prepare).isCanceled()) {
            return;
        }

        var decorations = patch.getEntityDecorations();
        Vector4f tint = new Vector4f(1, 1, 1, translucent ? .15F : 1);
        decorations.modifyColor(tint, partialTick);
        Vec2i lightCoords = new Vec2i(LightCoordsUtil.block(light), LightCoordsUtil.sky(light));
        decorations.modifyLight(lightCoords, partialTick);
        int modifiedLight = LightCoordsUtil.pack(lightCoords.x, lightCoords.y);
        mesh.submit(pose, collector, layer, modifiedLight, tint.x, tint.y, tint.z, tint.w,
            this.getOverlayCoord(entity, patch, partialTick), armature, poses);
        decorations.listDecorationOverlays().filter(decoration -> decoration.shouldRender()).forEach(decoration -> {
            Vector4f color = decoration.color(partialTick);
            mesh.submit(pose, collector, decoration.getRenderType(), modifiedLight,
                color.x, color.y, color.z, color.w, OverlayTexture.NO_OVERLAY, armature, poses);
        });
    }

    protected void submitLayers(E entity, T entityPatch, RenderLivingPreEvent event, OpenMatrix4f[] poses) {
    }

    private static void applyAvatarVisibility(HumanoidMesh mesh, AvatarRenderState avatar) {
        setVisibility(mesh.hat, avatar.showHat);
        setVisibility(mesh.jacket, avatar.showJacket);
        setVisibility(mesh.leftPants, avatar.showLeftPants);
        setVisibility(mesh.rightPants, avatar.showRightPants);
        setVisibility(mesh.leftSleeve, avatar.showLeftSleeve);
        setVisibility(mesh.rightSleeve, avatar.showRightSleeve);
        var hidden = HumanoidEquipmentPose.skinCoverage(avatar);
        if (!hidden.isEmpty()) {
            mesh.getPartEntry().forEach(entry -> {
                if (hidden.contains(entry.getKey())) {
                    entry.getValue().setHidden(true);
                }
            });
        }
    }

    private static void setVisibility(SkinnedMesh.SkinnedMeshPart part, boolean visible) {
        if (part != null) {
            part.setHidden(!visible);
        }
    }

	protected int getOverlayCoord(E entity, T entityPatch, float partialTick) {
		Vec2i overlay = new Vec2i(0, OverlayTexture.v(entity.hurtTime > 0 || entity.deathTime > 0));
		entityPatch.getEntityDecorations().modifyOverlay(overlay, partialTick);
		return OverlayTexture.pack(overlay.x, overlay.y);
	}
	
	public void mulPoseStack(PoseStack poseStack, Armature armature, E entity, T entitypatch, float partialTicks) {
		OpenMatrix4f modelMatrix = entitypatch.getModelMatrix(partialTicks);
        poseStack.rotate(QuaternionUtils.YP.rotationDegrees(180.0F));
        MathUtils.mulStack(poseStack, modelMatrix);
        
        if (isUpsideDown(entity)) {
            poseStack.translate(0.0D, entity.getBbHeight() + 0.1F, 0.0D);
            poseStack.rotate(QuaternionUtils.ZP.rotationDegrees(180.0F));
		}
	}

	@SuppressWarnings("unchecked")
	private static <T extends LivingEntity> boolean isUpsideDown(T entity) {
		var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
		return renderer instanceof LivingEntityRenderer<?, ?, ?> living
			&& ((LivingEntityRenderer<? super T, ?, ?>) living).isEntityUpsideDown(entity);
	}
	
	public void setArmaturePose(T entitypatch, Armature armature, float partialTicks) {
		Pose pose = entitypatch.getAnimator().getPose(partialTicks);
        this.setJointTransforms(entitypatch, armature, pose, partialTicks);
        armature.setPose(pose);
	}
	
	public AssetAccessor<AM> getMeshProvider(T entitypatch) {
		return this.getDefaultMesh();
	}
	
	public abstract AssetAccessor<AM> getDefaultMesh();
	
	/**
	 * Developers shouldn't implement any interpolations in this method
	 * Use {@link LivingEntityPatch#poseTick} instead
	 */
	public void setJointTransforms(T entitypatch, Armature armature, Pose pose, float partialTicks) {
	}
}
