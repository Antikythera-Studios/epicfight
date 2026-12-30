package yesman.epicfight.client.renderer.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import yesman.epicfight.world.level.block.entity.FractureBlockEntity;

public class FractureBlockRenderer implements BlockEntityRenderer<FractureBlockEntity, FractureBlockRenderer.State> {
    private static final float RETURN_TICKS = 5.0F;

    public FractureBlockRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FractureBlockEntity fragment, State state, float partialTick, Vec3 camera,
                                   CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(fragment, state, partialTick, camera, crumbling);
        state.block = null;
        var original = fragment.getOriginalBlockState();
        if (!(fragment.getLevel() instanceof ClientLevel level) || original == null || original.isAir()) {
            return;
        }

        BlockPos position = fragment.getBlockPos();
        MovingBlockRenderState block = new MovingBlockRenderState();
        block.randomSeedPos = position;
        block.blockPos = position.above();
        block.blockState = original;
        block.biome = level.getBiome(position);
        block.cardinalLighting = level.cardinalLighting();
        block.lightEngine = level.getLightEngine();
        state.block = block;

        float age = fragment.getLifeTime() + partialTick;
        float settling = Math.clamp((age + RETURN_TICKS - fragment.getMaxLifeTime()) / RETURN_TICKS, 0, 1);
        state.translation.set(fragment.getTranslate()).mul(1 - settling);
        state.rotation.set(fragment.getRotation()).nlerp(state.restRotation, settling);

        double height = fragment.getBouncing();
        double halfDuration = Math.max(height * 4, 4);
        double offsetFromPeak = age / halfDuration - Math.sqrt(height);
        state.bounce = Math.max(height - offsetFromPeak * offsetFromPeak, 0);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.block == null) {
            return;
        }
        pose.pushPose();
        pose.translate(.5, .5, .5);
        pose.rotate(state.rotation);
        pose.translate(state.translation.x(), state.translation.y() + state.bounce, state.translation.z());
        pose.translate(-.5, -.5, -.5);
        collector.submitMovingBlock(pose, state.block, 0);
        pose.popPose();
    }

    public static class State extends BlockEntityRenderState {
        private MovingBlockRenderState block;
        private final Vector3f translation = new Vector3f();
        private final Quaternionf rotation = new Quaternionf();
        private final Quaternionf restRotation = new Quaternionf();
        private double bounce;
    }
}
