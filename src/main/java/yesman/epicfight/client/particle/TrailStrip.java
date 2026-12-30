package yesman.epicfight.client.particle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

record TrailStrip(List<Edge> edges, float start, float end, float red, float green, float blue, float alpha, int light) {
    TrailStrip {
        edges = List.copyOf(edges);
    }

    void write(PoseStack.Pose pose, VertexConsumer output, Vec3 origin) {
        int segmentCount = this.edges.size() - 1;
        if (segmentCount < 1) {
            return;
        }
        float visibleStart = Math.clamp(this.start, 0, segmentCount);
        float visibleEnd = Math.clamp(this.end, visibleStart, segmentCount);
        if (visibleEnd <= visibleStart || this.alpha <= 0) {
            return;
        }
        float inverseLength = 1.0F / (visibleEnd - visibleStart);
        for (int index = (int) visibleStart; index < Math.ceil(visibleEnd); index++) {
            Edge first = this.edges.get(index);
            Edge second = this.edges.get(index + 1);
            float from = Math.max(index, visibleStart);
            float to = Math.min(index + 1, visibleEnd);
            float u0 = (from - visibleStart) * inverseLength;
            float u1 = (to - visibleStart) * inverseLength;
            float startFraction = from - index;
            float endFraction = to - index;
            this.vertex(pose, output, first.inner().lerp(second.inner(), startFraction), origin, u0, 1);
            this.vertex(pose, output, first.outer().lerp(second.outer(), startFraction), origin, u0, 0);
            this.vertex(pose, output, first.outer().lerp(second.outer(), endFraction), origin, u1, 0);
            this.vertex(pose, output, first.inner().lerp(second.inner(), endFraction), origin, u1, 1);
        }
    }

    private void vertex(PoseStack.Pose pose, VertexConsumer output, Vec3 point, Vec3 origin, float u, float v) {
        output.addVertex(pose, (float) (point.x - origin.x), (float) (point.y - origin.y), (float) (point.z - origin.z))
            .setUv(u, v).setColor(this.red, this.green, this.blue, this.alpha * u).setLight(this.light);
    }

    record Edge(Vec3 inner, Vec3 outer) {}
}
