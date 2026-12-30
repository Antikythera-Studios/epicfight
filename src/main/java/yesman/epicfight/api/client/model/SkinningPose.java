package yesman.epicfight.api.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.ByteBuffer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import yesman.epicfight.mixin.client.SkinningPoseAccessor;

/// Joint matrices owned by a single render submission.
public final class SkinningPose {
    private final Matrix4f[] joints;

    public SkinningPose(Matrix4fc[] source) {
        this.joints = new Matrix4f[source.length];
        for (int index = 0; index < source.length; index++) {
            this.joints[index] = new Matrix4f(source[index]);
        }
    }

    void writeTransform(ByteBuffer buffer, PoseStack.Pose pose, int[] indices, int[] weightIndices, float[] weights,
                        Matrix4f blend, Matrix4f position, Matrix3f jointNormals, Matrix3f normal) {
        if (indices.length == 0) {
            blend.identity();
        } else {
            blend.zero().m33(1);
            for (int index = 0; index < indices.length; index++) {
                blend.fma4x3(joints[indices[index]], weights[weightIndices[index]]);
            }
        }

        position.set(pose.pose()).mul(blend);
        normal.set(pose.normal()).mul(jointNormals.set(blend));
        boolean normalize = !((SkinningPoseAccessor) (Object) pose).epicfight$trustedNormals();
        buffer.putFloat(position.m00()).putFloat(position.m10()).putFloat(position.m20()).putFloat(position.m30());
        buffer.putFloat(position.m01()).putFloat(position.m11()).putFloat(position.m21()).putFloat(position.m31());
        buffer.putFloat(position.m02()).putFloat(position.m12()).putFloat(position.m22()).putFloat(position.m32());
        buffer.putFloat(normal.m00()).putFloat(normal.m10()).putFloat(normal.m20()).putFloat(normalize ? 1 : 0);
        buffer.putFloat(normal.m01()).putFloat(normal.m11()).putFloat(normal.m21()).putFloat(0);
        buffer.putFloat(normal.m02()).putFloat(normal.m12()).putFloat(normal.m22()).putFloat(0);
    }

    void blend(Vector3f position, Vector3f normal, int[] indices, int[] weightIndices, float[] weights) {
        if (indices.length == 0) {
            return;
        }
        float x = position.x, y = position.y, z = position.z;
        float nx = normal.x, ny = normal.y, nz = normal.z;
        float px = 0, py = 0, pz = 0;
        float dx = 0, dy = 0, dz = 0;
        for (int index = 0; index < indices.length; index++) {
            Matrix4f joint = this.joints[indices[index]];
            float weight = weights[weightIndices[index]];
            float m00 = joint.m00(), m10 = joint.m10(), m20 = joint.m20();
            float m01 = joint.m01(), m11 = joint.m11(), m21 = joint.m21();
            float m02 = joint.m02(), m12 = joint.m12(), m22 = joint.m22();
            px += (m00 * x + m10 * y + m20 * z + joint.m30()) * weight;
            py += (m01 * x + m11 * y + m21 * z + joint.m31()) * weight;
            pz += (m02 * x + m12 * y + m22 * z + joint.m32()) * weight;
            dx += (m00 * nx + m10 * ny + m20 * nz) * weight;
            dy += (m01 * nx + m11 * ny + m21 * nz) * weight;
            dz += (m02 * nx + m12 * ny + m22 * nz) * weight;
        }
        position.set(px, py, pz);
        normal.set(dx, dy, dz);
    }
}
