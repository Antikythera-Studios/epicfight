package yesman.epicfight.client.renderer.patched.layer;

import java.util.function.Function;

import javax.annotation.Nullable;


import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public class WrappedConditionalLayer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends EntityModel<?>, R extends RenderLayer<?, ?>> extends PatchedLayer<E, T, M, R> {
	private final PatchedLayer<E, T, M, R> layer;
	private final Function<LivingEntityPatch<?>, Boolean> renderCondition;
	
	public WrappedConditionalLayer(PatchedLayer<E, T, M, R> layer, Function<LivingEntityPatch<?>, Boolean> renderCondition) {
		this.layer = layer;
		this.renderCondition = renderCondition;
	}

	@Override
	protected boolean submitLayer(E entity, T patch, @Nullable R original, RenderLivingPreEvent event, OpenMatrix4f[] poses) {
		return !this.renderCondition.apply(patch) || this.layer.submit(entity, patch, original, event, poses);
	}
}
