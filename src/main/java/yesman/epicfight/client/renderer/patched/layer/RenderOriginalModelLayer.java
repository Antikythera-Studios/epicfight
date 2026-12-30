package yesman.epicfight.client.renderer.patched.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public class RenderOriginalModelLayer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends EntityModel<?>> extends PatchedLayer<E, T, M, RenderLayer<?, ?>> {
	private final String parentJoint;
	private final Vec3f vec;
	private final Vec3f rot;
	
	public RenderOriginalModelLayer(String parentJoint, Vec3f vec, Vec3f rot) {
		this.parentJoint = parentJoint;
		this.vec = vec;
		this.rot = rot;
	}
	
	@Override
	@SuppressWarnings({"rawtypes", "unchecked"})
	protected boolean submitLayer(E entity, T entityPatch, RenderLayer<?, ?> vanillaLayer, RenderLivingPreEvent event, OpenMatrix4f[] poses) {
		if (vanillaLayer == null) {
			return false;
		}
		var joint = entityPatch.getArmature().searchJointByName(this.parentJoint);
		if (joint == null) {
			return false;
		}
		OpenMatrix4f modelMatrix = poses[joint.getId()];
		PoseStack poseStack = event.getPoseStack();
		
		poseStack.pushPose();
		try {
			MathUtils.mulStack(poseStack, modelMatrix);
			poseStack.translate(this.vec.x, this.vec.y, this.vec.z);
			poseStack.rotateDegrees(Axis.YP, this.rot.y);
			poseStack.rotateDegrees(Axis.XP, this.rot.x);
			poseStack.rotateDegrees(Axis.ZP, this.rot.z);
			poseStack.scale(-1, -1, 1);
			var state = event.getState();
			RenderLayer layer = vanillaLayer;
			layer.getParentModel().setupAnim(state);
			layer.submit(poseStack, event.getCollector(), event.getPackedLight(), state, state.yRot, state.xRot);
			return true;
		} finally {
			poseStack.popPose();
		}
	}
}
