package yesman.epicfight.client.renderer;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.phys.Vec3;

/** Extracts the visible mining guide from the same target as the vanilla block outline. */
public final class MiningBlockGuide {
    static final RenderStateDataKey<Overlay> GUIDE = RenderStateDataKey.create(() -> "epicfight:mining_block_guide");
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final int ALPHA = 0x66000000;

    private MiningBlockGuide() {}

    public static void extract(LevelExtractionContext context, boolean inCombat, boolean canAttack, boolean showGuide) {
        var levelState = context.levelState();
        var data = (FabricRenderState) levelState;
        data.setData(GUIDE, null);
        var outline = levelState.blockOutlineRenderState;
        if (!inCombat || outline == null) {
            return;
        }

        if (canAttack) {
            levelState.blockOutlineRenderState = null;
        } else if (showGuide) {
            data.setData(GUIDE, capture(context.level(), outline.pos()));
        }
    }

    static Overlay capture(ClientLevel level, BlockPos pos) {
        var blockState = level.getBlockState(pos);
        if (blockState.getRenderShape() != RenderShape.MODEL) {
            return null;
        }

        var models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        var model = models.get(blockState);
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(RandomSource.create(blockState.getSeed(pos)), parts);

        var lighting = level.dimensionType().cardinalLightType().get();
        List<Face> faces = new ArrayList<>();
        for (Direction direction : DIRECTIONS) {
            if (Block.shouldRenderFace(blockState, level.getBlockState(pos.relative(direction)), direction)) {
                for (var part : parts) {
                    addFaces(faces, part.getQuads(direction), lighting);
                }
            }
        }
        for (var part : parts) {
            addFaces(faces, part.getQuads(null), lighting);
        }

        return faces.isEmpty() ? null : new Overlay(Vec3.atLowerCornerOf(pos).add(blockState.getOffset(pos)), List.copyOf(faces));
    }

    private static void addFaces(List<Face> faces, List<BakedQuad> quads, CardinalLighting lighting) {
        for (BakedQuad quad : quads) {
            var material = quad.materialInfo();
            var direction = material.shadeDirectionOverride();
            int shade = material.lightEmission() == 15 ? 255
                : Math.round(255 * lighting.byFace(direction == null ? quad.direction() : direction));
            faces.add(new Face(quad, ALPHA | (shade << 16) | (shade << 8) | shade));
        }
    }

    public static void submit(LevelSubmitContext context) {
        var levelState = context.levelState();
        Overlay overlay = ((FabricRenderState) levelState).getData(GUIDE);
        if (overlay == null) {
            return;
        }

        var relative = overlay.origin().subtract(levelState.cameraRenderState.pos);
        var stack = context.poseStack();
        stack.pushPose();
        try {
            stack.translate(relative.x, relative.y, relative.z);
            context.submitNodeCollector().submitCustomGeometry(stack, EpicFightRenderTypes.blockHighlight(), (pose, out) -> {
                for (Face face : overlay.faces()) {
                    for (int vertex = 0; vertex < BakedQuad.VERTEX_COUNT; vertex++) {
                        out.addVertex(pose, face.quad().position(vertex))
                            .setColor(face.color()).setUv(0.5F, 0.5F).setLight(LightCoordsUtil.FULL_BRIGHT);
                    }
                }
            });
        } finally {
            stack.popPose();
        }
    }

    record Face(BakedQuad quad, int color) {}
    record Overlay(Vec3 origin, List<Face> faces) {}
}
