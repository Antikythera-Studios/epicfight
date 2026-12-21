package yesman.epicfight.api.client.animation;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/// Blends the legs of an action with the legs of the living motion, then plants the feet with a two-bone inverse kinematics
@OnlyIn(Dist.CLIENT)
public final class HumanoidLegSolver {
	private static final String ROOT = "Root";
	private static final String[] THIGHS = { "Thigh_R", "Thigh_L" };
	private static final String[] LEGS = { "Leg_R", "Leg_L" };
	
	private static final float HALF_SOLE = 0.125F;
	/// How deep a corner of the tilted sole may sink, vanilla-like square feet always sink a bit
	private static final float SOLE_TOLERANCE = 0.05F;
	private static final float MIN_KNEE_BEND = 16.0F * Mth.DEG_TO_RAD;
	private static final float MAX_KNEE_BEND = 140.0F * Mth.DEG_TO_RAD;
	private static final float MAX_PELVIS_DROP = 0.3F;
	private static final float MAX_STRIDE_RATIO = 0.9F;
	private static final int ITERATIONS = 3;
	
	private HumanoidLegSolver() {
	}
	
	/// Writes the solved legs and the pelvis height to the result pose
	public static void solve(LivingEntityPatch<?> entitypatch, Pose livingPose, Pose result) {
		Armature armature = entitypatch.getArmature();
		
		if (!isSupported(armature) || !result.hasTransform(ROOT)) {
			return;
		}
		
		float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
		ClientAnimator animator = entitypatch.getClientAnimator();
		float livingWeight = animator.getLivingLegWeight(partialTick);
		float groundWeight = animator.getGroundedWeight(partialTick);
		
		JointTransform root = result.get(ROOT);
		root.translation().y = Mth.lerp(livingWeight, root.translation().y, livingPose.orElseEmpty(ROOT).translation().y);
		
		Leg[] legs = new Leg[2];
		
		for (int i = 0; i < legs.length; i++) {
			legs[i] = new Leg(armature, livingPose, result, THIGHS[i], LEGS[i], livingWeight);
		}
		
		float pelvisDrop = 0.0F;
		
		for (int iteration = 0; iteration < ITERATIONS; iteration++) {
			plantFeet(legs, groundWeight);
			
			float drop = 0.0F;
			
			for (Leg leg : legs) {
				drop = Math.max(drop, leg.requiredPelvisDrop());
			}
			
			drop = Math.min(drop * groundWeight, MAX_PELVIS_DROP - pelvisDrop);
			pelvisDrop += drop;
			
			for (Leg leg : legs) {
				leg.hip.y -= drop;
				leg.reachTarget();
			}
		}
		
		root.translation().y -= pelvisDrop;
		
		for (Leg leg : legs) {
			leg.store(result);
		}
	}
	
	private static boolean isSupported(Armature armature) {
		for (int i = 0; i < THIGHS.length; i++) {
			if (!armature.hasJoint(THIGHS[i]) || !armature.hasJoint(LEGS[i])) {
				return false;
			}
		}
		
		return armature.hasJoint(ROOT);
	}
	
	/// Lifts the feet under the ground, then lowers both until one of them touches it
	private static void plantFeet(Leg[] legs, float groundWeight) {
		float lowest = Float.MAX_VALUE;
		
		for (Leg leg : legs) {
			float sole = leg.target.y - leg.soleDrop();
			float lift = Math.max(-SOLE_TOLERANCE - sole, 0.0F) * groundWeight;
			leg.target.y += lift;
			lowest = Math.min(lowest, sole + lift);
		}
		
		if (lowest > 0.0F) {
			for (Leg leg : legs) {
				leg.target.y -= lowest * groundWeight;
			}
		}
	}
	
	private static class Leg {
		private final String thighName;
		private final String legName;
		private final float length;
		private final float minReach;
		private final float maxReach;
		private final Quaternionf thighParent;
		private final Quaternionf legParent;
		private final Vector3f hip;
		private final Vector3f target;
		private final Quaternionf thighRotation;
		private final Quaternionf kneeRotation;
		
