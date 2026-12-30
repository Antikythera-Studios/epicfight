package yesman.epicfight.client.renderer.patched.layer;

import java.util.Map;

import com.google.common.collect.ImmutableMap;

import net.minecraft.client.model.animal.golem.IronGolemModel;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.layers.IronGolemCrackinessLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Crackiness;
import net.minecraft.world.entity.animal.golem.IronGolem;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.mesh.IronGolemMesh;
import yesman.epicfight.world.capabilities.entitypatch.mob.IronGolemPatch;

public class PatchedGolemCrackLayer extends ModelRenderLayer<IronGolem, IronGolemPatch, IronGolemModel, IronGolemCrackinessLayer, IronGolemMesh> {
	private static final Map<Crackiness.Level, Identifier> CRACK_MAP = ImmutableMap.of(
			Crackiness.Level.LOW, Identifier.withDefaultNamespace("textures/entity/iron_golem/iron_golem_crackiness_low.png"),
			Crackiness.Level.MEDIUM, Identifier.withDefaultNamespace("textures/entity/iron_golem/iron_golem_crackiness_medium.png"),
			Crackiness.Level.HIGH, Identifier.withDefaultNamespace("textures/entity/iron_golem/iron_golem_crackiness_high.png"));
	
	public PatchedGolemCrackLayer(AssetAccessor<IronGolemMesh> mesh) {
		super(mesh);
	}

	@Override
	protected boolean submitLayer(IronGolem entity, IronGolemPatch patch, IronGolemCrackinessLayer original, RenderLivingPreEvent event, OpenMatrix4f[] poses) {
		Identifier texture = CRACK_MAP.get(entity.getCrackiness());
		if (texture == null || event.getState().isInvisible) {
			return true;
		}
		IronGolemMesh model = this.mesh.get();
		if (model == null) {
			return false;
		}
		model.initialize();
		model.submit(event.getPoseStack(), event.getCollector(), RenderTypes.entityCutout(texture), event.getPackedLight(),
			1, 1, 1, 1, OverlayTexture.NO_OVERLAY, patch.getArmature(), poses);
		return true;
	}
}
