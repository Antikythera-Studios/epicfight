package yesman.epicfight.api.client.animation;

import java.util.Map;

import org.joml.Quaternionf;

import com.mojang.datafixers.util.Pair;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.animation.types.LayerOffAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/// Turns the chest of a mirrored animation to the other side when the hips keep following the living motion
@OnlyIn(Dist.CLIENT)
public final class MirroredChest {
	private static final String TORSO = "Torso";
	/// How much of the turn is made by the waist
	private static final float WAIST_TURN = 0.3F;
	
	private MirroredChest() {
	}
	
	public static void turn(LivingEntityPatch<?> entitypatch, Pose result, Layer.Priority priority, Joint chest, Map<Layer.Priority, Pair<AssetAccessor<? extends DynamicAnimation>, Pose>> poses) {
		Armature armature = entitypatch.getArmature();
		
		if (!armature.hasJoint(TORSO)) {
			return;
		}
		
		Joint torso = armature.searchJointByName(TORSO);
		Quaternionf hips = LimbSolver.rotationOf(armature.getBoundTransformFor(result, torso));
		Quaternionf chestRotation = LimbSolver.rotationOf(armature.getBoundTransformFor(result, chest));
		Quaternionf mirroredHips = new Quaternionf(hips.x, -hips.y, -hips.z, hips.w);
		Quaternionf turn = mirroredHips.mul(new Quaternionf(hips).conjugate());
		
		if (turn.w < 0.0F) {
			turn.set(-turn.x, -turn.y, -turn.z, -turn.w);
		}
		
		turn = new Quaternionf().slerp(turn, getWeight(entitypatch, priority, poses.get(priority).getFirst()));
		
		Quaternionf waist = new Quaternionf().slerp(turn, WAIST_TURN).mul(hips);
		Quaternionf torsoLocal = LimbSolver.rotationOf(result.orElseEmpty(TORSO).toMatrix());
		Quaternionf torsoBase = hips.mul(torsoLocal.conjugate(), new Quaternionf());
		Quaternionf chestBase = new Quaternionf(waist).mul(LimbSolver.rotationOf(chest.getLocalTransform()));
		
		LimbSolver.rotate(result, TORSO, torsoBase.conjugate().mul(waist));
		LimbSolver.rotate(result, chest.getName(), chestBase.conjugate().mul(turn).mul(chestRotation));
	}
	
	/// The turn follows the transitions into the animation and out of it
	private static float getWeight(LivingEntityPatch<?> entitypatch, Layer.Priority priority, AssetAccessor<? extends DynamicAnimation> animation) {
		AnimationPlayer player = entitypatch.getClientAnimator().getCompositeLayer(priority).animationPlayer;
		boolean isEnding = animation.get() instanceof LayerOffAnimation;
		
		if (!isEnding && !animation.get().isLinkAnimation() || animation.get().getTotalTime() <= 0.0F) {
			return 1.0F;
		}
		
		float elapsed = Mth.lerp(Minecraft.getInstance().getFrameTime(), player.getPrevElapsedTime(), player.getElapsedTime());
		float progress = Mth.clamp(elapsed / animation.get().getTotalTime(), 0.0F, 1.0F);
		
		return isEnding ? 1.0F - progress : progress;
	}
}
