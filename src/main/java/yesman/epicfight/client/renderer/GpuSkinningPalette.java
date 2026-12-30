package yesman.epicfight.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import java.nio.ByteBuffer;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.textures.GpuSampler;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryUtil;
import yesman.epicfight.EpicFight;

/** A frame's joint transforms. The feature dispatcher uploads only the newly staged rows. */
public final class GpuSkinningPalette implements AutoCloseable {
    private final GpuTexture texture;
    private GpuTextureView textureView;
    private GpuSampler sampler;
    static final Identifier TEXTURE = EpicFight.identifier("dynamic/skinning_palette");
    private static final int ENTRIES_PER_ROW = 64;
    private static final int TEXELS_PER_ENTRY = 6;
    private static final int WIDTH = ENTRIES_PER_ROW * TEXELS_PER_ENTRY;
    private static final int HEIGHT = 256;
    private static final int BYTES_PER_ENTRY = TEXELS_PER_ENTRY * GpuFormat.RGBA32_FLOAT.blockSize();
    private static final int BYTES_PER_ROW = ENTRIES_PER_ROW * BYTES_PER_ENTRY;
    private static final int CAPACITY = ENTRIES_PER_ROW * HEIGHT;

    private static boolean enabled = Boolean.getBoolean("epicfight.gpuSkinning");
    private static GpuSkinningPalette current;
    private static long gpuSubmissions;
    private static long textureUploads;
    private static long stagedEntries;
    private static long uploadedRows;
    private ByteBuffer staging;
    private int nextEntry;
    private int flushedEntry;

    private GpuSkinningPalette() {
        var device = RenderSystem.getDevice();
        this.texture = device.createTexture("Epic Fight skinning palette",
            GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, GpuFormat.RGBA32_FLOAT,
            WIDTH, HEIGHT, 1, 1);
        try {
            this.textureView = device.createTextureView(this.texture);
            this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
            this.staging = MemoryUtil.memCalloc(BYTES_PER_ROW * HEIGHT);
        } catch (RuntimeException error) {
            this.close();
            throw error;
        }
    }

    public static void shutdown() {
        if (current != null) {
            Minecraft.getInstance().getTextureManager().release(TEXTURE);
            current.close();
        }
    }

    public static void beginFrame() {
        if (current != null) {
            current.nextEntry = 0;
            current.flushedEntry = 0;
        }
    }

    public static boolean available() {
        return enabled && RenderSystem.isOnRenderThread();
    }

    public static int stage(int entries, Consumer<ByteBuffer> write) {
        if (!available() || entries < 1 || entries > CAPACITY) return -1;
        if (current == null && !initialize()) return -1;
        var palette = current;
        if (entries > CAPACITY - palette.nextEntry) return -1;

        int first = palette.nextEntry;
        int start = first * BYTES_PER_ENTRY;
        int length = entries * BYTES_PER_ENTRY;
        ByteBuffer slice = palette.staging.slice(start, length).order(palette.staging.order());
        write.accept(slice);
        if (slice.position() != length) {
            throw new IllegalStateException("Incorrect Epic Fight palette size");
        }
        palette.nextEntry += entries;
        gpuSubmissions++;
        stagedEntries += entries;
        return first;
    }

    private static boolean initialize() {
        try {
            var limits = RenderSystem.getDevice().getDeviceInfo().limits();
            if (limits.maxTextureSizeForFormat(GpuFormat.RGBA32_FLOAT) < WIDTH) {
                enabled = false;
                return false;
            }
            var palette = new GpuSkinningPalette();
            try {
                Minecraft.getInstance().getTextureManager().registerProvider(TEXTURE, new ExternalTextureProvider(new TextureResources(palette.texture, palette.textureView, palette.sampler)));
            } catch (RuntimeException error) {
                palette.close();
                throw error;
            }
            current = palette;
            return true;
        } catch (RuntimeException error) {
            enabled = false;
            EpicFight.LOGGER.warn("GPU skinning is unavailable. Using CPU skinning.", error);
            return false;
        }
    }

    public static void flush() {
        var palette = current;
        if (palette == null || palette.nextEntry == palette.flushedEntry) return;

        // The first partially used row may already have been uploaded by an earlier pass.
        // Its existing entries stay intact. Appending data does not change their coordinates.
        int firstRow = palette.flushedEntry / ENTRIES_PER_ROW;
        int lastRow = (palette.nextEntry + ENTRIES_PER_ROW - 1) / ENTRIES_PER_ROW;
        int rows = lastRow - firstRow;
        ByteBuffer pixels = palette.staging.slice(firstRow * BYTES_PER_ROW, rows * BYTES_PER_ROW);
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(palette.texture, pixels,
            0, 0, 0, firstRow, WIDTH, rows);
        palette.flushedEntry = palette.nextEntry;
        textureUploads++;
        uploadedRows += rows;
    }

    @Override
    public void close() {
        if (this.textureView != null) this.textureView.close();
        this.texture.close();
        if (this.staging != null) {
            MemoryUtil.memFree(this.staging);
            this.staging = null;
        }
        if (current == this) current = null;
    }
}
