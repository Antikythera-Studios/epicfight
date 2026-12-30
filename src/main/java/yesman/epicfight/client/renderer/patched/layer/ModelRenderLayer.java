package yesman.epicfight.client.renderer.patched.layer;


import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public abstract class ModelRenderLayer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends EntityModel<?>, R extends RenderLayer<?, ?>, AM extends SkinnedMesh> extends PatchedLayer<E, T, M, R> {
	protected final AssetAccessor<AM> mesh;
	
	public ModelRenderLayer(AssetAccessor<AM> mesh) {
		this.mesh = mesh;
	}
	
	protected void initMesh() {
		if (this.mesh != null) {
			this.mesh.get().initialize();
		}
	}
}
