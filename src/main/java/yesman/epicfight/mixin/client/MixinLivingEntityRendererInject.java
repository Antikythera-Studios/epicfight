package yesman.epicfight.mixin.client;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.client.renderer.EntityRenderSource;

@Mixin(LivingEntityRenderer.class)
public abstract class MixinLivingEntityRendererInject extends EntityRenderer<LivingEntity, LivingEntityRenderState> {
    @Unique
    private static final String EPICFIGHT_SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";
    @Unique
    private static final RenderStateDataKey<RenderLivingPreEvent.Replacements> EPICFIGHT_REPLACED_PARTS =
        RenderStateDataKey.create(() -> "epicfight:replaced_render_parts");

    protected MixinLivingEntityRendererInject(EntityRendererProvider.Context context) {
        super(context);
    }

    @Inject(
        method = EPICFIGHT_SUBMIT,
        at = @At("HEAD"),
        cancellable = true
    )
    private void epicfight$submitLiving(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                        CameraRenderState camera, CallbackInfo callback) {
        EntityRenderSource source = EntityRenderSource.get(state);
        FabricRenderState renderState = (FabricRenderState) state;
        renderState.setData(EPICFIGHT_REPLACED_PARTS, null);
        if (source == null) {
            return;
        }
        RenderLivingPreEvent event = new RenderLivingPreEvent(source, this, state, poseStack, collector, camera);
        if (EpicFightClientEventHooks.Render.RENDER_LIVING_PRE.post(event).isCanceled()) {
            super.submit(state, poseStack, collector, camera);
            callback.cancel();
        } else {
            renderState.setData(EPICFIGHT_REPLACED_PARTS, event.replacements());
        }
    }

    @WrapWithCondition(method = EPICFIGHT_SUBMIT, at = @At(value = "INVOKE", target =
        "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/UvMapping;I)V"))
    private boolean epicfight$keepVanillaModel(SubmitNodeCollector collector, Model<?> model, Object state, PoseStack pose,
                                               RenderType renderType, int light, int overlay, int tint, UvMapping mapping,
                                               int outline) {
        var replaced = epicfight$replacements((EntityRenderState) state);
        return replaced == null || !replaced.model();
    }

    @WrapWithCondition(method = EPICFIGHT_SUBMIT, at = @At(value = "INVOKE", target =
        "Lnet/minecraft/client/renderer/entity/layers/RenderLayer;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/EntityRenderState;FF)V"))
    private boolean epicfight$keepVanillaLayer(RenderLayer<?, ?> layer, PoseStack pose, SubmitNodeCollector collector,
                                               int light, EntityRenderState state, float yRot, float xRot) {
        var replaced = epicfight$replacements(state);
        return replaced == null || !replaced.layers().contains(layer)
            && !(layer instanceof ItemInHandLayer<?, ?> && replaced.hands());
    }

    @Unique
    private static RenderLivingPreEvent.Replacements epicfight$replacements(EntityRenderState state) {
        return ((FabricRenderState) state).getData(EPICFIGHT_REPLACED_PARTS);
    }
}
