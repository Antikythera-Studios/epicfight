package yesman.epicfight.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.render.RenderHandEvent;

@Mixin(value = ItemInHandRenderer.class)
public abstract class MixinItemInHandRenderer {
    /// Runs before the hands are chosen, as vanilla skips the main hand while a bow or a crossbow is used with the offhand.
    @Inject(
        method = "renderHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/player/LocalPlayer;I)V",
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionf;)V",
            ordinal = 1,
            shift = At.Shift.AFTER
        ),
        cancellable = true
    )
    private void epicfight$renderHandsWithItems(float partialTicks, PoseStack poseStack, MultiBufferSource.BufferSource bufferSource, LocalPlayer player, int packedLight, CallbackInfo callbackInfo) {
        RenderHandEvent event = new RenderHandEvent(player, partialTicks, poseStack, bufferSource, packedLight);

        boolean canceled = EpicFightClientEventHooks.Render.RENDER_HAND.post(event).isCanceled();
        if (canceled) {
            // Vanilla renderHandsWithItems calls bufferSource.endBatch() at the end.
            // Since we cancel the entire method, we must flush the buffer here,
            // otherwise the EpicFight first-person model is drawn but never appears on screen.
            bufferSource.endBatch();
            callbackInfo.cancel();
        }
    }
}