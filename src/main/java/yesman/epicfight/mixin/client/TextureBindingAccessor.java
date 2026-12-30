package yesman.epicfight.mixin.client;

import com.mojang.renderpearl.api.textures.GpuSampler;
import java.util.function.Supplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.renderer.rendertype.RenderSetup$TextureBinding")
public interface TextureBindingAccessor {
    @Accessor("sampler")
    Supplier<GpuSampler> epicfight$sampler();
}
