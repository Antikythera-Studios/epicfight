package yesman.epicfight.client.renderer.patched.layer;


import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public class PatchedEyesLayer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends EntityModel<?>, AM extends SkinnedMesh> extends ModelRenderLayer<E, T, M, EyesLayer<?, ?>, AM> {
	private final RenderType renderType;
	
	public PatchedEyesLayer(Identifier eyeTexture, AssetAccessor<AM> mesh) {
		super(mesh);
		this.renderType = RenderTypes.eyes(eyeTexture);
	}

	@Override
	protected boolean submitLayer(E entity, T patch, EyesLayer<?, ?> original, RenderLivingPreEvent event, OpenMatrix4f[] poses) {
		AM model = this.mesh.get();
		if (model == null) {
			return false;
		}
		model.initialize();
		model.submit(event.getPoseStack(), event.getCollector(), this.renderType, LightCoordsUtil.FULL_BRIGHT,
			1, 1, 1, 1, OverlayTexture.NO_OVERLAY, patch.getArmature(), poses);
		return true;
	}
}
