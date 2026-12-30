package yesman.epicfight.mixin.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.util.Map;
import net.minecraft.client.renderer.oit.OitStage;
import java.util.function.Function;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(RenderSetup.class)
public interface RenderSetupAccessor {
    @Accessor("pipelineProvider")
    Function<OitStage, RenderPipeline> epicfight$pipelineProvider();

    @Accessor("textures")
    Map<String, ?> epicfight$textures();

    @Accessor("textureTransform")
    TextureTransform epicfight$textureTransform();

    @Accessor("outlineProperty")
    RenderSetup.OutlineProperty epicfight$outlineProperty();

    @Accessor("outlineTextureName")
    String epicfight$outlineTextureName();

    @Accessor("useLightmap")
    boolean epicfight$usesLightmap();

    @Accessor("useOverlay")
    boolean epicfight$usesOverlay();

    @Accessor("layeringTransform")
    LayeringTransform epicfight$layeringTransform();

    @Invoker("<init>")
    static RenderSetup epicfight$create(Function<OitStage, RenderPipeline> pipeline, Map<String, ?> textures,
        boolean lightmap, boolean overlay, LayeringTransform layering, TextureTransform texturing,
        RenderSetup.OutlineProperty outline, String outlineTexture, boolean crumbling, boolean sort, boolean solidPhase) {
        throw new AssertionError("RenderSetup mixin was not applied");
    }
}
