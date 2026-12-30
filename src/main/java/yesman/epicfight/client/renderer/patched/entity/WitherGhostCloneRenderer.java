package yesman.epicfight.client.renderer.patched.entity;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.mesh.WitherMesh;
import yesman.epicfight.client.renderer.entity.WitherGhostRenderer;
import yesman.epicfight.world.capabilities.entitypatch.boss.WitherGhostPatch;
import yesman.epicfight.world.entity.WitherGhostClone;

public class WitherGhostCloneRenderer extends PatchedEntityRenderer<WitherGhostClone, WitherGhostPatch, WitherGhostRenderer, WitherMesh> {
    @Override
    protected RenderType selectRenderType(RenderLivingPreEvent event, boolean visible, boolean translucent) {
        return RenderTypes.entityTranslucent(PWitherRenderer.WITHER_INVULNERABLE_LOCATION);
    }

    @Override
    protected void submitBody(WitherGhostClone entity, WitherGhostPatch patch, RenderLivingPreEvent event, WitherMesh mesh,
                              RenderType layer, boolean translucent, Armature armature, OpenMatrix4f[] poses) {
        float age = entity.tickCount + event.getPartialTick();
        float alpha = entity.isNoAi() ? .6F : Math.clamp(Mth.sin(age * .025F * Mth.PI) * .6F, 0, .6F);
        mesh.submit(event.getPoseStack(), event.getCollector(), layer, event.getPackedLight(),
            1, 1, 1, alpha, OverlayTexture.NO_OVERLAY, armature, poses);
    }

    @Override
    public AssetAccessor<WitherMesh> getDefaultMesh() {
        return Meshes.WITHER;
    }
}
