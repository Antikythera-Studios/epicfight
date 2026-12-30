package yesman.epicfight.api.client.event.types.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import yesman.epicfight.api.event.CancelableEvent;
import yesman.epicfight.api.event.Event;

/// Fires before Minecraft submits first-person hands to its HUD render pass.
public class RenderHandEvent extends Event implements CancelableEvent {
    private final LocalPlayer player;
    private final AvatarRenderState avatar;
    private final FirstPersonHandsAndItemsRenderState hands;
    private final float partialTick;
    private final PoseStack poseStack;
    private final SubmitNodeCollector collector;

    public RenderHandEvent(LocalPlayer player, AvatarRenderState avatar, FirstPersonHandsAndItemsRenderState hands,
                           float partialTick, PoseStack poseStack, SubmitNodeCollector collector) {
        this.player = player;
        this.avatar = avatar;
        this.hands = hands;
        this.partialTick = partialTick;
        this.poseStack = poseStack;
        this.collector = collector;
    }

    public LocalPlayer getPlayer() {
        return this.player;
    }

    public AvatarRenderState getAvatar() {
        return this.avatar;
    }

    public FirstPersonHandsAndItemsRenderState getHands() {
        return this.hands;
    }

    public float getPartialTick() {
        return this.partialTick;
    }

    public PoseStack getPoseStack() {
        return this.poseStack;
    }

    public SubmitNodeCollector getCollector() {
        return this.collector;
    }

    public int getPackedLight() {
        return this.avatar.lightCoords;
    }
}
