package yesman.epicfight.api.animation;

import java.util.Set;

import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;

/// Reflects poses across the plane that splits the body into the left and right side
public final class PoseMirror {
	private static final String RIGHT = "_R";
	private static final String LEFT = "_L";
	private static final String ROOT = "Root";
	private static final String TORSO = "Torso";
	private static final String CHEST = "Chest";
	private static final float WAIST_TURN = 0.3F;
	/// The joints that carry the stance of the body
	private static final Set<String> LOWER_BODY = Set.of(ROOT, "Thigh_R", "Leg_R", "Knee_R", "Thigh_L", "Leg_L", "Knee_L");
	
	private PoseMirror() {
	}
	
	/// The name of the joint on the other side of the body, joints in the middle return their own name
	public static String mirrorJoint(String jointName) {
		if (jointName.endsWith(RIGHT)) {
			return jointName.substring(0, jointName.length() - RIGHT.length()) + LEFT;
		}
		
		if (jointName.endsWith(LEFT)) {
			return jointName.substring(0, jointName.length() - LEFT.length()) + RIGHT;
		}
		
		return jointName;
	}
	
	public static Joint mirrorJoint(Armature armature, Joint joint) {
		String mirrored = mirrorJoint(joint.getName());
		return armature.hasJoint(mirrored) ? armature.searchJointByName(mirrored) : joint;
	}
	
	public static Pose mirror(Pose pose) {
		Pose mirrored = new Pose();
		pose.forEachEnabledTransforms((name, transform) -> mirrored.putJointData(mirrorJoint(name), transform.mirror()));
		return mirrored;
	}
	
	/// Moves anything attached to the joint to the other side of the model
	public static OpenMatrix4f mirror(OpenMatrix4f boundTransform) {
		return boundTransform.mulFront(OpenMatrix4f.createScale(-1.0F, 1.0F, 1.0F));
	}
	
	/// Exchanges the matrices of both sides
	public static OpenMatrix4f[] swapSides(Armature armature, OpenMatrix4f[] poses) {
		OpenMatrix4f[] swapped = new OpenMatrix4f[poses.length];
		
		for (int i = 0; i < poses.length; i++) {
			swapped[i] = poses[mirrorJoint(armature, armature.searchJointById(i)).getId()];
		}
		
		return swapped;
	}
	
	/// Moves the upper body to the other side while the legs keep the stance they have in the original clip
	///
	/// @param withHips Whether the clip is played with its own hips, the turn of the upper body is included then
	public static AnimationClip mirrorUpperBody(AnimationClip clip, Armature armature, boolean withHips) {
		AnimationClip result = new AnimationClip();
		
		clip.getJointTransforms().forEach((name, sheet) -> {
			TransformSheet copied = sheet.copyAll();
			
			if (!LOWER_BODY.contains(name)) {
				Keyframe[] keyframes = copied.getKeyframes();
				
				for (int i = 0; i < keyframes.length; i++) {
					keyframes[i] = new Keyframe(keyframes[i].time(), withHips ? mirrorUpperJoint(clip, armature, name, keyframes[i]) : keyframes[i].transform().mirror());
				}
			}
			
			result.addJointTransform(LOWER_BODY.contains(name) ? name : mirrorJoint(name), copied);
		});
		
		result.setClipTime(clip.getClipTime());
		
		return result;
	}
	
	/// The hips aren't mirrored, so the turn they would have made is shared by the waist and the chest
	private static JointTransform mirrorUpperJoint(AnimationClip clip, Armature armature, String name, Keyframe keyframe) {
		JointTransform mirrored = keyframe.transform().mirror();
		
		if (!TORSO.equals(name) && !CHEST.equals(name) || !clip.hasJointTransform(ROOT) || !clip.hasJointTransform(TORSO)) {
			return mirrored;
		}
		
		Joint torso = armature.searchJointByName(TORSO);
		JointTransform root = clip.getJointTransform(ROOT).getInterpolatedTransform(keyframe.time());
		JointTransform torsoTransform = clip.getJointTransform(TORSO).getInterpolatedTransform(keyframe.time());
		OpenMatrix4f mirroredTorso = torsoTransform.mirror().toMatrix();
		JointTransform attached = JointTransform.fromMatrix(keepParent(root.toMatrix(), root.mirror().toMatrix(), torso).mulBack(mirroredTorso));
		JointTransform shared = JointTransform.interpolate(torsoTransform, attached, WAIST_TURN);
		
		if (TORSO.equals(name)) {
			return shared;
		}
		
		return JointTransform.fromMatrix(keepParent(shared.toMatrix(), attached.toMatrix(), armature.searchJointByName(CHEST)).mulBack(mirrored.toMatrix()));
	}
	
	/// The transform that puts the joint to where it would be if the parent had the other transform
	private static OpenMatrix4f keepParent(OpenMatrix4f parent, OpenMatrix4f otherParent, Joint joint) {
		return OpenMatrix4f.invert(joint.getLocalTransform(), null)
			.mulBack(OpenMatrix4f.invert(parent, null))
			.mulBack(otherParent)
			.mulBack(joint.getLocalTransform());
	}
}
