package yesman.epicfight.api.client.model.rebake;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;

import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.RenderType;
import yesman.epicfight.mixin.client.AccessorRenderBuffersHolder;

public final class OffscreenCapture {
	private OffscreenCapture() {
	}

	private static final ThreadLocal<Redirect> ACTIVE = new ThreadLocal<> ();

	public static boolean isActive() {
		return ACTIVE.get() != null;
	}

	@Nullable
	public static MultiBufferSource.BufferSource redirect() {
		return ACTIVE.get();
	}

	@Nullable
	private static RenderBuffers captureBuffers;

	public static Scope begin(MultiBufferSource buffers) {
		Minecraft minecraft = Minecraft.getInstance();
		LevelRenderer levelRenderer = minecraft != null ? minecraft.levelRenderer : null;

		AccessorRenderBuffersHolder.OfMinecraft client =
			minecraft instanceof AccessorRenderBuffersHolder.OfMinecraft holder ? holder : null;
		AccessorRenderBuffersHolder.OfLevelRenderer level =
			levelRenderer instanceof AccessorRenderBuffersHolder.OfLevelRenderer holder ? holder : null;

		RenderBuffers capture = null;

		if (client != null || level != null) {
			if (captureBuffers == null) {
				captureBuffers = new RenderBuffers(1);
			}

			capture = captureBuffers;
		}

		RenderBuffers savedClient = client != null ? client.epicfight$getRenderBuffers() : null;
		RenderBuffers savedLevel = level != null ? level.epicfight$getRenderBuffers() : null;
		Redirect previous = ACTIVE.get();
		Redirect redirect = new Redirect(buffers);

		boolean clientSwapped = false;
		boolean levelSwapped = false;

		try {
			if (client != null) {
				client.epicfight$setRenderBuffers(capture);
				clientSwapped = true;
			}

			if (level != null) {
				level.epicfight$setRenderBuffers(capture);
				levelSwapped = true;
			}

			ACTIVE.set(redirect);
		} catch (Throwable t) {
			if (levelSwapped) {
				level.epicfight$setRenderBuffers(savedLevel);
			}

			if (clientSwapped) {
				client.epicfight$setRenderBuffers(savedClient);
			}

			restoreActive(previous);
			throw t;
		}

		return new Scope() {
			private boolean closed;

			@Override
			public void close() {
				if (this.closed) {
					return;
				}

				this.closed = true;

				try {
					if (client != null) {
						client.epicfight$setRenderBuffers(savedClient);
					}
				} finally {
					try {
						if (level != null) {
							level.epicfight$setRenderBuffers(savedLevel);
						}
					} finally {
						restoreActive(previous);
					}
				}
			}
		};
	}

	private static void restoreActive(@Nullable Redirect previous) {
		if (previous == null) {
			ACTIVE.remove();
		} else {
			ACTIVE.set(previous);
		}
	}

	public interface Scope extends AutoCloseable {
		@Override
		void close();
	}

	private static final ByteBufferBuilder UNUSED_BUFFER = new ByteBufferBuilder(256);

	private static final class Redirect extends MultiBufferSource.BufferSource {
		private final MultiBufferSource buffers;

		Redirect(MultiBufferSource buffers) {
			super(UNUSED_BUFFER, new Object2ObjectLinkedOpenHashMap<> ());

			this.buffers = buffers;
		}

		@Override
		public VertexConsumer getBuffer(RenderType renderType) {
			return this.buffers.getBuffer(renderType);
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
}
