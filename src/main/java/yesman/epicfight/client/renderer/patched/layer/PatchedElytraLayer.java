package yesman.epicfight.client.renderer.patched.layer;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public class PatchedElytraLayer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends EntityModel<?>>
        extends PatchedLayer<E, T, M, WingsLayer<?, ?>> {
    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    protected boolean submitLayer(E entity, T patch, WingsLayer<?, ?> original, RenderLivingPreEvent event,
                                  OpenMatrix4f[] poses) {
        var chest = patch.getArmature().searchJointByName("Chest");
        if (original == null || chest == null || !(event.getState() instanceof HumanoidRenderState state)) {
            return false;
        }
        OpenMatrix4f transform = new OpenMatrix4f().scale(new Vec3f(-.9F, -.9F, .9F))
            .translate(new Vec3f(0, -.5F, -.1F)).mulFront(poses[chest.getId()]);
        var pose = event.getPoseStack();
        pose.pushPose();
        try {
            MathUtils.mulStack(pose, transform);
            RenderLayer layer = original;
            layer.submit(pose, event.getCollector(), event.getPackedLight(), state, state.yRot, state.xRot);
        } finally {
            pose.popPose();
        }
        return true;
    }
}
