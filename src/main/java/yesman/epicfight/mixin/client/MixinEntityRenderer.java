package yesman.epicfight.mixin.client;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.client.renderer.EntityRenderSource;

@Mixin(EntityRenderer.class)
public abstract class MixinEntityRenderer {
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void epicfight$attachLivingSource(Entity entity, EntityRenderState state, float partialTick, CallbackInfo callback) {
        if (entity instanceof LivingEntity livingEntity) {
            new EntityRenderSource(livingEntity, partialTick).attachTo(state);
        }
    }
}
