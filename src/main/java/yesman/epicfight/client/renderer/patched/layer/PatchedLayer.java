package yesman.epicfight.client.renderer.patched.layer;

import javax.annotation.Nullable;


import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public abstract class PatchedLayer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends EntityModel<?>, R extends RenderLayer<?, ?>> {
	public final boolean submit(E entity, T entityPatch, @Nullable RenderLayer<?, ?> original, RenderLivingPreEvent event, OpenMatrix4f[] poses) {
		return this.submitLayer(entity, entityPatch, this.castLayer(original), event, poses);
	}

	/// Returns whether this layer replaced the original vanilla submission.
	protected boolean submitLayer(E entity, T entityPatch, @Nullable R original, RenderLivingPreEvent event, OpenMatrix4f[] poses) {
		return false;
	}
	
	@SuppressWarnings("unchecked")
	protected R castLayer(RenderLayer<?, ?> layer) {
		return (R)layer;
	}
}
