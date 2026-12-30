package yesman.epicfight.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.render.RenderHandEvent;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class MixinItemInHandRenderer {
    @Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void epicfight$submitHands(float partialTick, PoseStack pose, SubmitNodeCollector collector,
                                      PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState hands,
                                      CallbackInfo callback) {
        Minecraft client = Minecraft.getInstance();
        var player = client.player;
        var avatar = playerState.avatarRenderState;
        if (player == null || client.getCameraEntity() != player || avatar == null || avatar.isSpectator
            || hands.handRenderSelection == null || hands.isScoping) {
            return;
        }
        var event = new RenderHandEvent(player, avatar, hands, partialTick, pose, collector);
        if (EpicFightClientEventHooks.Render.RENDER_HAND.post(event).isCanceled()) {
            callback.cancel();
        }
    }
}
