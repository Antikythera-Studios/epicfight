package yesman.epicfight.client.renderer.patched.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.mixin.client.CustomHeadLayerAccessor;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public class PatchedHeadLayer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends EntityModel<?>>
        extends PatchedLayer<E, T, M, CustomHeadLayer<?, ?>> {
    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    protected boolean submitLayer(E entity, T patch, CustomHeadLayer<?, ?> original,
                                  RenderLivingPreEvent event, OpenMatrix4f[] poses) {
        var state = event.getState();
        if (state.headItem.isEmpty() && state.wornHeadType == null) {
            return true;
        }
        var head = patch.getArmature().searchJointByName("Head");
        if (original == null || head == null) {
            return false;
        }
        var transforms = ((CustomHeadLayerAccessor) original).epicfight$transforms();
        var pose = event.getPoseStack();
        OpenMatrix4f joint = new OpenMatrix4f().scale(new Vec3f(-1, -1, 1))
            .mulFront(poses[head.getId()]).translate(0, .02F, 0);

        RenderLayer layer = original;
        var model = layer.getParentModel();
        model.setupAnim(state);
        var vanillaHeadPose = new PoseStack();
        vanillaHeadPose.scale(transforms.horizontalScale(), transforms.verticalScale(), transforms.horizontalScale());
        model.root().translateAndRotate(vanillaHeadPose);
        ((HeadedModel) model).translateToHead(vanillaHeadPose);
        var inverse = vanillaHeadPose.last().pose().invert();
        if (!inverse.isFinite()) {
            return false;
        }

        pose.pushPose();
        try {
            MathUtils.mulStack(pose, joint);
            if (entity.isBaby()) {
                pose.translate(0, -1.2F, 0);
                pose.scale(1.6F, 1.6F, 1.6F);
            }
            pose.scale(transforms.horizontalScale(), transforms.verticalScale(), transforms.horizontalScale());
            pose.mulPose(inverse);
            layer.submit(pose, event.getCollector(), event.getPackedLight(), state, state.yRot, state.xRot);
        } finally {
            pose.popPose();
        }
        return true;
    }
}
