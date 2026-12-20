package yesman.epicfight.api.client.animation;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.PoseMirror;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/// Changes the side of the stance by stepping with one foot after another while the weapon is passed between the hands
@OnlyIn(Dist.CLIENT)
public final class HandSwitchMotion {
	private static final String ROOT = "Root";
	private static final String CHEST = "Chest";
	private static final String[] SIDES = { "_R", "_L" };
	
	private static final float DURATION = 11.0F;
	/// How much faster the motion ends when an action interrupts it
	private static final float INTERRUPTED_SPEED = 4.0F;
	
	private static final float STEP_LENGTH = 0.46F;
	private static final float[] STEP_BEGINS = { 0.04F, 0.5F };
	private static final float MIN_STEP_HEIGHT = 0.05F;
	private static final float MAX_STEP_HEIGHT = 0.16F;
	private static final float STEP_HEIGHT_PER_DISTANCE = 0.3F;
	/// Distance that can be covered by turning on the foot
	private static final float MIN_STEP_DISTANCE = 0.04F;
	private static final float WEIGHT_SHIFT = 0.3F;
	private static final float PELVIS_DIP = 0.035F;
	private static final float MAX_PELVIS_DROP = 0.3F;
	
	private static final float HAND_REACH = 0.44F;
	private static final float HAND_HEIGHT = -0.14F;
	private static final float HAND_DISTANCE = 0.09F;
	private static final float ELBOW_SPREAD = 0.2F;
	private static final float PASS_BEGIN = 0.4F;
	private static final float PASS_LENGTH = 0.2F;
	private static final float TURN_BEGIN = 0.1F;
	private static final float TURN_LENGTH = 0.8F;
	
	private final Pose startPose;
	private final boolean passItem;
	private float progress;
	private float progressO;
	
	HandSwitchMotion(Pose startPose, boolean passItem) {
		this.startPose = startPose;
		this.passItem = passItem;
	}
	
	void tick(boolean interrupted) {
		this.progressO = this.progress;
		this.progress = Math.min(this.progress + (interrupted ? INTERRUPTED_SPEED : 1.0F) / DURATION, 1.0F);
	}
	
	boolean isEnd() {
		return this.progressO >= 1.0F;
	}
	
	private float getProgress(float partialTick) {
		return Mth.lerp(partialTick, this.progressO, this.progress);
	}
	
	/// How much the item has moved to the other hand
	float getItemProgress(float partialTick) {
		return this.passItem ? ease((this.getProgress(partialTick) - PASS_BEGIN) / PASS_LENGTH) : 1.0F;
	}
	
	boolean isItemInPreviousHand() {
		return this.getItemProgress(1.0F) < 0.5F;
	}
	
	Pose apply(LivingEntityPatch<?> entitypatch, Pose targetPose, float partialTick) {
		float progress = this.getProgress(partialTick);
		Pose result = Pose.interpolatePose(this.startPose, targetPose, ease(progress));
		Armature armature = entitypatch.getArmature();
		ClientAnimator animator = entitypatch.getClientAnimator();
		
		if (!isSupported(armature) || !result.hasTransform(ROOT)) {
			return result;
		}
		
		float standingWeight = animator.getGroundedWeight(partialTick) * (1.0F - animator.getLivingLegWeight(partialTick));
		
		if (standingWeight > 0.0F) {
			this.stepOver(armature, targetPose, result, progress, standingWeight);
		}
		
		if (this.passItem) {
			passItem(armature, result, progress);
		}
		
		return result;
	}
	
