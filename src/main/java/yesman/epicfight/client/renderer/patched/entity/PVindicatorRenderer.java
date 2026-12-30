package yesman.epicfight.client.renderer.patched.entity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.renderer.patched.layer.PatchedItemInHandLayer;
import yesman.epicfight.world.capabilities.entitypatch.MobPatch;

public class PVindicatorRenderer extends PIllagerRenderer<AbstractIllager, MobPatch<AbstractIllager>> {
    public PVindicatorRenderer(EntityRendererProvider.Context context, EntityType<?> entityType) {
        super(context, entityType);
        this.addPatchedLayerAlways(ItemInHandLayer.class, new PatchedItemInHandLayer<>() {
            @Override
            protected boolean submitLayer(AbstractIllager entity, MobPatch<AbstractIllager> patch, RenderLayer<?, ?> original,
                                          RenderLivingPreEvent event, OpenMatrix4f[] poses) {
                if (entity.isAggressive()) {
                    super.submitLayer(entity, patch, original, event, poses);
                }
                return true;
            }
        });
    }
}
