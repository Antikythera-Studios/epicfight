package yesman.epicfight.network.common;

import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PositionPath;
import net.minecraft.world.entity.PositionStep;
import net.minecraft.world.phys.Vec3;

public final class AnimationPositionSync {
    private AnimationPositionSync() {}

    public static boolean isValid(Vec3 position, float elapsedTime, int steps) {
        return Double.isFinite(position.x) && Double.isFinite(position.y) && Double.isFinite(position.z)
            && Float.isFinite(elapsedTime) && elapsedTime >= 0 && steps > 0;
    }

    public static int animationSteps(int steps) {
        return Math.clamp(steps, 1, 2);
    }

    public static void interpolate(LivingEntity entity, Vec3 position, float elapsedTime, int steps) {
        if (!isValid(position, elapsedTime, steps)) {
            return;
        }

        var interpolation = entity.getInterpolation();
        var target = interpolation.hasActiveInterpolation() ? interpolation.target() : null;
        float yaw = target == null ? entity.getYRot() : target.yRot();
        float pitch = target == null ? entity.getXRot() : target.xRot();
        // Replace the preceding sample; queueing a step per update would accumulate lag.
        interpolation.cancel();
        var path = PositionPath.stepped(List.of(new PositionStep(position, animationSteps(steps))), true);
        entity.moveOrInterpolateTo(path, yaw, pitch);
    }
}