		private Leg(Armature armature, Pose livingPose, Pose actionPose, String thighName, String legName, float livingWeight) {
			this.thighName = thighName;
			this.legName = legName;
			
			Joint thigh = armature.searchJointByName(thighName);
			Joint leg = armature.searchJointByName(legName);
			this.length = leg.getLocalTransform().toTranslationVector().length();
			this.minReach = reach(MAX_KNEE_BEND);
			this.maxReach = reach(MIN_KNEE_BEND);
			this.legParent = rotationOf(leg.getLocalTransform());
			this.thighParent = rotationOf(armature.getBoundTransformFor(actionPose, armature.searchJointByName(ROOT))).mul(rotationOf(thigh.getLocalTransform()));
			
			OpenMatrix4f actionThigh = armature.getBoundTransformFor(actionPose, thigh);
			OpenMatrix4f livingThigh = armature.getBoundTransformFor(livingPose, thigh);
			OpenMatrix4f actionLeg = armature.getBoundTransformFor(actionPose, leg);
			OpenMatrix4f livingLeg = armature.getBoundTransformFor(livingPose, leg);
			Vector3f actionFoot = this.footOf(actionLeg);
			Vector3f livingFoot = this.footOf(livingLeg);
			Vector3f livingHip = livingThigh.toTranslationVector().toMojangVector();
			this.hip = actionThigh.toTranslationVector().toMojangVector();
			
			// The stride follows the hip joint so the legs don't cross when the pelvis turns
			livingFoot.add(this.hip.x - livingHip.x, 0.0F, this.hip.z - livingHip.z);
			this.target = actionFoot.lerp(livingFoot, livingWeight);
			
			this.thighRotation = rotationOf(actionThigh).slerp(rotationOf(livingThigh), livingWeight);
			Quaternionf actionKnee = rotationOf(actionThigh).conjugate().mul(rotationOf(actionLeg));
			Quaternionf livingKnee = rotationOf(livingThigh).conjugate().mul(rotationOf(livingLeg));
			this.kneeRotation = actionKnee.slerp(livingKnee, livingWeight);
		}
		
		/// [OpenMatrix4f] stores the conjugate of the joml rotation
		private static Quaternionf rotationOf(OpenMatrix4f matrix) {
			return new OpenMatrix4f(matrix).removeScale().toQuaternion().conjugate().normalize();
		}
		
		private Vector3f footOf(OpenMatrix4f legMatrix) {
			return legMatrix.toTranslationVector().toMojangVector().add(rotationOf(legMatrix).transform(new Vector3f(0.0F, this.length, 0.0F)));
		}
		
		private float reach(float kneeBend) {
			return 2.0F * this.length * Mth.cos(kneeBend * 0.5F);
		}
		
		private float soleDrop() {
			Quaternionf rotation = new Quaternionf(this.thighRotation).mul(this.kneeRotation);
			return HALF_SOLE * (Math.abs(rotation.transform(new Vector3f(1.0F, 0.0F, 0.0F)).y) + Math.abs(rotation.transform(new Vector3f(0.0F, 0.0F, 1.0F)).y));
		}
		
		private float requiredPelvisDrop() {
			float dx = this.target.x - this.hip.x;
			float dz = this.target.z - this.hip.z;
			float stride = Mth.sqrt(dx * dx + dz * dz);
			float maxStride = this.maxReach * MAX_STRIDE_RATIO;
			
			if (stride > maxStride) {
				this.target.x = this.hip.x + dx * maxStride / stride;
				this.target.z = this.hip.z + dz * maxStride / stride;
				stride = maxStride;
			}
			
			return this.hip.y - this.target.y - Mth.sqrt(this.maxReach * this.maxReach - stride * stride);
		}
		
		private void reachTarget() {
			Vector3f toTarget = new Vector3f(this.target).sub(this.hip);
			float distance = Mth.clamp(toTarget.length(), this.minReach, this.maxReach);
			this.kneeRotation.rotationX(-2.0F * (float)Math.acos(distance / (2.0F * this.length)));
			
			Vector3f toFoot = this.kneeRotation.transform(new Vector3f(0.0F, this.length, 0.0F)).add(0.0F, this.length, 0.0F);
			this.thighRotation.transform(toFoot);
			this.thighRotation.premul(new Quaternionf().rotationTo(toFoot, toTarget)).normalize();
		}
		
		private void store(Pose pose) {
			rotate(pose, this.thighName, new Quaternionf(this.thighParent).conjugate().mul(this.thighRotation));
			rotate(pose, this.legName, new Quaternionf(this.legParent).conjugate().mul(this.kneeRotation));
		}
		
		private static void rotate(Pose pose, String jointName, Quaternionf rotation) {
			JointTransform transform = pose.orElseEmpty(jointName);
			pose.putJointData(jointName, new JointTransform(transform.translation().copy(), rotation.conjugate(), transform.scale().copy()));
		}
	}
}
