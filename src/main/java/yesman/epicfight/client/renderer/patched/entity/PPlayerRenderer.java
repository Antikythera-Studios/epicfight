package yesman.epicfight.client.renderer.patched.entity;

import javax.annotation.Nullable;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.ArrowLayer;
import net.minecraft.client.renderer.entity.layers.BeeStingerLayer;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.UseAnim;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.client.events.engine.RenderEngine;
import yesman.epicfight.client.mesh.HumanoidMesh;
import yesman.epicfight.client.renderer.patched.layer.PatchedArrowLayer;
import yesman.epicfight.client.renderer.patched.layer.PatchedBeeStingerLayer;
import yesman.epicfight.client.renderer.patched.layer.PatchedCapeLayer;
import yesman.epicfight.client.renderer.patched.layer.PatchedItemInHandLayer;
import yesman.epicfight.client.world.capabilites.entitypatch.player.AbstractClientPlayerPatch;
import yesman.epicfight.mixin.client.MixinLivingEntityRenderer;
import yesman.epicfight.model.armature.HumanoidArmature;

public class PPlayerRenderer extends PHumanoidRenderer<AbstractClientPlayer, AbstractClientPlayerPatch<AbstractClientPlayer>, PlayerModel<AbstractClientPlayer>, PlayerRenderer, HumanoidMesh> {
	@Nullable
	private float[] rightArmUsePose;
	@Nullable
	private float[] leftArmUsePose;
	
	public PPlayerRenderer(EntityRendererProvider.Context context, EntityType<?> entityType) {
		super(Meshes.BIPED, context, entityType);
		
		this.addPatchedLayer(ArrowLayer.class, new PatchedArrowLayer<> (context));
		this.addPatchedLayer(BeeStingerLayer.class, new PatchedBeeStingerLayer<> ());
		this.addPatchedLayer(CapeLayer.class, new PatchedCapeLayer());
		this.addPatchedLayer(PlayerItemInHandLayer.class, new PatchedItemInHandLayer<> ());
	}
	
	@Override
	public boolean canReplace(EntityRenderer<?> renderer) {
		return renderer instanceof PlayerRenderer;
	}
	
	@Override
	protected void prepareModel(HumanoidMesh mesh, AbstractClientPlayer entity, AbstractClientPlayerPatch<AbstractClientPlayer> entitypatch, PlayerRenderer renderer) {
		super.prepareModel(mesh, entity, entitypatch, renderer);
		
		PlayerModel<AbstractClientPlayer> model = renderer.getModel();
		
		boolean head = !model.head.visible;
		boolean hat = !model.hat.visible;
		boolean jacket = !model.jacket.visible;
		boolean torso = !model.body.visible;
		boolean leftArm = !model.leftArm.visible;
		boolean leftLeg = !model.leftLeg.visible;
		boolean leftPants = !model.leftPants.visible;
		boolean leftSleeve = !model.leftSleeve.visible;
		boolean rightArm = !model.rightArm.visible;
		boolean rightLeg = !model.rightLeg.visible;
		boolean rightPants = !model.rightPants.visible;
		boolean rightSleeve = !model.rightSleeve.visible;
		
		renderer.setModelProperties(entity);
		
		mesh.head.setHidden(head || !model.head.visible);
		mesh.hat.setHidden(hat || !model.hat.visible);
		mesh.jacket.setHidden(jacket || !model.jacket.visible);
		mesh.torso.setHidden(torso || !model.body.visible);
		mesh.leftArm.setHidden(leftArm || !model.leftArm.visible);
		mesh.leftLeg.setHidden(leftLeg || !model.leftLeg.visible);
		mesh.leftPants.setHidden(leftPants || !model.leftPants.visible);
		mesh.leftSleeve.setHidden(leftSleeve || !model.leftSleeve.visible);
		mesh.rightArm.setHidden(rightArm || !model.rightArm.visible);
		mesh.rightLeg.setHidden(rightLeg || !model.rightLeg.visible);
		mesh.rightPants.setHidden(rightPants || !model.rightPants.visible);
		mesh.rightSleeve.setHidden(rightSleeve || !model.rightSleeve.visible);

		if (RenderEngine.isLocalPlayerInFirstPerson(entity)) {
			mesh.head.setHidden(true);
			mesh.hat.setHidden(true);
		}
	}
	
