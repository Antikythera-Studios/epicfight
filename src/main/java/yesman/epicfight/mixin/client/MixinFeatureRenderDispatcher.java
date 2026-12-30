package yesman.epicfight.mixin.client;

import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.client.renderer.GpuSkinningPalette;

@Mixin(FeatureRenderDispatcher.class)
abstract class MixinFeatureRenderDispatcher {
    @Inject(method = "prepareFrameWithContext", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/StagedVertexBuffer;upload()V"))
    private void epicfight$flushSkinningPalette(CallbackInfoReturnable<FeatureRenderDispatcher.PreparedFrame> callback) {
        GpuSkinningPalette.flush();
    }
}
