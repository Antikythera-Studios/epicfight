package yesman.epicfight.client.gui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;
import yesman.epicfight.client.renderer.EpicFightRenderTypes;
import yesman.epicfight.mixin.client.GuiGraphicsExtractorAccessor;

import java.util.HashMap;
import java.util.Map;

public final class CombatHudGraphics {
    private static final Identifier FALLBACK_SKILL = Identifier.withDefaultNamespace("textures/item/iron_sword.png");
    private static final Map<Identifier, Boolean> AVAILABLE_TEXTURES = new HashMap<>();
    private static final float[] TURNS = {0, .125F, .375F, .625F, .875F, 1};
    private static final float[] U = {.5F, 1, 1, 0, 0, .5F};
    private static final float[] V = {0, 0, 1, 1, 0, 0};

    private CombatHudGraphics() {}

    public static void clearTextureCache() {
        AVAILABLE_TEXTURES.clear();
    }

    public static boolean hasTexture(Identifier texture) {
        return AVAILABLE_TEXTURES.computeIfAbsent(texture, location -> Minecraft.getInstance().getResourceManager().getResource(location).isPresent());
    }

    public static float progress(float value) {
        return Float.isFinite(value) ? Math.clamp(value, 0, 1) : 0;
    }

    public static void skillIcon(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int size) {
        skillIcon(graphics, texture, x, y, size, 0xFFFFFFFF);
    }

    public static void skillIcon(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int size, int color) {
        var resolvedTexture = hasTexture(texture) ? texture : fallbackIcon(texture);
        graphics.blit(GuiPipeline.TEXTURED, resolvedTexture, x, y, 0, 0, size, size, 16, 16, 16, 16, color);
    }

    private static Identifier fallbackIcon(Identifier texture) {
        String path = texture.getPath();
        if (path.contains("/guard/")) {
            return Identifier.withDefaultNamespace("textures/item/iron_chestplate.png");
        }
        if (path.endsWith("/adaptive_skin.png")) {
            return Identifier.withDefaultNamespace("textures/item/amethyst_shard.png");
        }
        if (path.endsWith("/berserker.png") || path.endsWith("/vengeance.png")) {
            return Identifier.withDefaultNamespace("textures/item/blaze_powder.png");
        }
        if (path.endsWith("/bonebreaker.png")) {
            return Identifier.withDefaultNamespace("textures/item/bone.png");
        }
        if (path.endsWith("/hypervitality.png")) {
            return Identifier.withDefaultNamespace("textures/item/golden_apple.png");
        }
        return FALLBACK_SKILL;
    }

    public static void meter(GuiGraphicsExtractor graphics, Identifier atlas, int x, int y, int width, int height,
                             int u, int backgroundV, int fillV, int regionWidth, int regionHeight, float value, int color) {
        float ratio = progress(value);
        int filled = (int) (width * ratio);
        if (hasTexture(atlas)) {
            graphics.blit(GuiPipeline.TEXTURED, atlas, x, y, u, backgroundV, width, height,
                regionWidth, regionHeight, 256, 256, color);
            if (filled > 0) {
                graphics.blit(GuiPipeline.TEXTURED, atlas, x, y, u, fillV, filled, height,
                    regionWidth * filled / width, regionHeight, 256, 256, color);
            }
        } else {
            graphics.fill(x, y, x + width, y + height, 0xD9252424);
            if (filled > 0) {
                graphics.fill(x, y, x + filled, y + height, color);
            }
        }
    }

    public static void skillDial(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int size,
                                 float value, int readyColor, int coolingColor) {
        var location = hasTexture(texture) ? texture : FALLBACK_SKILL;
        var image = Minecraft.getInstance().getTextureManager().getTexture(location);
        var textureSetup = TextureSetup.singleTexture(image.textureView(), image.sampler());
        var pose = new Matrix3x2f(graphics.pose());
        var bounds = new ScreenRectangle(x, y, size, size).transformMaxBounds(pose);
        var state = new SkillDial(textureSetup, pose, bounds, x, y, size, progress(value), readyColor, coolingColor);
        ((GuiGraphicsExtractorAccessor) graphics).epicfight$getGuiRenderState().addGuiElement(state);
    }

    private record SkillDial(TextureSetup textureSetup, Matrix3x2f pose, ScreenRectangle bounds,
                             int x, int y, int size, float ratio, int readyColor, int coolingColor) implements GuiElementRenderState {
        @Override
        public GuiPipeline pipeline() {
            return EpicFightRenderTypes.guiTexturedTriangles();
        }

        @Override
        public ScreenRectangle scissorArea() {
            return null;
        }

        @Override
        public void buildVertices(VertexConsumer output) {
            this.emitRange(output, 0, this.ratio, this.readyColor);
            this.emitRange(output, this.ratio, 1, this.coolingColor);
        }

        private void emitRange(VertexConsumer output, float from, float to, int color) {
            for (int i = 0; i < TURNS.length - 1; i++) {
                float start = Math.max(from, TURNS[i]);
                float end = Math.min(to, TURNS[i + 1]);
                if (start < end) {
                    float segmentLength = TURNS[i + 1] - TURNS[i];
                    float first = (start - TURNS[i]) / segmentLength;
                    float last = (end - TURNS[i]) / segmentLength;
                    this.vertex(output, .5F, .5F, color);
                    this.vertex(output, Mth.lerp(last, U[i], U[i + 1]), Mth.lerp(last, V[i], V[i + 1]), color);
                    this.vertex(output, Mth.lerp(first, U[i], U[i + 1]), Mth.lerp(first, V[i], V[i + 1]), color);
                }
            }
        }

        private void vertex(VertexConsumer output, float u, float v, int color) {
            output.addVertexWith2DPose(this.pose, this.x + this.size * u, this.y + this.size * v)
                .setUv(u, v).setColor(color);
        }
    }
}
