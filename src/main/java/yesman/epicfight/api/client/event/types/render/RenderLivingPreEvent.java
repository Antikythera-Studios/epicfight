package yesman.epicfight.api.client.event.types.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.event.CancelableEvent;
import yesman.epicfight.api.event.Event;
import yesman.epicfight.client.renderer.EntityRenderSource;

/// Fires before the renderer queues a living entity's model and accessory layers.
public class RenderLivingPreEvent extends Event implements CancelableEvent {
    private final EntityRenderSource source;
    private final EntityRenderer<?, ?> renderer;
    private final LivingEntityRenderState state;
    private final PoseStack poseStack;
    private final SubmitNodeCollector collector;
    private final CameraRenderState camera;
    private boolean modelReplaced;
    private boolean handsReplaced;
    private final Set<RenderLayer<?, ?>> replacedLayers = new HashSet<>();

    public RenderLivingPreEvent(EntityRenderSource source, EntityRenderer<?, ?> renderer, LivingEntityRenderState state,
                                PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        this.source = source;
        this.renderer = renderer;
        this.state = state;
        this.poseStack = poseStack;
        this.collector = collector;
        this.camera = camera;
    }

    public LivingEntity getEntity() {
        return this.source.entity();
    }

    public EntityRenderer<?, ?> getRenderer() {
        return this.renderer;
    }

    public float getPartialTick() {
        return this.source.partialTick();
    }

    public PoseStack getPoseStack() {
        return this.poseStack;
    }

    public SubmitNodeCollector getCollector() {
        return this.collector;
    }

    public LivingEntityRenderState getState() {
        return this.state;
    }

    public CameraRenderState getCamera() {
        return this.camera;
    }

    public boolean isGuiPreview() {
        return !this.camera.initialized;
    }

    public int getPackedLight() {
        return this.state.lightCoords;
    }

    public void replaceModel() {
        this.modelReplaced = true;
    }

    public void replaceHands() {
        this.handsReplaced = true;
    }

    public boolean hasReplacedModel() {
        return this.modelReplaced;
    }

    public void replaceLayer(RenderLayer<?, ?> layer) {
        this.replacedLayers.add(layer);
    }

    public Replacements replacements() {
        return new Replacements(this.modelReplaced, this.handsReplaced, Set.copyOf(this.replacedLayers));
    }

    public record Replacements(boolean model, boolean hands, Set<RenderLayer<?, ?>> layers) {}
}
