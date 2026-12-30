package yesman.epicfight.client.renderer;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.oit.OitStage;
import java.util.function.Function;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.mixin.client.RenderSetupAccessor;
import yesman.epicfight.mixin.client.RenderTypeAccessor;
import yesman.epicfight.mixin.client.TextureBindingAccessor;

/** Derives RenderPearl layers for the triangle meshes used by Epic Fight. */
public final class RenderLayerVariants {
    private static final Map<RenderPipeline, RenderPipeline> TRIANGLE_PIPELINES = new IdentityHashMap<>();
    private static final Map<RenderType, RenderType> TRIANGLE_LAYERS = new WeakHashMap<>();
    private static final Map<RenderType, Map<Identifier, RenderType>> TEXTURED_LAYERS = new WeakHashMap<>();

    private static final Map<RenderPipeline, RenderPipeline> SKIN_PIPELINES = new IdentityHashMap<>();
    private static final Map<RenderType, RenderType> SKIN_LAYERS = new WeakHashMap<>();
    private static final Identifier ENTITY_SHADER = Identifier.withDefaultNamespace("core/entity");
    private static final Identifier SKIN_SHADER = Identifier.fromNamespaceAndPath("epicfight", "core/skinning_entity");
    private static final String PALETTE = "EpicSkinning";
    private static final BindGroupLayout SKIN_BINDINGS = BindGroupLayout.builder()
        .withUniform(PALETTE, UniformType.COMBINED_IMAGE_SAMPLER).build();
    private static final VertexFormat SKIN_FORMAT = skinVertexFormat();

    private RenderLayerVariants() {}

    public static @Nullable RenderType skinned(RenderType layer) {
        var cached = SKIN_LAYERS.get(layer);
        if (cached != null) return cached;
        var provider = state(layer).epicfight$pipelineProvider();
        if (!canSkin(provider.apply(null))) return null;
        return SKIN_LAYERS.computeIfAbsent(layer, key -> {
            var skin = skinPipeline(provider.apply(null));
            var paletteOnly = RenderSetup.nonOitBuilder(skin).withTexture(PALETTE, GpuSkinningPalette.TEXTURE).createRenderSetup();
            Map<String, Object> textures = new HashMap<>(state(key).epicfight$textures());
            textures.put(PALETTE, ((RenderSetupAccessor) (Object) paletteOnly).epicfight$textures().get(PALETTE));
            return copy(key, stage -> skinPipeline(provider.apply(stage)), Map.copyOf(textures));
        });
    }

    private static boolean canSkin(RenderPipeline pipeline) {
        if (pipeline == null || !ENTITY_SHADER.equals(pipeline.getShaders().get(ShaderType.VERTEX))) return false;
        var bindings = pipeline.getVertexFormatBindings();
        return !bindings.isEmpty() && DefaultVertexFormat.ENTITY.equals(bindings.getFirst())
            && bindings.stream().skip(1).allMatch(java.util.Objects::isNull);
    }

    private static RenderPipeline skinPipeline(RenderPipeline source) {
        return SKIN_PIPELINES.computeIfAbsent(source, SkinPipeline::new);
    }

    private static VertexFormat[] skinVertexBindings(RenderPipeline source) {
        var bindings = source.getVertexFormatBindings().toArray(VertexFormat[]::new);
        bindings[0] = SKIN_FORMAT;
        return bindings;
    }

    private static VertexFormat skinVertexFormat() {
        var format = VertexFormat.builder(0);
        for (var element : DefaultVertexFormat.ENTITY.getElements()) {
            var type = element.name().equals(DefaultVertexFormat.NORMAL_SEMANTIC_NAME)
                ? GpuFormat.RGB32_FLOAT : element.format();
            format.addAttribute(element.name(), type);
        }
        return format.addAttribute(DefaultVertexFormat.UV3_SEMANTIC_NAME, GpuFormat.RG32_FLOAT).build();
    }

    private static Map<ShaderType, Identifier> skinShaders(RenderPipeline source) {
        var shaders = new HashMap<>(source.getShaders());
        shaders.put(ShaderType.VERTEX, SKIN_SHADER);
        return shaders;
    }

    private static java.util.List<BindGroupLayout> skinBindings(RenderPipeline source) {
        var layouts = new ArrayList<>(source.getBindGroupLayouts());
        layouts.add(SKIN_BINDINGS);
        return layouts;
    }

