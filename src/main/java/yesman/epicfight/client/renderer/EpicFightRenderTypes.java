package yesman.epicfight.client.renderer;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.ParticleRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import yesman.epicfight.mixin.client.RenderTypeAccessor;

public final class EpicFightRenderTypes {
    private static final Identifier WHITE = id("textures/common/white.png");
    private static final DepthStencilState OVERLAY_DEPTH = new DepthStencilState(CompareOp.EQUAL, false);
    private static final ColorTargetState NO_COLOR =
        new ColorTargetState(Optional.empty(), ColorTargetState.WRITE_NONE);

    private static final RenderPipeline PARTICLE_PIPELINE =
        RenderPipelines.particle(new RenderPipelines.ParticleParameters(ParticleRenderPipelineVariant.TRANSLUCENT, null));
    private static final RenderPipeline ENTITY_PIPELINE =
        RenderPipelines.entity(new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.TRANSLUCENT, null));
    private static final RenderPipeline GUI_TEXTURED_TRIANGLES = new LayerPipeline("gui_textured_triangles", GuiPipeline.TEXTURED.pipeline(),
        PrimitiveTopology.TRIANGLES, null, null);
    private static final RenderPipeline GUI_TRIANGLES = new LayerPipeline("gui_triangles", GuiPipeline.DEFAULT.pipeline(),
        PrimitiveTopology.TRIANGLES, null, null);
    private static final RenderPipeline ENTITY_OVERLAY = new LayerPipeline("overlay_actor", ENTITY_PIPELINE,
        PrimitiveTopology.TRIANGLES, OVERLAY_DEPTH, null);
    private static final RenderPipeline ITEM_OVERLAY = new LayerPipeline("overlay_item", ENTITY_PIPELINE,
        PrimitiveTopology.QUADS, OVERLAY_DEPTH, null);
    private static final RenderPipeline ACTOR_STENCIL = new LayerPipeline("stencil_actor", GuiPipeline.TEXTURED.pipeline(),
        PrimitiveTopology.TRIANGLES, DepthStencilState.DEFAULT, NO_COLOR);
    private static final RenderPipeline ITEM_STENCIL = new LayerPipeline("stencil_item", GuiPipeline.TEXTURED.pipeline(),
        PrimitiveTopology.QUADS, DepthStencilState.DEFAULT, NO_COLOR);
    private static final RenderPipeline ENTITY_SILHOUETTE = new LayerPipeline("silhouette_actor", PARTICLE_PIPELINE,
        PrimitiveTopology.TRIANGLES, OVERLAY_DEPTH, null);
    private static final RenderPipeline ITEM_SILHOUETTE = new LayerPipeline("silhouette_item", PARTICLE_PIPELINE,
        PrimitiveTopology.QUADS, OVERLAY_DEPTH, null);
    private static final RenderPipeline MODEL_PARTICLE = new LayerPipeline("model_particle", PARTICLE_PIPELINE,
        PrimitiveTopology.TRIANGLES, DepthStencilState.DEFAULT, null);
    private static final RenderPipeline HIGHLIGHT = new LayerPipeline("block_highlight", PARTICLE_PIPELINE,
        PrimitiveTopology.QUADS, new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false), null);
    private static final RenderPipeline GLINT = new LayerPipeline("colored_glint", RenderPipelines.GLINT,
        PrimitiveTopology.TRIANGLES, OVERLAY_DEPTH, null);

    private static final RenderType GUI_LAYER = layer("gui_triangle", RenderSetup.nonOitBuilder(GUI_TRIANGLES));
    private static final RenderType WHITE_ENTITY_AFTERIMAGE = layer("white_entity_afterimage",
        textured(ENTITY_SILHOUETTE, WHITE).useLightmap());
    private static final RenderType WHITE_ITEM_AFTERIMAGE = layer("white_item_afterimage",
        textured(ITEM_SILHOUETTE, WHITE).useLightmap().sortOnUpload());
    private static final RenderType BLOCK_HIGHLIGHT = layer("block_highlight",
        textured(HIGHLIGHT, WHITE).useLightmap()
            .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING).sortOnUpload());

    private static final Map<Identifier, RenderType> UI_TEXTURES = new HashMap<>();
    private static final Map<Identifier, RenderType> AFTERIMAGE_STENCILS = new HashMap<>();
    private static final Map<Identifier, RenderType> ITEM_AFTERIMAGE_STENCILS = new HashMap<>();
    private static final Map<Identifier, RenderType> ITEM_AFTERIMAGES = new HashMap<>();
    private static final Map<Identifier, RenderType> ENTITY_OVERLAYS = new HashMap<>();
    private static final Map<Identifier, RenderType> PARTICLE_MODELS = new HashMap<>();
    private static final Map<Identifier, RenderType> TRAILS = new HashMap<>();
    private static final Map<Identifier, TextureResources> GLINT_TEXTURES = new HashMap<>();
    private static final Set<Entity> GLINT_OWNERS = new HashSet<>();
    private static final Map<Integer, RenderType> GLINT_LAYERS = new HashMap<>();

    private EpicFightRenderTypes() {}

    public static RenderType makeTriangulated(RenderType layer) {
        return RenderLayerVariants.dynamicTriangles(layer);
    }

    public static RenderType getTriangulated(RenderType layer) {
        return RenderLayerVariants.triangles(layer);
    }

    public static RenderType replaceTexture(Identifier texture, RenderType layer) {
        return RenderLayerVariants.withTexture(layer, texture);
    }

    public static RenderType entityUIColor() {
        return RenderTypes.debugQuads();
    }

    public static RenderType entityUITexture(Identifier texture) {
        return UI_TEXTURES.computeIfAbsent(texture, id -> layer("entity_ui_texture", textured(GuiPipeline.TEXTURED.pipeline(), id)));
    }

    public static RenderType trail(Identifier texture) {
        return TRAILS.computeIfAbsent(texture, id -> layer("weapon_trail",
            RenderSetup.builder(stage -> RenderPipelines.particle(new RenderPipelines.ParticleParameters(ParticleRenderPipelineVariant.TRANSLUCENT, stage)))
                .withTexture("Sampler0", id, () -> RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST))
                .useLightmap()
                .sortOnUpload()));
    }

    public static RenderType particleModel(Identifier texture) {
        return PARTICLE_MODELS.computeIfAbsent(texture, id -> layer("particle_model", textured(MODEL_PARTICLE, id).useLightmap()));
    }

    public static RenderType untexturedParticleModel() {
        return particleModel(WHITE);
    }

    public static RenderType debugCollider() {
        return RenderTypes.linesDepthBias();
    }

    public static RenderType debugQuads() {
        return RenderTypes.debugQuads();
    }

    private static final GuiPipeline DIAL = GuiPipeline.of(() -> GUI_TEXTURED_TRIANGLES);

    public static GuiPipeline guiTexturedTriangles() {
        return DIAL;
    }

    public static RenderType guiTriangle() {
        return GUI_LAYER;
    }

    public static RenderType overlayModel(Identifier texture) {
        return ENTITY_OVERLAYS.computeIfAbsent(texture, id ->
            layer("overlay_model", textured(ENTITY_OVERLAY, id).useLightmap().useOverlay()));
    }

    public static RenderType entityAfterimageStencil(Identifier texture) {
        return AFTERIMAGE_STENCILS.computeIfAbsent(texture, id -> layer("entity_afterimage_stencil", textured(ACTOR_STENCIL, id)));
    }

    public static RenderType itemAfterimageStencil() {
        return itemAfterimageStencil(TextureAtlas.LOCATION_BLOCKS);
    }

    public static RenderType itemAfterimageStencil(Identifier atlas) {
        return ITEM_AFTERIMAGE_STENCILS.computeIfAbsent(atlas,
            id -> layer("item_afterimage_stencil", textured(ITEM_STENCIL, id)));
    }

    public static RenderType entityAfterimageTranslucent(Identifier texture) {
        return overlayModel(texture);
    }

    public static RenderType itemAfterimageTranslucent() {
        return itemAfterimageTranslucent(TextureAtlas.LOCATION_BLOCKS);
    }

    public static RenderType itemAfterimageTranslucent(Identifier atlas) {
        return ITEM_AFTERIMAGES.computeIfAbsent(atlas,
            id -> layer("item_afterimage", textured(ITEM_OVERLAY, id).useLightmap().useOverlay().sortOnUpload()));
    }

    public static RenderType entityAfterimageWhite() {
        return WHITE_ENTITY_AFTERIMAGE;
    }

    public static RenderType itemAfterimageWhite() {
        return WHITE_ITEM_AFTERIMAGE;
    }

    public static RenderType blockHighlight() {
        return BLOCK_HIGHLIGHT;
    }

    public static void freeUnusedWorldRenderTypes() {
        GLINT_OWNERS.removeIf(Entity::isRemoved);
        if (GLINT_OWNERS.isEmpty() && !GLINT_LAYERS.isEmpty()) clearWorldRenderTypes();
    }

    public static void clearWorldRenderTypes() {
        var textures = Minecraft.getInstance().getTextureManager();
        GLINT_LAYERS.keySet().forEach(rgb -> textures.release(glintId(rgb)));
        GLINT_TEXTURES.values().forEach(TextureResources::close);
        GLINT_TEXTURES.clear();
        GLINT_LAYERS.clear();
        GLINT_OWNERS.clear();
        UI_TEXTURES.clear();
        AFTERIMAGE_STENCILS.clear();
        ENTITY_OVERLAYS.clear();
    }

    public static RenderType coloredGlintWorldRendertype(Entity owner, float r, float g, float b) {
        return coloredGlintWorldRendertype(owner, channel(r), channel(g), channel(b));
    }

    public static RenderType coloredGlintWorldRendertype(Entity owner, int r, int g, int b) {
        int rgb = Math.clamp(r, 0, 255) << 16 | Math.clamp(g, 0, 255) << 8 | Math.clamp(b, 0, 255);
        GLINT_OWNERS.add(owner);
        return GLINT_LAYERS.computeIfAbsent(rgb, value -> {
            Identifier texture = glintId(value);
            var image = new NativeImage(64, 64, false);
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    float wave = 0.5f + 0.5f * (float) Math.cos((x + 2 * y) * Math.PI / 16);
                    float strength = .16f + .84f * wave * wave * wave;
                    image.setPixel(x, y, 0xff000000
                        | Math.round(((value >> 16) & 255) * strength) << 16
                        | Math.round(((value >> 8) & 255) * strength) << 8
                        | Math.round((value & 255) * strength));
                }
            }
            try (image) {
                var resources = TextureResources.from2dImage(texture::toString, image);
                Minecraft.getInstance().getTextureManager().registerProvider(texture, new ExternalTextureProvider(resources));
                GLINT_TEXTURES.put(texture, resources);
            }
            return layer("colored_glint", textured(GLINT, texture).setTextureTransform(TextureTransform.ARMOR_ENTITY_GLINT_TEXTURING));
        });
    }

    private static int channel(float component) {
        return Math.round(Math.clamp(component, 0, 1) * 255);
    }

    private static Identifier glintId(int rgb) {
        return id("generated/glint/" + Integer.toHexString(rgb));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("epicfight", path);
    }

    private static RenderSetup.RenderSetupBuilder textured(RenderPipeline pipeline, Identifier texture) {
        return RenderSetup.nonOitBuilder(pipeline).withTexture("Sampler0", texture);
    }

    private static RenderType layer(String name, RenderSetup.RenderSetupBuilder setup) {
        return RenderTypeAccessor.epicfight$create("epicfight_" + name, setup.createRenderSetup());
    }

    private static final class LayerPipeline extends RenderPipeline {
        LayerPipeline(String path, RenderPipeline source, PrimitiveTopology topology, DepthStencilState depth, ColorTargetState color) {
            super(id("pipeline/" + path), source.getShaders(), source.getShaderDefines(), source.getBindGroupLayouts(),
                color == null ? source.getColorTargetStates().toArray(ColorTargetState[]::new) : new ColorTargetState[] {color},
                depth == null ? source.getDepthStencilState() : depth, source.getPolygonMode(), source.isCull(),
                source.getVertexFormatBindings().toArray(VertexFormat[]::new), topology, source.pushConstantSize());
        }
    }
}
