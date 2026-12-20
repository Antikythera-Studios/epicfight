package yesman.epicfight.api.client.animation;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;

/// Bends an arm or a leg so that its tip reaches a position in the model space
@OnlyIn(Dist.CLIENT)
final class LimbSolver {
	private static final Vector3f HINGE = new Vector3f(1.0F, 0.0F, 0.0F);
	/// The direction that elbows and knees fold to around the hinge
	static final float ELBOW = 1.0F;
	static final float KNEE = -1.0F;
	private static final float MAX_STRETCH = 0.995F;
	private static final float EPSILON = 1.0E-4F;
	
	private final Joint parent;
	private final Joint upper;
	private final Joint lower;
	private final Vector3f tip;
	private final float foldDirection;
	
	LimbSolver(Armature armature, String parent, String upper, String lower, Vector3f tip, float foldDirection) {
		this.parent = armature.searchJointByName(parent);
		this.upper = armature.searchJointByName(upper);
		this.lower = armature.searchJointByName(lower);
		this.tip = tip;
		this.foldDirection = foldDirection;
	}
	
	/// [OpenMatrix4f] stores the conjugate of the joml rotation
	static Quaternionf rotationOf(OpenMatrix4f matrix) {
		return new OpenMatrix4f(matrix).removeScale().toQuaternion().conjugate().normalize();
	}
	
	static void rotate(Pose pose, String jointName, Quaternionf rotation) {
		JointTransform transform = pose.orElseEmpty(jointName);
		pose.putJointData(jointName, new JointTransform(transform.translation().copy(), rotation.conjugate(), transform.scale().copy()));
	}
	
	Quaternionf upperRotation(Armature armature, Pose pose) {
		return rotationOf(armature.getBoundTransformFor(pose, this.upper));
	}
	
	Vector3f originPosition(Armature armature, Pose pose) {
		return armature.getBoundTransformFor(pose, this.upper).toTranslationVector().toMojangVector();
	}
	
	Vector3f tipPosition(Armature armature, Pose pose) {
		OpenMatrix4f bound = armature.getBoundTransformFor(pose, this.lower);
		return rotationOf(bound).transform(new Vector3f(this.tip)).add(bound.toTranslationVector().toMojangVector());
	}
	
	float reach() {
		return (this.upperBone().length() + this.tip.length()) * MAX_STRETCH;
	}
	
	private Vector3f upperBone() {
		return this.lower.getLocalTransform().toTranslationVector().toMojangVector();
	}
	
	/// The limb folds only around its hinge, the way the joints are animated
	///
	/// @param pole The direction in the model space that the elbow or the knee points to
	void solve(Armature armature, Pose pose, Vector3f target, Vector3f pole) {
		Vector3f reach = new Vector3f(target).sub(this.originPosition(armature, pose));
		
		if (reach.length() < EPSILON) {
			return;
		}
		
		Quaternionf lowerBase = rotationOf(this.lower.getLocalTransform());
		Vector3f upperBone = this.upperBone();
		Quaternionf fold = new Quaternionf().rotationX(this.foldAngle(lowerBase, upperBone, Math.min(reach.length(), this.reach())));
		Vector3f foldedTip = lowerBase.transform(fold.transform(new Vector3f(this.tip))).add(upperBone);
		Vector3f hinge = lowerBase.transform(new Vector3f(HINGE)).mul(this.foldDirection);
		Quaternionf upperRotation = frameOf(reach, pole).mul(frameOf(foldedTip, new Vector3f(foldedTip).cross(hinge)).conjugate());
		Quaternionf upperBase = rotationOf(armature.getBoundTransformFor(pose, this.parent)).mul(rotationOf(this.upper.getLocalTransform()));
		
		rotate(pose, this.upper.getName(), upperBase.conjugate().mul(upperRotation));
		rotate(pose, this.lower.getName(), fold);
	}
	
	/// The angle that brings the tip to the distance from the origin of the limb
	private float foldAngle(Quaternionf lowerBase, Vector3f upperBone, float distance) {
		Vector3f bone = new Quaternionf(lowerBase).conjugate().transform(new Vector3f(upperBone));
		float cos = bone.y * this.tip.y + bone.z * this.tip.z;
		float sin = bone.z * this.tip.y - bone.y * this.tip.z;
		float projection = (distance * distance - upperBone.lengthSquared() - this.tip.lengthSquared()) * 0.5F - bone.x * this.tip.x;
		float offset = (float)Math.acos(Mth.clamp(projection / Mth.sqrt(cos * cos + sin * sin), -1.0F, 1.0F));
		
		return (float)Math.atan2(sin, cos) + this.foldDirection * offset;
	}
	
	/// The rotation with the y axis along the direction and the z axis as close to the pole as possible
	private static Quaternionf frameOf(Vector3f direction, Vector3f pole) {
		Vector3f y = new Vector3f(direction).normalize();
		Vector3f x = new Vector3f(y).cross(pole).normalize();
		Vector3f z = new Vector3f(x).cross(y);
		return new Quaternionf().setFromNormalized(new Matrix3f(x, y, z));
	}
}
