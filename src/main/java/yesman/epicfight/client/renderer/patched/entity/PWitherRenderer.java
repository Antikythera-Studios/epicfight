package yesman.epicfight.client.renderer.patched.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.monster.wither.WitherBossModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.WitherBossRenderer;
import net.minecraft.client.renderer.entity.layers.WitherArmorLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.mesh.WitherMesh;
import yesman.epicfight.client.renderer.patched.layer.PatchedWitherArmorLayer;
import yesman.epicfight.world.capabilities.entitypatch.boss.WitherPatch;

public class PWitherRenderer extends PatchedLivingEntityRenderer<WitherBoss, WitherPatch, WitherBossModel, WitherBossRenderer, WitherMesh> {
    public static final Identifier WITHER_INVULNERABLE_LOCATION = Identifier.withDefaultNamespace("textures/entity/wither/wither_invulnerable.png");
    private static final Identifier WITHER_LOCATION = Identifier.withDefaultNamespace("textures/entity/wither/wither.png");

    public PWitherRenderer(EntityRendererProvider.Context context, EntityType<?> entityType) {
        super(context, entityType);
        this.addPatchedLayer(WitherArmorLayer.class, new PatchedWitherArmorLayer());
    }

    @Override
    protected void submitBody(WitherBoss entity, WitherPatch patch, RenderLivingPreEvent event, WitherMesh mesh,
                              RenderType layer, boolean translucent, Armature armature, OpenMatrix4f[] poses) {
        int count = patch.getTransparency();
        if (count == 0) {
            if (!patch.isGhost()) {
                super.submitBody(entity, patch, event, mesh, layer, translucent, armature, poses);
            }
            return;
        }

        float alpha = transitionAlpha(count, event.getPartialTick());
        var collector = event.getCollector();
        var pose = event.getPoseStack();
        int light = event.getPackedLight();
        mesh.submit(pose, collector, RenderTypes.entityTranslucent(WITHER_LOCATION), light,
            1, 1, 1, alpha, OverlayTexture.NO_OVERLAY, armature, poses);
        mesh.submit(pose, collector, RenderTypes.entityTranslucent(WITHER_INVULNERABLE_LOCATION), light,
            1, 1, 1, (float) Math.sin(alpha * Math.PI), OverlayTexture.NO_OVERLAY, armature, poses);
    }

    public static float transitionAlpha(int count, float partialTick) {
        float alpha = (Math.abs(count) + partialTick) / 41.0F;
        return Math.clamp(count < 0 ? 1.0F - alpha : alpha, 0.0F, 1.0F);
    }

    @Override
    public void mulPoseStack(PoseStack pose, Armature armature, WitherBoss entity, WitherPatch patch, float partialTick) {
        super.mulPoseStack(pose, armature, entity, patch, partialTick);
        int invulnerableTicks = entity.getInvulnerableTicks();
        if (invulnerableTicks > 0) {
            float scale = 1.0F - (invulnerableTicks - partialTick) / 440.0F;
            pose.scale(scale, scale, scale);
        }
    }

    @Override
    public AssetAccessor<WitherMesh> getDefaultMesh() {
        return Meshes.WITHER;
    }
}
