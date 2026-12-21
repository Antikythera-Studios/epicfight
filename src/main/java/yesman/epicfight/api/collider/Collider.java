package yesman.epicfight.api.collider;

import java.util.List;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.entity.PartEntity;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.PoseMirror;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.model.armature.types.ToolHolderArmature;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public abstract class Collider {
	protected final Vec3 modelCenter;
	protected final AABB outerAABB;
	protected Vec3 worldCenter;
	
	public Collider(Vec3 center, @Nullable AABB outerAABB) {
		this.modelCenter = center;
		this.outerAABB = outerAABB;
		this.worldCenter = new Vec3(0.0D, 0.0D, 0.0D);
	}
	
	protected void transform(OpenMatrix4f mat) {
		this.worldCenter = OpenMatrix4f.transform(mat, this.modelCenter);
	}
	
	public List<Entity> updateAndSelectCollideEntity(LivingEntityPatch<?> entitypatch, AttackAnimation attackAnimation, float prevElapsedTime, float elapsedTime, Joint joint, float attackSpeed) {
		OpenMatrix4f transformMatrix;
		Armature armature = entitypatch.getArmature();
		
		if (armature.rootJoint.equals(joint)) {
			Pose rootPose = new Pose();
			rootPose.putJointData("Root", JointTransform.empty());
			attackAnimation.modifyPose(attackAnimation, rootPose, entitypatch, elapsedTime, 1.0F);
			transformMatrix = rootPose.orElseEmpty("Root").getAnimationBoundMatrix(armature.rootJoint, new OpenMatrix4f()).removeTranslation();
		} else {
			transformMatrix = armature.getBoundTransformFor(attackAnimation.getPoseByTime(entitypatch, elapsedTime, 1.0F), joint);
		}
		
		this.applyReach(entitypatch, joint, transformMatrix);
		
		if (entitypatch.isMirrorMode()) {
			PoseMirror.mirror(transformMatrix);
		}
		
		OpenMatrix4f toWorldCoord = OpenMatrix4f.createTranslation(-(float)entitypatch.getOriginal().getX(), (float)entitypatch.getOriginal().getY(), -(float)entitypatch.getOriginal().getZ());
		transformMatrix.mulFront(toWorldCoord.mulBack(entitypatch.getModelMatrix(1.0F)));
		this.transform(transformMatrix);
		
		return this.getCollideEntities(entitypatch.getOriginal());
	}
	
	/// The distance from the joint to the far end of the collider, along the weapon.
	protected double getLength() {
		return Math.abs(this.modelCenter.z);
	}
	
	/// Stretches a collider held in a hand along the weapon, so it covers the extra entity reach of a player and the [LivingEntityPatch#getReach] the weapon keeps from its target.
	protected void applyReach(LivingEntityPatch<?> entitypatch, Joint joint, OpenMatrix4f transformMatrix) {
		if (!(entitypatch.getArmature() instanceof ToolHolderArmature armature)) {
			return;
		}
		
		boolean rightHand = joint.getName().equals(armature.rightToolJoint().getName());
		
		if (!rightHand && !joint.getName().equals(armature.leftToolJoint().getName())) {
			return;
		}
		
		double length = this.getLength();
		
		if (length < 0.01D) {
			return;
		}
		
		double reachLength = length;
		
		if (entitypatch.getOriginal() instanceof Player player) {
			AttributeInstance reach = player.getAttribute(ForgeMod.ENTITY_REACH.get());
			
			if (reach != null) {
				reachLength += reach.getValue() - reach.getAttribute().getDefaultValue();
			}
		}
		
		reachLength = Math.max(reachLength, entitypatch.getReach(rightHand ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND));
		
		if (Math.abs(reachLength - length) > 0.001D) {
			transformMatrix.mulBack(OpenMatrix4f.createScale(1.0F, 1.0F, (float)Math.max(reachLength / length, 0.25D)));
		}
	}
	
	public List<Entity> getCollideEntities(Entity entity) {
		List<Entity> list = entity.level().getEntities(entity, this.getHitboxAABB(), (e) -> {
			if (e instanceof PartEntity<?> partEntity) {
				if (partEntity.getParent().is(entity)) {
					return false;
				}
			}
			
			if (e.isSpectator()) {
				return false;
			}
			
			return this.isCollide(e);
		});
		
		return list;
	}
	
	/** Display on debug mode **/
	@OnlyIn(Dist.CLIENT)
	public abstract void drawInternal(PoseStack poseStack, VertexConsumer vertexConsumer, Armature armature, Joint joint, Pose pose1, Pose pose2, float partialTicks, int colliderColor);
	
	/** Display on debug mode **/
	@OnlyIn(Dist.CLIENT)
	public void draw(PoseStack poseStack, MultiBufferSource buffer, LivingEntityPatch<?> entitypatch, AttackAnimation animation, Joint joint, float prevElapsedTime, float elapsedTime, float partialTicks, float attackSpeed) {
		Armature armature = entitypatch.getArmature();
		EntityState state = animation.getState(entitypatch, elapsedTime);
		EntityState prevState = animation.getState(entitypatch, prevElapsedTime);
		boolean attacking = prevState.attacking() || state.attacking() || (prevState.getLevel() < 2 && state.getLevel() > 2);
		Pose prevPose;
		Pose currentPose;
		
		if (joint.getName().equals(armature.rootJoint.getName())) {
			prevPose = new Pose();
			currentPose = new Pose();
			prevPose.putJointData("Root", JointTransform.empty());
			currentPose.putJointData("Root", JointTransform.empty());
			animation.modifyPose(animation, prevPose, entitypatch, prevElapsedTime, 0.0F);
			animation.modifyPose(animation, currentPose, entitypatch, elapsedTime, 1.0F);
		} else {
			prevPose = animation.getPoseByTime(entitypatch, prevElapsedTime, 0.0F);
			currentPose = animation.getPoseByTime(entitypatch, elapsedTime, 1.0F);
		}
		
		poseStack.pushPose();
		poseStack.scale(entitypatch.getMirrorSign(), 1.0F, 1.0F);
		this.drawInternal(poseStack, buffer.getBuffer(this.getRenderType()), armature, joint, prevPose, currentPose, partialTicks, attacking ? 0xFFFF0000 : -1);
		poseStack.popPose();
	}
	
	public abstract Collider deepCopy();
	
	public abstract boolean isCollide(Entity opponent);
	
	@OnlyIn(Dist.CLIENT)
	public abstract RenderType getRenderType();
	
	protected AABB getHitboxAABB() {
		return this.outerAABB.move(-this.worldCenter.x, this.worldCenter.y, -this.worldCenter.z);
	}
	
	public CompoundTag serialize(CompoundTag resultTag) {
		return resultTag;
	}
	
	@Override
	public String toString() {
		return this.getClass().getSimpleName() + " center: " + this.modelCenter;
	}
}
