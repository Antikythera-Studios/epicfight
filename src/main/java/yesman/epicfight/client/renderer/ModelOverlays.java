package yesman.epicfight.client.renderer;

import com.google.common.collect.Lists;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/// Finds the overlays that other mods draw on top of vanilla models, such as emissive or enchanted textures.
public final class ModelOverlays {
	public record Overlay(RenderType renderType, int packedLight) {
	}

	private static final ModelPart PROBE = new ModelPart(
		List.of(new ModelPart.Cube(0, 0, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F, false, 64.0F, 64.0F, Set.of(Direction.NORTH))),
		Map.of()
	);

	private static final Recorder RECORDER = new Recorder();

	private ModelOverlays() {
	}

	/// Returns the overlays asked for when a vanilla model is drawn with the given render type.
	public static List<Overlay> of(RenderType renderType, int packedLight) {
		if (renderType.isOutline()) {
			return List.of();
		}

		try {
			PROBE.render(new PoseStack(), RECORDER.getBuffer(renderType), packedLight, OverlayTexture.NO_OVERLAY);
		} finally {
			RECORDER.finish(renderType, packedLight);
		}

		return RECORDER.overlays;
	}

	private static final class Recorder extends MultiBufferSource.BufferSource {
		private final BufferPool pool;
		private List<Overlay> overlays = List.of();

		private Recorder() {
			this(new BufferPool());
		}

		private Recorder(BufferPool pool) {
			super(new ByteBufferBuilder(256), pool);

			this.pool = pool;
		}

		private void finish(RenderType requested, int packedLight) {
			List<Overlay> recorded = Lists.newArrayList();

			this.pool.forEach((renderType, buffer) -> {
				BufferBuilder builder = this.startedBuilders.get(renderType);
				MeshData meshData = builder == null ? null : builder.build();

				if (meshData != null) {
					if (renderType != requested) {
						recorded.add(new Overlay(renderType, lightOf(meshData, packedLight)));
					}

					meshData.close();
				}

				buffer.clear();
				this.pool.free.add(buffer);
			});

			this.pool.clear();
			this.startedBuilders.clear();
			this.lastSharedType = null;
			this.overlays = recorded;
		}

		private static int lightOf(MeshData meshData, int defaultLight) {
			VertexFormat format = meshData.drawState().format();

			return format.contains(VertexFormatElement.UV2) ? meshData.vertexBuffer().getInt(format.getOffset(VertexFormatElement.UV2)) : defaultLight;
		}

		@Override
		public void endLastBatch() {
		}

		@Override
		public void endBatch() {
		}

		@Override
		public void endBatch(RenderType renderType) {
		}
	}

	/// Gives each render type its own buffer.
	private static final class BufferPool extends LinkedHashMap<RenderType, ByteBufferBuilder> {
		private static final long serialVersionUID = 1L;

		private final transient Deque<ByteBufferBuilder> free = new ArrayDeque<>();

		@Override
		public ByteBufferBuilder get(Object renderType) {
			return this.computeIfAbsent((RenderType) renderType, key -> this.free.isEmpty() ? new ByteBufferBuilder(256) : this.free.pop());
		}
	}
}
