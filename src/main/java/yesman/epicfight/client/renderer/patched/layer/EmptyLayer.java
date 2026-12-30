package yesman.epicfight.client.renderer.patched.layer;


import net.minecraft.client.model.EntityModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public class EmptyLayer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends EntityModel<?>> extends UniqueLayer<E, T, M> {
	@Override
	protected boolean submitLayer(E entity, T patch, RenderLayer<?, ?> layer, RenderLivingPreEvent event, OpenMatrix4f[] poses) {
		return true;
	}

}
