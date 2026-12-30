package yesman.epicfight.api.collider;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.google.common.collect.Lists;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.PoseMirror;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackAnimationProperty;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.side.ClientOnly;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public abstract class MultiCollider<T extends Collider> extends Collider {
	protected final List<T> colliders = Lists.newArrayList();
	protected final int numberOfColliders;
	
	public MultiCollider(int arrayLength, double centerX, double centerY, double centerZ, AABB outerAABB) {
		super(new Vec3(centerX, centerY, centerZ), outerAABB);
		if (arrayLength < 1) {
            throw new IllegalArgumentException("A swept collider requires at least one shape");
        }
        this.numberOfColliders = arrayLength;
	}
	
	@SafeVarargs
	public MultiCollider(T... colliders) {
		super(new Vec3(colliders[0].modelCenter.x, colliders[0].modelCenter.y, colliders[0].modelCenter.z), null);
		
		Collections.addAll(this.colliders, colliders);
		this.numberOfColliders = colliders.length;
	}
	
    private int sampleCount(AttackAnimation animation, float attackSpeed) {
        int extra = animation.getProperty(AttackAnimationProperty.EXTRA_COLLIDERS).orElse(0);
        return Math.max(Math.round((this.numberOfColliders + extra) * attackSpeed), this.numberOfColliders);
    }

    private T templateAt(float progress) {
        return this.colliders.get((int) (progress * (this.colliders.size() - 1)));
    }

    private static float sampleProgress(int sample, int samples) {
        return samples == 1 ? 1.0F : (float) sample / (samples - 1);
    }

    private static Pose samplePose(LivingEntityPatch<?> patch, AttackAnimation animation, Armature armature,
                                   Joint joint, float time) {
        if (armature.rootJoint.equals(joint)) {
            Pose pose = new Pose();
            pose.putJointData(joint.getName(), JointTransform.empty());
            animation.modifyPose(animation, pose, patch, time, 1.0F);
            return pose;
        }

        Pose pose = animation.getPoseByTime(patch, time, 1.0F);
        return patch.isMirrorMode() ? PoseMirror.mirrorPose(pose) : pose;
    }

    private static Joint sampleJoint(LivingEntityPatch<?> patch, Armature armature, Joint joint) {
        if (patch.isMirrorMode() && !armature.rootJoint.equals(joint)) {
            Joint mirrored = armature.searchJointByName(PoseMirror.mirrorJointName(joint.getName()));
            if (mirrored != null) {
                return mirrored;
            }
        }
        return joint;
    }

    @Override
    public List<Entity> updateAndSelectCollideEntity(LivingEntityPatch<?> patch, AttackAnimation animation,
                                                    float previous, float elapsed, Joint joint, float attackSpeed) {
        int samples = this.sampleCount(animation, attackSpeed);
        List<Collider> sweep = new ArrayList<>(samples);
        LivingEntity original = patch.getOriginal();
        Armature armature = patch.getArmature();
        Joint boundJoint = sampleJoint(patch, armature, joint);
        boolean mounted = original.isPassenger();
        AABB bounds = null;

        for (int i = 0; i < samples; i++) {
            float progress = sampleProgress(i, samples);
            float time = Mth.lerp(progress, previous, elapsed);
            OpenMatrix4f transform = boundTransform(armature, boundJoint, samplePose(patch, animation, armature, joint, time));
            double x = Mth.lerp(progress, patch.getXOld(), original.getX());
            double y = Mth.lerp(progress, patch.getYOld(), original.getY());
            double z = Mth.lerp(progress, patch.getZOld(), original.getZ());
            OpenMatrix4f world = OpenMatrix4f.createTranslation(-(float) x, (float) y, -(float) z);
            transform.mulFront(world.mulBack(patch.getModelMatrix(progress)));
            if (mounted) {
                transform.scale(MOUNTED_COLLIDER_SCALE, MOUNTED_COLLIDER_SCALE, MOUNTED_COLLIDER_SCALE);
            }
            Collider collider = this.templateAt(progress).deepCopy();
            collider.transform(transform);
            sweep.add(collider);
            bounds = bounds == null ? collider.getHitboxAABB() : bounds.minmax(collider.getHitboxAABB());
        }

        return original.level().getEntities(original, bounds, target -> {
            if (target.isSpectator()
                || target instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragonPart part && (part.parentMob == original)) {
                return false;
            }
            for (Collider collider : sweep) {
                if (collider.isCollide(target)) {
                    return true;
                }
            }
            return false;
        });
    }

    @Override @ClientOnly
    public void submitDebug(PoseStack poseStack, SubmitNodeCollector collector, LivingEntityPatch<?> patch,
                            AttackAnimation animation, Joint joint, float previous, float elapsed, float partialTick, float attackSpeed) {
        int samples = this.sampleCount(animation, attackSpeed);
        Armature armature = patch.getArmature();
        Joint boundJoint = sampleJoint(patch, armature, joint);
        EntityState before = animation.getState(patch, previous);
        EntityState after = animation.getState(patch, elapsed);
        boolean attacking = before.attacking() || after.attacking() || before.getLevel() < 2 && after.getLevel() > 2;
        int color = attacking ? 0xFFFF0000 : 0xFFFFFFFF;
        float scale = patch.getOriginal().isPassenger() ? MOUNTED_COLLIDER_SCALE : 1.0F;
        var coordinates = animation.getCoord();
        var renderPosition = coordinates.getInterpolatedTranslation(Mth.lerp(partialTick, previous, elapsed));

        for (int i = 0; i < samples; i++) {
            float progress = sampleProgress(i, samples);
            float time = Mth.lerp(progress, previous, elapsed);
            Pose pose = samplePose(patch, animation, armature, joint, time);
            var position = coordinates.getInterpolatedTranslation(time);

            poseStack.pushPose();
            try {
                poseStack.translate(position.x - renderPosition.x, position.y - renderPosition.y, position.z - renderPosition.z);
                this.templateAt(progress).submitDebugShape(poseStack, collector, armature, boundJoint, pose, pose, 0, scale, color);
            } finally {
                poseStack.popPose();
            }
        }
    }

    @Override @ClientOnly
    public RenderType getRenderType() {
        return this.colliders.getFirst().getRenderType();
    }

    @Override @ClientOnly
    public void drawInternal(PoseStack poseStack, VertexConsumer output, Armature armature, Joint joint,
                             Pose previous, Pose current, float partialTick, int color) {
        for (int i = 0; i < this.colliders.size(); i++) {
            float progress = sampleProgress(i, this.colliders.size());
            this.colliders.get(i).drawInternal(poseStack, output, armature, joint, previous, current, progress, color);
        }
    }

	@Override
	public List<Entity> getCollideEntities(Entity entity) {
		List<Entity> list = Lists.newArrayList();
		
		for (T collider : this.colliders) {
			list.addAll(collider.getCollideEntities(entity));
		}
		
		return list;
	}
	
	@Override
	public boolean isCollide(Entity opponent) {
		return false;
	}
	
	@Override
	public String toString() {
		return super.toString() + " collider count: " + this.numberOfColliders + " " + this.colliders.get(0);
	}
}
