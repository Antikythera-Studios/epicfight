package yesman.epicfight.api.client.camera;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class CombatCameraCollision {
    private static final double CAMERA_HALF_WIDTH = 0.1;
    private static final double SURFACE_GAP = 0.01;

    private CombatCameraCollision() {}

    static Vec3 clip(Entity viewer, Vec3 origin, Vec3 destination) {
        Vec3 travel = destination.subtract(origin);
        double length = travel.length();
        if (length < 1.0E-6) {
            return origin;
        }

        double safeDistance = length;
        for (int corner = 0; corner < 8; corner++) {
            Vec3 start = origin.add(
                (corner & 1) == 0 ? -CAMERA_HALF_WIDTH : CAMERA_HALF_WIDTH,
                (corner & 2) == 0 ? -CAMERA_HALF_WIDTH : CAMERA_HALF_WIDTH,
                (corner & 4) == 0 ? -CAMERA_HALF_WIDTH : CAMERA_HALF_WIDTH);
            var hit = viewer.level().clip(new ClipContext(start, start.add(travel), ClipContext.Block.VISUAL,
                ClipContext.Fluid.NONE, viewer));
            if (hit.getType() == HitResult.Type.BLOCK) {
                safeDistance = Math.min(safeDistance, Math.max(0, hit.getLocation().distanceTo(start) - SURFACE_GAP));
            }
        }

        return origin.add(travel.scale(safeDistance / length));
    }
}
