package yesman.epicfight.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import yesman.epicfight.api.utils.math.Vec3f;

public class RenderingTool {
	public static void drawQuad(PoseStack.Pose pose, VertexConsumer vertexBuilder, Vec3f pos, float size, float r, float g, float b) {
		vertexBuilder.addVertex(pose.pose(), pos.x + size, pos.y, pos.z + size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(pose.pose(), pos.x - size, pos.y, pos.z + size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(pose.pose(), pos.x - size, pos.y, pos.z - size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(pose.pose(), pos.x + size, pos.y, pos.z - size).setColor(r, g, b, 1.0F);
	}

    public static void drawLine(PoseStack.Pose pose, VertexConsumer output, int color,
                                float x1, float y1, float z1, float x2, float y2, float z2) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float dz = z2 - z1;
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length <= 0 || !Float.isFinite(length)) {
            return;
        }

        output.addVertex(pose, x1, y1, z1).setColor(color)
            .setNormal(pose, dx / length, dy / length, dz / length).setLineWidth(1.5F);
        output.addVertex(pose, x2, y2, z2).setColor(color)
            .setNormal(pose, dx / length, dy / length, dz / length).setLineWidth(1.5F);
    }

	public static void drawCube(PoseStack poseStack, VertexConsumer vertexBuilder, Vec3f pos, float size, float r, float g, float b) {
		vertexBuilder.addVertex(poseStack.last().pose(), pos.x + size, pos.y - size, pos.z + size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x - size, pos.y - size, pos.z + size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x - size, pos.y - size, pos.z - size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x + size, pos.y - size, pos.z - size).setColor(r, g, b, 1.0F);
        
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x + size, pos.y + size, pos.z + size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x - size, pos.y + size, pos.z + size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x - size, pos.y + size, pos.z - size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x + size, pos.y + size, pos.z - size).setColor(r, g, b, 1.0F);
        
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x + size, pos.y + size, pos.z + size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x + size, pos.y + size, pos.z - size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x + size, pos.y - size, pos.z - size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x + size, pos.y - size, pos.z + size).setColor(r, g, b, 1.0F);
        
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x - size, pos.y + size, pos.z + size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x - size, pos.y + size, pos.z - size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x - size, pos.y - size, pos.z - size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x - size, pos.y - size, pos.z + size).setColor(r, g, b, 1.0F);
        
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x + size, pos.y + size, pos.z - size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x - size, pos.y + size, pos.z - size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x - size, pos.y - size, pos.z - size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x + size, pos.y - size, pos.z - size).setColor(r, g, b, 1.0F);
        
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x + size, pos.y + size, pos.z + size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x - size, pos.y + size, pos.z + size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x - size, pos.y - size, pos.z + size).setColor(r, g, b, 1.0F);
        vertexBuilder.addVertex(poseStack.last().pose(), pos.x + size, pos.y - size, pos.z + size).setColor(r, g, b, 1.0F);
	}
}
