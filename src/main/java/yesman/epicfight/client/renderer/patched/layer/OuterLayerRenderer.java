package yesman.epicfight.client.renderer.patched.layer;


import net.minecraft.client.model.monster.zombie.DrownedModel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.DrownedOuterLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.monster.zombie.Drowned;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.mesh.HumanoidMesh;
import yesman.epicfight.world.capabilities.entitypatch.mob.DrownedPatch;

public class OuterLayerRenderer extends ModelRenderLayer<Drowned, DrownedPatch, DrownedModel, DrownedOuterLayer, HumanoidMesh> {
	public static final Identifier DROWNED_OUTER_LAYER = Identifier.withDefaultNamespace("textures/entity/zombie/drowned_outer_layer.png");
	
	public OuterLayerRenderer() {
		super(Meshes.BIPED_OUTLAYER);
	}

	@Override
	protected boolean submitLayer(Drowned entity, DrownedPatch patch, DrownedOuterLayer original, RenderLivingPreEvent event, OpenMatrix4f[] poses) {
		HumanoidMesh model = this.mesh.get();
		if (model == null) {
			return false;
		}
		model.initialize();
		model.submit(event.getPoseStack(), event.getCollector(), RenderTypes.entityCutout(DROWNED_OUTER_LAYER),
			event.getPackedLight(), 1, 1, 1, 1, LivingEntityRenderer.getOverlayCoords(event.getState(), 0), patch.getArmature(), poses);
		return true;
	}

	@Override
	protected void initMesh() {
		this.mesh.get().initialize();
	}
}