    private static final class SkinPipeline extends RenderPipeline {
        SkinPipeline(RenderPipeline source) {
            super(Identifier.fromNamespaceAndPath("epicfight", "skinning/"
                    + source.getLocation().getNamespace() + "/" + source.getLocation().getPath()),
                skinShaders(source), source.getShaderDefines(), skinBindings(source),
                source.getColorTargetStates().toArray(ColorTargetState[]::new), source.getDepthStencilState(),
                source.getPolygonMode(), source.isCull(), skinVertexBindings(source),
                PrimitiveTopology.TRIANGLES, source.pushConstantSize());
        }
    }

    public static RenderType triangles(RenderType layer) {
        return layer.primitiveTopology() == PrimitiveTopology.QUADS
            ? TRIANGLE_LAYERS.computeIfAbsent(layer, RenderLayerVariants::dynamicTriangles)
            : layer;
    }

    public static RenderType dynamicTriangles(RenderType layer) {
        if (layer.primitiveTopology() != PrimitiveTopology.QUADS) return layer;
        RenderSetupAccessor state = state(layer);
        var provider = state.epicfight$pipelineProvider();
        RenderType converted = copy(layer, stage -> trianglePipeline(provider.apply(stage)), state.epicfight$textures());
        ((RenderTypeAccessor) converted).epicfight$setOutline(
            layer.outline().map(RenderLayerVariants::dynamicTriangles));
        return converted;
    }

    public static RenderType withTexture(RenderType layer, Identifier texture) {
        RenderSetupAccessor state = state(layer);
        String name = state.epicfight$outlineTextureName();
        if (name == null || !state.epicfight$textures().containsKey(name)) name = "Sampler0";
        String samplerName = name;
        Object binding = state.epicfight$textures().get(samplerName);
        if (binding == null) return layer;
        return TEXTURED_LAYERS.computeIfAbsent(layer, ignored -> new HashMap<>())
            .computeIfAbsent(texture, id -> {
                RenderSetup oneTexture = RenderSetup.builder(state.epicfight$pipelineProvider())
                    .withTexture(samplerName, texture, ((TextureBindingAccessor) binding).epicfight$sampler())
                    .createRenderSetup();
                Map<String, Object> textures = new HashMap<>(state.epicfight$textures());
                textures.put(samplerName, ((RenderSetupAccessor) (Object) oneTexture).epicfight$textures().get(samplerName));
                RenderType result = copy(layer, state.epicfight$pipelineProvider(), Map.copyOf(textures));
                if (layer.primitiveTopology() == PrimitiveTopology.TRIANGLES) {
                    ((RenderTypeAccessor) result).epicfight$setOutline(result.outline().map(RenderLayerVariants::triangles));
                }
                return result;
            });
    }

    private static RenderSetupAccessor state(RenderType layer) {
        return (RenderSetupAccessor) (Object) ((RenderTypeAccessor) layer).epicfight$state();
    }

    private static RenderType copy(RenderType layer, Function<OitStage, RenderPipeline> pipeline, Map<String, ?> textures) {
        RenderSetupAccessor state = state(layer);
        // StagedVertexBuffer sorts quads. Translucent triangle layers retain their OIT passes.
        boolean sort = layer.sortOnUpload() && pipeline.apply(null).getPrimitiveTopology() == PrimitiveTopology.QUADS;
        RenderSetup setup = RenderSetupAccessor.epicfight$create(pipeline, textures,
            state.epicfight$usesLightmap(), state.epicfight$usesOverlay(), state.epicfight$layeringTransform(),
            state.epicfight$textureTransform(), state.epicfight$outlineProperty(), state.epicfight$outlineTextureName(),
            layer.affectsCrumbling(), sort, layer.forceSolidModelPhase());
        return RenderTypeAccessor.epicfight$create(((RenderTypeAccessor) layer).epicfight$name(), setup);
    }

    private static RenderPipeline trianglePipeline(RenderPipeline pipeline) {
        if (pipeline == null || pipeline.getPrimitiveTopology() == PrimitiveTopology.TRIANGLES) return pipeline;
        return TRIANGLE_PIPELINES.computeIfAbsent(pipeline, TrianglePipeline::new);
    }

    private static final class TrianglePipeline extends RenderPipeline {
        TrianglePipeline(RenderPipeline source) {
            super(Identifier.fromNamespaceAndPath("epicfight", "triangles/"
                    + source.getLocation().getNamespace() + "/" + source.getLocation().getPath()),
                source.getShaders(), source.getShaderDefines(), source.getBindGroupLayouts(),
                source.getColorTargetStates().toArray(ColorTargetState[]::new), source.getDepthStencilState(),
                source.getPolygonMode(), source.isCull(), source.getVertexFormatBindings().toArray(VertexFormat[]::new),
                PrimitiveTopology.TRIANGLES, source.pushConstantSize());
        }
    }
}