	private void stepOver(Armature armature, Pose targetPose, Pose result, float progress, float weight) {
		LimbSolver[] legs = new LimbSolver[SIDES.length];
		Vector3f[] starts = new Vector3f[SIDES.length];
		Vector3f[] ends = new Vector3f[SIDES.length];
		
		for (int i = 0; i < SIDES.length; i++) {
			float length = armature.searchJointByName("Leg" + SIDES[i]).getLocalTransform().toTranslationVector().length();
			legs[i] = new LimbSolver(armature, ROOT, "Thigh" + SIDES[i], "Leg" + SIDES[i], new Vector3f(0.0F, length, 0.0F), LimbSolver.KNEE);
			starts[i] = legs[i].tipPosition(armature, this.startPose);
			ends[i] = legs[i].tipPosition(armature, targetPose);
		}
		
		// The front foot steps back first so that the legs never cross
		int first = starts[0].z < starts[1].z ? 0 : 1;
		Vector3f[] feet = new Vector3f[SIDES.length];
		float[] steps = new float[SIDES.length];
		Vector3f lean = new Vector3f();
		
		for (int i = 0; i < SIDES.length; i++) {
			float step = Mth.clamp((progress - STEP_BEGINS[i == first ? 0 : 1]) / STEP_LENGTH, 0.0F, 1.0F);
			float distance = starts[i].distance(ends[i]);
			float lift = Mth.sin(step * Mth.PI);
			steps[i] = ease(step);
			feet[i] = new Vector3f(starts[i]).lerp(ends[i], steps[i]);
			
			if (distance > MIN_STEP_DISTANCE) {
				feet[i].y += lift * Mth.clamp(distance * STEP_HEIGHT_PER_DISTANCE, MIN_STEP_HEIGHT, MAX_STEP_HEIGHT);
			}
			
			// The weight goes to the foot that stays on the ground
			Vector3f standing = new Vector3f(starts[1 - i]).lerp(ends[1 - i], i == first ? 0.0F : 1.0F);
			Vector3f hip = legs[1 - i].originPosition(armature, result);
			lean.add((standing.x - hip.x) * lift, 0.0F, (standing.z - hip.z) * lift);
		}
		
		JointTransform root = result.get(ROOT);
		root.translation().x += lean.x * WEIGHT_SHIFT * weight;
		root.translation().z += lean.z * WEIGHT_SHIFT * weight;
		root.translation().y -= PELVIS_DIP * Mth.sin(progress * Mth.PI) * weight;
		
		float drop = 0.0F;
		
		for (int i = 0; i < SIDES.length; i++) {
			Vector3f hip = legs[i].originPosition(armature, result);
			float stride = Vector3f.distance(hip.x, 0.0F, hip.z, feet[i].x, 0.0F, feet[i].z);
			float reach = legs[i].reach();
			drop = Math.max(drop, hip.y - feet[i].y - Mth.sqrt(Math.max(reach * reach - stride * stride, 0.0F)));
		}
		
		root.translation().y -= Math.min(drop, MAX_PELVIS_DROP) * weight;
		
		for (int i = 0; i < SIDES.length; i++) {
			Vector3f foot = legs[i].tipPosition(armature, result).lerp(feet[i], weight);
			Quaternionf stepping = legs[i].upperRotation(armature, this.startPose).slerp(legs[i].upperRotation(armature, targetPose), steps[i]);
			Vector3f knee = legs[i].upperRotation(armature, result).slerp(stepping, weight).transform(new Vector3f(0.0F, 0.0F, 1.0F));
			legs[i].solve(armature, result, foot, knee);
		}
	}
	
	/// Brings both hands together in front of the chest, where the item changes its hand
	private static void passItem(Armature armature, Pose result, float progress) {
		float weight = Mth.sin(progress * Mth.PI);
		weight *= weight;
		
		Vector3f chest = armature.getBoundTransformFor(result, armature.searchJointByName(CHEST)).toTranslationVector().toMojangVector();
		
		for (String side : SIDES) {
			String arm = "Arm" + side;
			String hand = "Hand" + side;
			JointTransform armTransform = result.orElseEmpty(arm).copy();
			JointTransform handTransform = result.orElseEmpty(hand).copy();
			LimbSolver solver = new LimbSolver(armature, "Shoulder" + side, arm, hand, armature.searchJointByName("Tool" + side).getLocalTransform().toTranslationVector().toMojangVector(), LimbSolver.ELBOW);
			float outward = Math.signum(solver.originPosition(armature, result).x - chest.x);
			Vector3f meeting = new Vector3f(chest.x + outward * HAND_DISTANCE, chest.y + HAND_HEIGHT, chest.z - HAND_REACH);
			
			solver.solve(armature, result, meeting, new Vector3f(outward * ELBOW_SPREAD, -1.0F, 0.0F));
			result.putJointData(arm, JointTransform.interpolate(armTransform, result.get(arm), weight));
			result.putJointData(hand, JointTransform.interpolate(handTransform, result.get(hand), weight));
		}
	}
	
	/// Moves the matrices of the hands from where the item was held to where it's held now, it turns to the other side on the whole way
	OpenMatrix4f[] blendItemPoses(Armature armature, OpenMatrix4f[] poses, float partialTick) {
		if (!this.passItem) {
			return poses;
		}
		
		float itemProgress = this.getItemProgress(partialTick);
		float turnProgress = ease((this.getProgress(partialTick) - TURN_BEGIN) / TURN_LENGTH);
		OpenMatrix4f[] previous = PoseMirror.swapSides(armature, poses);
		OpenMatrix4f[] blended = poses.clone();
		
		for (int i = 0; i < poses.length; i++) {
			if (previous[i] != poses[i]) {
				JointTransform from = JointTransform.fromMatrix(previous[i]);
				JointTransform to = JointTransform.fromMatrix(poses[i]);
				JointTransform passed = JointTransform.interpolate(from, to, itemProgress);
				passed.rotation().set(JointTransform.interpolate(from, to, turnProgress).rotation());
				blended[i] = passed.toMatrix();
			}
		}
		
		return blended;
	}
	
	private static boolean isSupported(Armature armature) {
		for (String side : SIDES) {
			for (String joint : new String[] { "Thigh", "Leg", "Shoulder", "Arm", "Hand", "Tool" }) {
				if (!armature.hasJoint(joint + side)) {
					return false;
				}
			}
		}
		
		return armature.hasJoint(ROOT) && armature.hasJoint(CHEST);
	}
	
	private static float ease(float progress) {
		float clamped = Mth.clamp(progress, 0.0F, 1.0F);
		return clamped * clamped * (3.0F - 2.0F * clamped);
	}
}
