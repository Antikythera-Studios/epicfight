package yesman.epicfight.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import yesman.epicfight.client.renderer.LightningRenderHelper;
import yesman.epicfight.client.renderer.RenderLayerVariants;

public class DroppedNetherStarRenderer extends ItemEntityRenderer {
    public DroppedNetherStarRenderer(Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ItemEntity entity, ItemEntityRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        State star = (State)state;
        star.rayHeight = entity.getBbHeight() + Mth.sin((entity.getAge() + partialTick) / 10.0F + entity.bobOffs)
            * .1F + .1F;
        star.progress = (entity.tickCount + partialTick) * .01F;
    }

    @Override
    public void submit(ItemEntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, pose, collector, camera);

        State star = (State)state;
        float progress = star.progress;
        float pulse = (Mth.sin(progress * 5.0F) + 1.0F) * .5F;
        pose.pushPose();
        pose.translate(0, star.rayHeight, 0);
        var layer = RenderLayerVariants.triangles(RenderTypes.lightning());
        collector.submitCustomGeometry(pose, layer, (frame, output) -> {
            var lightPose = new PoseStack();
            lightPose.last().set(frame);
            LightningRenderHelper.renderCirclingLight(output, lightPose, 32, 0, 255, 9, .05F, progress, pulse);
        });
        pose.popPose();
    }

    public static class State extends ItemEntityRenderState {
        private float rayHeight;
        private float progress;
    }
}
