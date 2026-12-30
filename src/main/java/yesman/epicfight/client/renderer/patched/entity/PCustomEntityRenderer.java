package yesman.epicfight.client.renderer.patched.entity;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public class PCustomEntityRenderer extends PatchedEntityRenderer<LivingEntity, LivingEntityPatch<LivingEntity>,
        EntityRenderer<LivingEntity, ?>, SkinnedMesh> {
    private final AssetAccessor<SkinnedMesh> mesh;

    public PCustomEntityRenderer(AssetAccessor<SkinnedMesh> mesh) {
        this.mesh = mesh;
    }

    @Override
    protected int getOverlayCoord(LivingEntity entity, LivingEntityPatch<LivingEntity> patch, float partialTick) {
        return OverlayTexture.pack(0, OverlayTexture.v(entity.hurtTime > 5));
    }

    @Override
    public AssetAccessor<SkinnedMesh> getDefaultMesh() {
        return this.mesh;
    }
}
