package yesman.epicfight.api.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.joml.Quaternionf;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;

/// Gives custom avatar equipment layers the same pose as Epic Fight's humanoid mesh.
public final class HumanoidEquipmentPose {
    private static final Map<String, String> BODY_JOINTS = Map.of(
        "head", "Head", "body", "Chest", "leftArm", "Arm_L",
        "rightArm", "Arm_R", "leftLeg", "Thigh_L", "rightLeg", "Thigh_R");
    private static final float MODEL_UNIT = 1.0F / 16.0F;
    private static final float MODEL_HEIGHT = 24.0F * MODEL_UNIT;
    private static final Set<Class<?>> EQUIPMENT_LAYERS = new HashSet<>();
    private static final RenderStateDataKey<Frame> POSE =
        RenderStateDataKey.create(() -> "epicfight:humanoid_equipment_pose");
    private static final RenderStateDataKey<Set<String>> HIDDEN_PARTS =
        RenderStateDataKey.create(() -> "epicfight:equipment_skin_coverage");

    private HumanoidEquipmentPose() {}

    public static void registerLayer(Class<?> type) {
        if (!RenderLayer.class.isAssignableFrom(type)) {
            throw new IllegalArgumentException("Equipment provider must be a native living render layer");
        }
        EQUIPMENT_LAYERS.add(type);
    }

    public static void setSkinCoverage(AvatarRenderState state, Set<String> hiddenParts) {
        renderData(state).setData(HIDDEN_PARTS, hiddenParts.isEmpty() ? null : Set.copyOf(hiddenParts));
    }

    public static Set<String> skinCoverage(AvatarRenderState state) {
        Set<String> hidden = renderData(state).getData(HIDDEN_PARTS);
        return hidden == null ? Set.of() : hidden;
    }

    public static void begin(AvatarRenderState state, PoseStack base, Armature armature, OpenMatrix4f[] poses,
                             boolean firstPerson) {
        end(state);
        if (EQUIPMENT_LAYERS.isEmpty()) {
            return;
        }

        Map<String, OpenMatrix4f> joints = new HashMap<>(BODY_JOINTS.size());
        for (var mapping : BODY_JOINTS.entrySet()) {
            var joint = armature.searchJointByName(mapping.getValue());
            if (joint == null || joint.getId() < 0 || joint.getId() >= poses.length || poses[joint.getId()] == null) {
                return;
            }
            var skinned = new OpenMatrix4f(poses[joint.getId()]).mulBack(joint.getToOrigin());
            joints.put(mapping.getKey(), skinned);
        }
        renderData(state).setData(POSE, new Frame(base.last().copy(), joints, firstPerson));
    }

    public static void end(AvatarRenderState state) {
        renderData(state).setData(POSE, null);
    }

    public static boolean isFirstPerson(AvatarRenderState state) {
        var frame = renderData(state).getData(POSE);
        return frame != null && frame.firstPerson();
    }

    /// Applies an Epic Fight joint to geometry authored in the native model part's local coordinates.
    /// Leaves the caller's stack alone when this frame has no active humanoid pose.
    public static boolean apply(AvatarRenderState state, PoseStack stack, String part, PartPose rest) {
        var frame = renderData(state).getData(POSE);
        if (frame == null) {
            return false;
        }
        var joint = frame.joints().get(part);
        if (joint == null) {
            return false;
        }

        stack.last().set(frame.base());
        MathUtils.mulStack(stack, joint);
        stack.scale(-1, -1, 1);
        stack.translate(rest.x() * MODEL_UNIT, rest.y() * MODEL_UNIT - MODEL_HEIGHT, rest.z() * MODEL_UNIT);
        stack.rotate(new Quaternionf().rotationZYX(rest.zRot(), rest.yRot(), rest.xRot()));
        stack.scale(rest.xScale(), rest.yScale(), rest.zScale());
        return true;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static boolean submitRegistered(RenderLayer<?, ?> layer, AvatarRenderState state, PoseStack stack,
                                           SubmitNodeCollector collector, int light) {
        if (!EQUIPMENT_LAYERS.contains(layer.getClass()) || renderData(state).getData(POSE) == null) {
            return false;
        }
        ((RenderLayer)layer).submit(stack, collector, light, state, state.yRot, state.xRot);
        return true;
    }

    private static FabricRenderState renderData(AvatarRenderState state) {
        return (FabricRenderState)state;
    }

    private record Frame(PoseStack.Pose base, Map<String, OpenMatrix4f> joints, boolean firstPerson) {}
}
