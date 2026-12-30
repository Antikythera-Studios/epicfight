package yesman.epicfight.client.renderer.patched.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.state.EnderDragonRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.event.types.render.RenderEnderDragonEvent;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.client.mesh.DragonMesh;
import yesman.epicfight.client.renderer.LightningRenderHelper;
import yesman.epicfight.client.renderer.RenderLayerVariants;
import yesman.epicfight.world.capabilities.entitypatch.boss.enderdragon.DragonCrystalLinkPhase;
import yesman.epicfight.world.capabilities.entitypatch.boss.enderdragon.EnderDragonPatch;
import yesman.epicfight.world.capabilities.entitypatch.boss.enderdragon.PatchedPhases;

public class PEnderDragonRenderer extends PatchedEntityRenderer<EnderDragon, EnderDragonPatch, EnderDragonRenderer, DragonMesh> {
    private static final Identifier DRAGON_LOCATION = Identifier.withDefaultNamespace("textures/entity/enderdragon/dragon.png");
    private static final Identifier DRAGON_EXPLODING_LOCATION = Identifier.withDefaultNamespace("textures/entity/enderdragon/dragon_exploding.png");

    public boolean submit(EnderDragonPatch patch, RenderEnderDragonEvent event) {
        var asset = this.getMeshProvider(patch);
        DragonMesh mesh = asset == null ? null : asset.get();
        var armature = patch.getArmature();
        if (mesh == null || armature == null) {
            return false;
        }

        var state = event.getState();
        var poseStack = event.getPoseStack();
        var collector = event.getCollector();
        float partialTick = event.getPartialRenderTick();
        float deathProgress = Math.clamp(state.deathTime / 200.0F, 0, 1);
        var dragon = event.getEntity();
        poseStack.pushPose();
        try {
            transformDragon(poseStack, state, patch);
            this.setArmaturePose(patch, armature, partialTick);
            OpenMatrix4f[] poses = armature.getPoseMatrices().clone();
            poses[0] = OpenMatrix4f.rotate(-90.0F, Vec3f.X_AXIS, poses[0], null);
            int overlay = this.getOverlayCoord(dragon, patch, partialTick);
            if (deathProgress > 0) {
                poseStack.translate(dragon.getRandom().nextGaussian() * 0.08, 0, dragon.getRandom().nextGaussian() * 0.08);
                mesh.submit(poseStack, collector, RenderTypes.entityCutoutDissolve(DRAGON_LOCATION, DRAGON_EXPLODING_LOCATION),
                    event.getLight(), 1, 1, 1, 1 - deathProgress, overlay, armature, poses);
            } else {
                mesh.submit(poseStack, collector, RenderTypes.entityCutout(DRAGON_LOCATION),
                    event.getLight(), 1, 1, 1, 1, overlay, armature, poses);
            }
            if (Minecraft.getInstance().debugEntries.isCurrentlyEnabled(DebugScreenEntries.ENTITY_HITBOXES)) {
                patch.getClientAnimator().renderDebuggingInfoForAllLayers(poseStack, collector, partialTick);
            }
        } finally {
            poseStack.popPose();
        }

        var beam = state.beamOffset;
        if (beam != null) {
            EnderDragonRenderer.submitCrystalBeams((float) beam.x, (float) beam.y, (float) beam.z,
                state.ageInTicks, poseStack, collector, event.getLight());
        }

        if (deathProgress > 0) {
            int density = (int) ((deathProgress + deathProgress * deathProgress) * 30);
            float pulse = Math.clamp((deathProgress - 0.8F) / 0.2F, 0, 1);
            collector.submitCustomGeometry(poseStack, RenderLayerVariants.triangles(RenderTypes.lightning()), (pose, output) -> {
                var rayPose = new PoseStack();
                rayPose.last().set(pose);
                LightningRenderHelper.renderCirclingLight(output, rayPose, 255, 0, 255, density, 1, deathProgress, pulse);
            });
        }
        return true;
    }

    private static void transformDragon(PoseStack poseStack, EnderDragonRenderState state, EnderDragonPatch patch) {
        OpenMatrix4f modelMatrix;
        if (!patch.isGroundPhase() || state.deathTime > 0) {
            float yaw = state.getHistoricalPos(7).yRot();
            var head = state.getHistoricalPos(5);
            var tail = state.getHistoricalPos(10);
            float pitch = (float) (head.y() - tail.y());
            float roll = state.deathTime > 0 ? 0 : MathUtils.rotWrap(head.yRot() - tail.yRot());
            modelMatrix = MathUtils.getModelMatrixIntegral(0, 0, 0, 0, 0, 0, pitch, pitch, yaw, yaw, state.partialTicks, 1, 1, 1)
                .rotateDeg(-roll * 1.5F, Vec3f.Z_AXIS);
        } else {
            modelMatrix = patch.getModelMatrix(state.partialTicks).scale(-1, 1, -1);
        }

        MathUtils.mulStack(poseStack, modelMatrix);
    }

    @Override
    protected int getOverlayCoord(EnderDragon entity, EnderDragonPatch patch, float partialTick) {
        var phase = entity.getPhaseManager().getCurrentPhase();
        float chargingTicks = DragonCrystalLinkPhase.CHARGING_TICK;
        float progress = phase instanceof DragonCrystalLinkPhase crystalLink && phase.getPhase() == PatchedPhases.CRYSTAL_LINK
            ? (chargingTicks - crystalLink.getChargingCount()) / chargingTicks : 0;
        return OverlayTexture.pack(OverlayTexture.u(progress), OverlayTexture.v(entity.hurtTime > 5 || entity.deathTime > 0));
    }

    @Override
    public AssetAccessor<DragonMesh> getDefaultMesh() {
        return Meshes.DRAGON;
    }
}
