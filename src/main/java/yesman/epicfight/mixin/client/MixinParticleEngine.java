package yesman.epicfight.mixin.client;

import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.ParticlesRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.client.particle.GeometryParticle;
import yesman.epicfight.client.particle.GeometryParticleGroup;

@Mixin(ParticleEngine.class)
public abstract class MixinParticleEngine {
    @Shadow
    @Final
    private Map<ParticleRenderType, ParticleGroup<?>> particles;

    @Inject(method = "createParticleGroup", at = @At("HEAD"), cancellable = true)
    private void epicfight$createGeometryGroup(ParticleRenderType type, CallbackInfoReturnable<ParticleGroup<?>> result) {
        if (type == GeometryParticle.GROUP) {
            result.setReturnValue(new GeometryParticleGroup((ParticleEngine) (Object) this));
        }
    }

    @Inject(method = "extract", at = @At("TAIL"))
    private void epicfight$extractGeometry(ParticlesRenderState renderState, Frustum frustum, Camera camera,
                                            float partialTick, CallbackInfo callback) {
        ParticleGroup<?> geometry = this.particles.get(GeometryParticle.GROUP);
        if (geometry != null && !geometry.isEmpty()) {
            renderState.add(geometry.extractRenderState(frustum, camera, partialTick));
        }
    }
}
