package yesman.epicfight.client.renderer.patched.layer;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.events.engine.RenderEngine;
import yesman.epicfight.client.renderer.patched.item.HeldItemSubmission;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public class PatchedItemInHandLayer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends EntityModel<?>>
        extends PatchedLayer<E, T, M, RenderLayer<?, ?>> {
    @Override
    protected boolean submitLayer(E entity, T patch, RenderLayer<?, ?> original, RenderLivingPreEvent event, OpenMatrix4f[] poses) {
        for (InteractionHand hand : InteractionHand.values()) {
            boolean valid = hand == InteractionHand.MAIN_HAND ? patch.isMainhandItemValid() : patch.isOffhandItemValid();
            var stack = entity.getItemInHand(hand);
            if (valid && !stack.isEmpty() && HeldItemSubmission.visibleInHand(entity, hand, stack)) {
                var itemRenderer = RenderEngine.getInstance().getItemRenderer(stack);
                if (itemRenderer != null) {
                    itemRenderer.renderItemInHand(stack, patch, hand, poses, event.getCollector(), event.getPoseStack(),
                        event.getPackedLight(), event.getPartialTick());
                }
            }
        }
        return true;
    }
}
