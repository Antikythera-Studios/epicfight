package yesman.epicfight.client.renderer.patched.item;

import com.google.gson.JsonElement;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public class RenderFilledMap extends RenderItemBase {
    private static final RenderType MAP_BACKGROUND = RenderTypes.text(Identifier.withDefaultNamespace("textures/map/map_background.png"));

    public RenderFilledMap(JsonElement jsonElement) {
        super(jsonElement);
    }

    @Override
    public void renderItemInHand(ItemStack stack, LivingEntityPatch<?> entityPatch, InteractionHand hand, OpenMatrix4f[] poses,
                                 SubmitNodeCollector collector, PoseStack pose, int packedLight, float partialTicks) {
        pose.pushPose();
        try {
            MathUtils.mulStack(pose, this.getCorrectionMatrix(entityPatch, hand, poses));
            if (hand == InteractionHand.MAIN_HAND && entityPatch.getOriginal().getOffhandItem().isEmpty()) {
                pose.scale(2, 2, 2);
            }
            pose.rotateDegrees(Axis.YP, 180);
            pose.rotateDegrees(Axis.ZP, 180);
            pose.scale(.38F, .38F, .38F);
            pose.translate(-.5F, -.5F, 0);
            pose.scale(1 / 128F, 1 / 128F, 1 / 128F);

            collector.submitCustomGeometry(pose, MAP_BACKGROUND, (framePose, output) -> {
                vertex(framePose, output, -7, -7, 0, 0, packedLight);
                vertex(framePose, output, 135, -7, 1, 0, packedLight);
                vertex(framePose, output, 135, 135, 1, 1, packedLight);
                vertex(framePose, output, -7, 135, 0, 1, packedLight);
            });

            var id = stack.get(DataComponents.MAP_ID);
            var data = MapItem.getSavedData(stack, entityPatch.getOriginal().level());
            if (id != null && data != null) {
                var renderer = Minecraft.getInstance().getMapRenderer();
                var map = new MapRenderState();
                renderer.extractRenderState(id, data, map);
                renderer.submit(map, pose, collector, false, packedLight);
            }
        } finally {
            pose.popPose();
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer output, float x, float y, float u, float v, int light) {
        output.addVertex(pose, x, y, 0).setColor(0xffffffff).setUv(u, v).setLight(light);
    }
}
