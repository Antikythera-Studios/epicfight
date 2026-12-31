package yesman.epicfight.api.client.model.rebake;

import java.util.List;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import com.google.common.collect.Lists;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;

/// Collects the render types a layer requests without emitting geometry or interrupting the layer.
public final class TypeProbe implements MultiBufferSource {
	private final List<RenderType> asked = Lists.newArrayList();

	private TypeProbe() {
	}

	@Nullable
	public static List<RenderType> askedFor(int wanted, LayerAttachment.AtRest render) {
		TypeProbe probe = new TypeProbe();

		try (OffscreenCapture.Scope scope = OffscreenCapture.begin(probe)) {
			render.render(new PoseStack(), probe);
		} catch (Throwable t) {
			return null;
		}

		return probe.asked;
	}

	@Override
	public VertexConsumer getBuffer(RenderType renderType) {
		if (renderType != null && !this.asked.contains(renderType)) {
			this.asked.add(renderType);
		}

		return new Discard();
	}

	private static final class Discard implements VertexConsumer {
		@Override
		public VertexConsumer addVertex(float x, float y, float z) {
			return this;
		}

		@Override
		public void addVertex(float x, float y, float z, int color, float u, float v, int packedOverlay, int packedLight, float normalX, float normalY, float normalZ) {
		}

		@Override
		public VertexConsumer addVertex(PoseStack.Pose pose, float x, float y, float z) {
			return this;
		}

		@Override
		public VertexConsumer addVertex(Matrix4f pose, float x, float y, float z) {
			return this;
		}

		@Override
		public VertexConsumer setColor(int red, int green, int blue, int alpha) {
			return this;
		}

		@Override
		public VertexConsumer setColor(int color) {
			return this;
		}

		@Override
		public VertexConsumer setUv(float u, float v) {
			return this;
		}

		@Override
		public VertexConsumer setUv1(int u, int v) {
			return this;
		}

		@Override
		public VertexConsumer setUv2(int u, int v) {
			return this;
		}

		@Override
		public VertexConsumer setNormal(float x, float y, float z) {
			return this;
		}

		@Override
		public VertexConsumer setNormal(PoseStack.Pose pose, float x, float y, float z) {
			return this;
		}

		@Override
		public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float red, float green, float blue, float alpha, int packedLight, int packedOverlay) {
		}

		@Override
		public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float[] brightness, float red, float green, float blue, float alpha, int[] lightmap, int packedOverlay, boolean readAlpha) {
		}
	}
}
