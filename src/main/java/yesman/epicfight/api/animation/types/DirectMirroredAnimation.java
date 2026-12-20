package yesman.epicfight.api.animation.types;

import java.util.Optional;

import net.minecraft.resources.ResourceLocation;
import yesman.epicfight.api.animation.AnimationClip;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.PoseMirror;
import yesman.epicfight.api.animation.property.AnimationProperty;
import yesman.epicfight.api.client.animation.property.ClientAnimationProperties;
import yesman.epicfight.api.client.animation.property.JointMaskEntry;
import yesman.epicfight.main.EpicFightSharedConstants;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/// Plays another animation with the hands of the other side, so it doesn't need an animation file of its own.
/// The legs keep the stance of the original. A resource pack can still provide the file to replace the result.
public class DirectMirroredAnimation extends DirectStaticAnimation {
	private static final String ROOT = "Root";
	
	private final StaticAnimation original;
	/// The clip for the masks that leave the hips to the living motion
	private AnimationClip upperBodyClip;
	private JointMaskEntry originalMask;
	private JointMaskEntry mirroredMask;
	
	public DirectMirroredAnimation(float transitionTime, boolean repeatPlay, ResourceLocation registryName, StaticAnimation original) {
		super(transitionTime, repeatPlay, registryName, original.getArmature());
		
		this.original = original;
	}
	
	@Override
	public void loadAnimation() {
		if (this.hasAnimationFile()) {
			super.loadAnimation();
			return;
		}
		
		this.animationClip = PoseMirror.mirrorUpperBody(this.original.getAnimationClip(), this.armature.get(), true);
		this.animationClip.bakeKeyframes();
		this.upperBodyClip = PoseMirror.mirrorUpperBody(this.original.getAnimationClip(), this.armature.get(), false);
		this.upperBodyClip.bakeKeyframes();
	}
	
	@Override
	public Pose getPoseByTime(LivingEntityPatch<?> entitypatch, float time, float partialTicks) {
		Pose pose = this.isPlayedWithoutHips(entitypatch) ? this.upperBodyClip.getPoseInTime(time) : this.getRawPose(time);
		this.modifyPose(this, pose, entitypatch, time, partialTicks);
		
		return pose;
	}
	
	private boolean isPlayedWithoutHips(LivingEntityPatch<?> entitypatch) {
		if (this.getAnimationClip() == null || this.upperBodyClip == null || !entitypatch.isLogicalClient()) {
			return false;
		}
		
		return this.getProperty(ClientAnimationProperties.JOINT_MASK).map(mask -> mask.isMasked(entitypatch.currentLivingMotion, ROOT)).orElse(false);
	}
	
	private boolean hasAnimationFile() {
		return AnimationManager.getAnimationResourceManager() != null && AnimationManager.getAnimationResourceManager().getResource(this.getLocation()).isPresent();
	}
	
	@SuppressWarnings("unchecked")
	@Override
	public <V> Optional<V> getProperty(AnimationProperty<V> propertyType) {
		// The masks of a generated clip have to match it, whatever the properties of the other hand say
		if (EpicFightSharedConstants.isPhysicalClient() && propertyType == ClientAnimationProperties.JOINT_MASK && !this.hasAnimationFile()) {
			return (Optional<V>)this.original.getProperty(propertyType).map(mask -> this.mirrorMask((JointMaskEntry)mask));
		}
		
		return super.getProperty(propertyType).or(() -> this.original.getProperty(propertyType));
	}
	
	private JointMaskEntry mirrorMask(JointMaskEntry mask) {
		if (this.originalMask != mask) {
			this.originalMask = mask;
			this.mirroredMask = mask.mirror();
		}
		
		return this.mirroredMask;
	}
}
