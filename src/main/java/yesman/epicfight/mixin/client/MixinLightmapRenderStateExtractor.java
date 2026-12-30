package yesman.epicfight.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.client.events.engine.RenderEngine;

@Mixin(LightmapRenderStateExtractor.class)
public abstract class MixinLightmapRenderStateExtractor {
    @Shadow
    private boolean needsUpdate;
    @Unique
    private boolean epicfight$modifiedLastFrame;

    @Inject(method = "extract", at = @At("HEAD"))
    private void epicfight$refreshForEffects(LightmapRenderState state, float partialTick, CallbackInfo callback) {
        boolean gammaEffect = RenderEngine.getInstance().getOverlayManager().isGammaChanged();
        if (gammaEffect || this.epicfight$modifiedLastFrame) {
            this.needsUpdate = true;
        }
        this.epicfight$modifiedLastFrame = gammaEffect;
    }

    @ModifyExpressionValue(method = "extract",
        at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 0))
    private float epicfight$applyEffectGamma(float gamma) {
        return RenderEngine.getInstance().getOverlayManager().effectGamma(gamma);
    }
}