	@Override
	protected void prepareVanillaModel(AbstractClientPlayer entity, PlayerModel<AbstractClientPlayer> model, LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer, float partialTicks) {
		super.prepareVanillaModel(entity, model, renderer, partialTicks);
		
		this.rightArmUsePose = null;
		this.leftArmUsePose = null;
		
		if (!entity.isUsingItem() || entity.isFallFlying() || model.swimAmount > 0.0F || model.attackTime > 0.0F) {
			return;
		}
		
		UseAnim useAnim = entity.getUseItem().getUseAnimation();
		
		if (useAnim != UseAnim.NONE) {
			return;
		}
		
		boolean rightArmUsed = (entity.getUsedItemHand() == InteractionHand.MAIN_HAND) == (entity.getMainArm() == HumanoidArm.RIGHT);
		float bob = ((MixinLivingEntityRenderer)renderer).invokeGetBob(entity, partialTicks);
		float limbSwingAmount = model.riding || !entity.isAlive() ? 0.0F : Math.min(entity.walkAnimation.speed(partialTicks), 1.0F);
		float limbSwing = model.riding || !entity.isAlive() ? 0.0F : entity.walkAnimation.position() - entity.walkAnimation.speed() * (1.0F - partialTicks);
		
		this.rightArmUsePose = posedByOtherMod(model, model.rightArm, model.rightArmPose, rightArmUsed, Mth.cos(limbSwing * 0.6662F + Mth.PI) * limbSwingAmount, bob, 1.0F);
		this.leftArmUsePose = posedByOtherMod(model, model.leftArm, model.leftArmPose, !rightArmUsed, Mth.cos(limbSwing * 0.6662F) * limbSwingAmount, bob, -1.0F);
	}
	
	/// Returns the arm rotation if it differs from the one vanilla gives, which means a mod posed the arm for the used item.
	@Nullable
	private static float[] posedByOtherMod(PlayerModel<AbstractClientPlayer> model, ModelPart arm, HumanoidModel.ArmPose armPose, boolean usedArm, float swing, float bob, float side) {
		if (armPose != HumanoidModel.ArmPose.EMPTY && armPose != HumanoidModel.ArmPose.ITEM) {
			return null;
		}
		
		float xRot = swing + (model.riding ? -Mth.PI / 5.0F : 0.0F);
		
		if (usedArm && armPose == HumanoidModel.ArmPose.ITEM) {
			xRot = xRot * 0.5F - Mth.PI / 10.0F;
		}
		
		xRot += (model.crouching ? 0.4F : 0.0F) + side * Mth.sin(bob * 0.067F) * 0.05F;
		float zRot = side * (Mth.cos(bob * 0.09F) * 0.05F + 0.05F);
		
		if (Math.abs(arm.xRot - xRot) + Math.abs(arm.yRot) + Math.abs(arm.zRot - zRot) < 0.1F) {
			return null;
		}
		
		return new float[] { arm.xRot, arm.yRot, arm.zRot };
	}
	
	@Override
	public void setJointTransforms(AbstractClientPlayerPatch<AbstractClientPlayer> entitypatch, Armature armature, Pose pose, float partialTicks) {
		super.setJointTransforms(entitypatch, armature, pose, partialTicks);
		
		if (armature instanceof HumanoidArmature humanoidArmature && !entitypatch.getEntityState().inaction()) {
			if (this.rightArmUsePose != null) {
				poseArm(armature, pose, this.rightArmUsePose, humanoidArmature.shoulderR, humanoidArmature.armR, humanoidArmature.elbowR, humanoidArmature.handR);
			}
			
			if (this.leftArmUsePose != null) {
				poseArm(armature, pose, this.leftArmUsePose, humanoidArmature.shoulderL, humanoidArmature.armL, humanoidArmature.elbowL, humanoidArmature.handL);
			}
		}
		
		this.rightArmUsePose = null;
		this.leftArmUsePose = null;
	}
	
	/// Turns the arm joints so the arm points where the vanilla model arm points.
	private static void poseArm(Armature armature, Pose pose, float[] rotation, Joint... joints) {
		OpenMatrix4f armRotation = OpenMatrix4f.createRotatorDeg((float)Math.toDegrees(rotation[2]), Vec3f.Z_AXIS)
			.rotate(-rotation[1], Vec3f.Y_AXIS)
			.rotate(-rotation[0], Vec3f.X_AXIS);
		
		for (Joint joint : joints) {
			OpenMatrix4f current = armature.getBoundTransformFor(pose, joint).removeScale().removeTranslation();
			OpenMatrix4f bind = OpenMatrix4f.invert(joint.getToOrigin(), null).removeScale().removeTranslation();
			OpenMatrix4f target = OpenMatrix4f.mul(armRotation, bind, null);
			pose.orElseEmpty(joint.getName()).overwriteRotation(JointTransform.fromMatrix(OpenMatrix4f.mul(current.invert(), target, null)));
		}
	}
	
	@Override
	public AssetAccessor<HumanoidMesh> getMeshProvider(AbstractClientPlayerPatch<AbstractClientPlayer> entitypatch) {
		return PlayerSkin.Model.SLIM.equals(entitypatch.getOriginal().getSkin().model()) ? Meshes.ALEX : Meshes.BIPED;
	}
	
	@Override
	public AssetAccessor<HumanoidMesh> getDefaultMesh() {
		return Meshes.BIPED;
	}
}