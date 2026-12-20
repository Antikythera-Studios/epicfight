package yesman.epicfight.client.renderer.patched.item;

import com.google.gson.JsonElement;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.item.EpicFightItems;

import java.util.Objects;

public class RenderKatana extends RenderItemBase {
	private static final String CUSTOM_MODEL_DATA = "CustomModelData";
	
	private final ItemStack sheathStack;
	
	public RenderKatana(JsonElement jsonElement) {
		super(jsonElement);
		
		if (jsonElement.getAsJsonObject().has("sheath")) {
			this.sheathStack = new ItemStack(Objects.requireNonNull(ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(jsonElement.getAsJsonObject().get("sheath").getAsString()))));
		} else {
			this.sheathStack = new ItemStack(EpicFightItems.UCHIGATANA_SHEATH.get());
		}
	}
	
	@Override
	public void renderItemInHand(ItemStack stack, LivingEntityPatch<?> entitypatch, InteractionHand hand, OpenMatrix4f[] poses, MultiBufferSource buffer, PoseStack poseStack, int packedLight, float partialTicks) {
		renderPart(stack, entitypatch, this.getCorrectionMatrix(entitypatch, InteractionHand.MAIN_HAND, poses), buffer, poseStack, packedLight);
		this.copyCustomModelData(stack);
		renderPart(this.sheathStack, entitypatch, this.getCorrectionMatrix(entitypatch, InteractionHand.OFF_HAND, poses), buffer, poseStack, packedLight);
	}
	
	private static void renderPart(ItemStack stack, LivingEntityPatch<?> entitypatch, OpenMatrix4f modelMatrix, MultiBufferSource buffer, PoseStack poseStack, int packedLight) {
		poseStack.pushPose();
		MathUtils.mulStack(poseStack, modelMatrix);
		ItemDisplayContext transformType = mirrorDisplay(entitypatch, stack, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, poseStack);
		itemRenderer.renderStatic(null, stack, transformType, transformType == ItemDisplayContext.THIRD_PERSON_LEFT_HAND, poseStack, buffer, null, packedLight, OverlayTexture.NO_OVERLAY, 0);
		poseStack.popPose();
	}
	
	/// Lets resource packs give the sheath a model that matches a retextured katana
	private void copyCustomModelData(ItemStack katana) {
		CompoundTag tag = katana.getTag();
		
		if (tag != null && tag.contains(CUSTOM_MODEL_DATA)) {
			this.sheathStack.getOrCreateTag().put(CUSTOM_MODEL_DATA, tag.get(CUSTOM_MODEL_DATA));
		} else {
			this.sheathStack.removeTagKey(CUSTOM_MODEL_DATA);
		}
	}
}