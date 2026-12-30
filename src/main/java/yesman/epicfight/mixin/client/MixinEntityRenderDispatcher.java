package yesman.epicfight.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.client.events.engine.RenderEngine;

@Mixin(EntityRenderDispatcher.class)
public abstract class MixinEntityRenderDispatcher {
    @WrapOperation(method = "submit", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"))
    private void epicfight$submitPreset(EntityRenderer<?, ?> renderer, EntityRenderState state, PoseStack pose,
                                      SubmitNodeCollector collector, CameraRenderState camera, Operation<Void> original) {
        if (renderer instanceof LivingEntityRenderer<?, ?, ?>
            || !RenderEngine.getInstance().submitCustomEntityPreset(state, pose, collector, camera)) {
            original.call(renderer, state, pose, collector, camera);
            return;
        }
        if (state.leashStates != null) {
            state.leashStates.forEach(leash -> collector.submitLeash(pose, leash));
        }
        if (state.nameTag != null && state.nameTagAttachment != null) {
            collector.submitNameTag(pose, state.nameTagAttachment, 0, state.nameTag,
                !state.isDiscrete, state.lightCoords, camera);
        }
    }

    @Inject(method = "onResourceManagerReload", at = @At("RETURN"))
    private void epicfight$afterRendererReload(ResourceManager resources, CallbackInfo callback) {
        RenderEngine.getInstance().completeRendererReload();
    }
}
