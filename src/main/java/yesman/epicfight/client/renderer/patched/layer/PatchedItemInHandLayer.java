package yesman.epicfight.client.renderer.patched.layer;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.ClientEngine;
import yesman.epicfight.client.events.engine.RenderEngine;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

public class PatchedItemInHandLayer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends EntityModel<E>> extends PatchedLayer<E, T, M, RenderLayer<E, M>> {
	@Override
	protected void renderLayer(T entitypatch, E entityliving, RenderLayer<E, M> vanillaLayer, PoseStack postStack, MultiBufferSource buffer, int packedLight, OpenMatrix4f[] poses, float bob, float yRot, float xRot, float partialTicks) {
		ItemStack mainHandStack = entitypatch.getHoldingItemStack(InteractionHand.MAIN_HAND);
		OpenMatrix4f[] itemPoses = entitypatch.getClientAnimator().getItemPoses(poses, partialTicks);
		RenderEngine renderEngine = ClientEngine.getInstance().renderEngine;
		
		if (mainHandStack.getItem() != Items.AIR) {
			renderEngine.getItemRenderer(mainHandStack).renderItemInHand(mainHandStack, entitypatch, InteractionHand.MAIN_HAND, itemPoses, buffer, postStack, packedLight, partialTicks);
		}
		
		ItemStack offHandStack = entitypatch.getHoldingItemStack(InteractionHand.OFF_HAND);
		
		if (entitypatch.isOffhandItemValid() || isCarriedInOffhand(entitypatch)) {
			renderEngine.getItemRenderer(offHandStack).renderItemInHand(offHandStack, entitypatch, InteractionHand.OFF_HAND, itemPoses, buffer, postStack, packedLight, partialTicks);
		}
	}
	
	/// Whether the offhand has a weapon that waits for the other hand to be free
	private static boolean isCarriedInOffhand(LivingEntityPatch<?> entitypatch) {
		CapabilityItem offHandCap = entitypatch.getHoldingItemCapability(InteractionHand.OFF_HAND);
		
		return offHandCap.canLeadFromOffhand() && !offHandCap.canBePlacedOffhand() && entitypatch.getHoldingItemCapability(InteractionHand.MAIN_HAND).canUseOffhand(entitypatch);
	}
}
