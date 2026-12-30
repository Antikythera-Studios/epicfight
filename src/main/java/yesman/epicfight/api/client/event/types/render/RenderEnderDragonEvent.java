package yesman.epicfight.api.client.event.types.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.state.EnderDragonRenderState;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import yesman.epicfight.api.event.CancelableEvent;
import yesman.epicfight.api.event.Event;

public class RenderEnderDragonEvent extends Event implements CancelableEvent {
    private final EnderDragon entity;
    private final EnderDragonRenderer renderer;
    private final EnderDragonRenderState state;
    private final PoseStack poseStack;
    private final SubmitNodeCollector collector;

    public RenderEnderDragonEvent(EnderDragon entity, EnderDragonRenderer renderer, EnderDragonRenderState state,
                                 PoseStack poseStack, SubmitNodeCollector collector) {
        this.entity = entity;
        this.renderer = renderer;
        this.state = state;
        this.poseStack = poseStack;
        this.collector = collector;
    }

    public EnderDragon getEntity() {
        return this.entity;
    }

    public EnderDragonRenderer getRenderer() {
        return this.renderer;
    }

    public EnderDragonRenderState getState() {
        return this.state;
    }

    public float getPartialRenderTick() {
        return this.state.partialTicks;
    }

    public PoseStack getPoseStack() {
        return this.poseStack;
    }

    public SubmitNodeCollector getCollector() {
        return this.collector;
    }

    public int getLight() {
        return this.state.lightCoords;
    }
}
