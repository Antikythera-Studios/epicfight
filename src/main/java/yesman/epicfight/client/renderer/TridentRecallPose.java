package yesman.epicfight.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public record TridentRecallPose(float axisX, float axisZ, float inclination, float spin) {
    public static TridentRecallPose capture(Vec3 towardOwner, float spin) {
        double horizontal = towardOwner.horizontalDistance();
        float inclination = (float) Math.atan2(towardOwner.y, horizontal);
        if (horizontal < 1.0E-7) {
            return new TridentRecallPose(1, 0, inclination, spin);
        }
        return new TridentRecallPose((float) (-towardOwner.z / horizontal),
            (float) (towardOwner.x / horizontal), inclination, spin);
    }

    public void apply(PoseStack pose) {
        pose.rotate(new Quaternionf().rotationAxis(this.inclination, this.axisX, 0, this.axisZ));
        pose.rotateDegrees(Axis.XP, 90);
        pose.rotateDegrees(Axis.ZP, this.spin + 90);
        pose.translate(0, -0.8, 0);
    }
}
