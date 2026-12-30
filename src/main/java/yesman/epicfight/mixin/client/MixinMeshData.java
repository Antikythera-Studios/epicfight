package yesman.epicfight.mixin.client;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.CompactVectorArray;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MeshData.class)
public class MixinMeshData {
    @Shadow @Final private MeshData.DrawState drawState;
    @Shadow @Final private ByteBufferBuilder.Result vertexBuffer;
    @Shadow private ByteBufferBuilder.Result indexBuffer;

    @Inject(method = "sortQuads", at = @At("HEAD"), cancellable = true)
    private void epicfight$sortTriangles(ByteBufferBuilder builder, VertexSorting sorting, net.minecraft.client.renderer.chunk.ChunkSectionLayer layer,
                                         CallbackInfoReturnable<MeshData.SortState> callback) {
        if (this.drawState.primitiveTopology() != PrimitiveTopology.TRIANGLES) {
            return;
        }
        int triangleCount = this.drawState.vertexCount() / 3;
        if (triangleCount == 0) {
            callback.setReturnValue(null);
            return;
        }

        // Epic Fight triangle formats all start with a three-float Position attribute.
        ByteBuffer vertices = this.vertexBuffer.byteBuffer().order(ByteOrder.nativeOrder());
        int stride = vertices.remaining() / this.drawState.vertexCount();
        int start = vertices.position();
        var centers = new CompactVectorArray(triangleCount);
        var a = new Vector3f();
        var b = new Vector3f();
        var c = new Vector3f();
        for (int triangle = 0; triangle < triangleCount; triangle++) {
            int offset = start + triangle * 3 * stride;
            epicfight$readPosition(vertices, offset, a);
            epicfight$readPosition(vertices, offset + stride, b);
            epicfight$readPosition(vertices, offset + 2 * stride, c);
            epicfight$setTriangleCenter(centers, triangle, a, b, c);
        }

        int[] sorted = sorting.sort(centers);
        IndexType indexType = this.drawState.indexType();
        if (this.indexBuffer != null) {
            this.indexBuffer.close();
        }
        long address = builder.reserve(sorted.length * 3 * indexType.bytes);
        ByteBuffer indices = MemoryUtil.memByteBuffer(address, sorted.length * 3 * indexType.bytes)
            .order(ByteOrder.nativeOrder());
        for (int triangle : sorted) {
            int first = triangle * 3;
            for (int vertex = first; vertex < first + 3; vertex++) {
                if (indexType == IndexType.SHORT) {
                    indices.putShort((short) vertex);
                } else {
                    indices.putInt(vertex);
                }
            }
        }
        this.indexBuffer = builder.build();

        // SortState can rebuild only quad indices. The triangle indices are already in the mesh.
        callback.setReturnValue(null);
    }

    @Unique
    private static void epicfight$readPosition(ByteBuffer vertices, int offset, Vector3f result) {
        result.set(vertices.getFloat(offset), vertices.getFloat(offset + Float.BYTES),
            vertices.getFloat(offset + 2 * Float.BYTES));
    }

    @Unique
    private static void epicfight$setTriangleCenter(CompactVectorArray centers, int triangle,
                                                   Vector3f a, Vector3f b, Vector3f c) {
        float ab = a.distanceSquared(b);
        float bc = b.distanceSquared(c);
        float ca = c.distanceSquared(a);
        if (ab >= bc && ab >= ca) {
            centers.set(triangle, a.lerp(b, .5F));
        } else if (bc >= ca) {
            centers.set(triangle, b.lerp(c, .5F));
        } else {
            centers.set(triangle, c.lerp(a, .5F));
        }
    }
}
