package yesman.epicfight.client.renderer.patched.layer;

import java.util.List;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.client.model.rebake.VanillaPoseSync;
import yesman.epicfight.api.client.model.rebake.WornRebaker;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.main.EpicFightMod;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/// Draws the render layers of other mods on the animated model, by rebaking what they draw.
public class SyncedModelLayer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends EntityModel<E>> extends PatchedLayer<E, T, M, RenderLayer<E, M>> {
	private static String keyFor(RenderLayer<?, ?> layer, LivingEntity entity) {
		StringBuilder worn = new StringBuilder("layer/" + layer.getClass().getName() + "@" + Integer.toHexString(System.identityHashCode(layer)));

		for (EquipmentSlot slot : new EquipmentSlot[] {
				EquipmentSlot.HEAD, EquipmentSlot.CHEST,
				EquipmentSlot.LEGS, EquipmentSlot.FEET }) {
			ResourceLocation id = BuiltInRegistries.ITEM
				.getKey(entity.getItemBySlot(slot).getItem());
			worn.append('/').append(id);
		}

		return worn.toString();
	}

	/// Pulls a layer that lies flat on the skin towards the camera, by as much as vanilla does for armor.
	private static void pullForward(PoseStack poseStack) {
		if (RenderSystem.getProjectionMatrix().m33() == 0.0F) {
			poseStack.last().pose().scaleLocal(0.99975586F);
		} else {
			poseStack.last().pose().translateLocal(0.0F, 0.0F, 0.05F);
		}
	}

	@Override
	protected void renderLayer(T entitypatch, E entityliving, RenderLayer<E, M> vanillaLayer, PoseStack poseStack, MultiBufferSource buffer, int packedLight,
			OpenMatrix4f[] poses, float bob, float yRot, float xRot, float partialTicks) {
		if (vanillaLayer == null) {
			return;
		}

		String key = keyFor(vanillaLayer, entityliving);
		List<WornRebaker.Baked> worn = WornRebaker.bake(key,
			entityliving, entitypatch.getArmature(),
			(atRest, buffers) -> vanillaLayer.render(atRest, buffers, 0, entityliving, 0.0F, 0.0F, partialTicks, bob, yRot, xRot));

		if (worn != null) {
			List<RenderType> now = WornRebaker.typesNow(WornRebaker.wornBy(entityliving, key), worn,
				(atRest, buffers) -> vanillaLayer.render(atRest, buffers, packedLight, entityliving,
					0.0F, 0.0F, partialTicks, bob, yRot, xRot));

			if (now == null) {
				return;
			}

			poseStack.pushPose();

			try {
				pullForward(poseStack);

				for (int i = 0; i < worn.size(); i++) {
					WornRebaker.Baked pass = worn.get(i);
					pass.mesh().initialize();
					pass.mesh().draw(poseStack, buffer, now.get(i), packedLight,
						1.0F, 1.0F, 1.0F, 1.0F, OverlayTexture.NO_OVERLAY,
						entitypatch.getArmature(), poses);
				}
			} finally {
				poseStack.popPose();
			}

			return;
		}

		poseStack.pushPose();

		try {
			pullForward(poseStack);
			VanillaPoseSync.pushPartSpace(poseStack);
			vanillaLayer.render(poseStack, buffer, packedLight, entityliving, 0.0F, 0.0F, partialTicks, bob, yRot, xRot);
		} catch (Exception e) {
			EpicFightMod.LOGGER.debug("A render layer failed to draw: {}", e.toString());
		} finally {
			poseStack.popPose();
		}
	}
}
