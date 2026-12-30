package yesman.epicfight.client.renderer.patched.layer;

import java.util.function.ToIntFunction;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.layers.StuckInBodyLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.config.ClientConfig;
import yesman.epicfight.mixin.client.StuckInBodyLayerAccessor;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public abstract class PatchedStuckInBodyLayer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends PlayerModel>
        extends PatchedLayer<E, T, M, StuckInBodyLayer<?, ?>> {
    private final ToIntFunction<AvatarRenderState> count;

    protected PatchedStuckInBodyLayer(ToIntFunction<AvatarRenderState> count) {
        this.count = count;
    }

    @Override
    protected boolean submitLayer(E entity, T patch, @Nullable StuckInBodyLayer<?, ?> original,
                                  RenderLivingPreEvent event, OpenMatrix4f[] poses) {
        if (original == null || !(event.getState() instanceof AvatarRenderState avatar) || poses.length == 0) {
            return false;
        }

        int count = Math.min(ClientConfig.maxStuckProjectiles, this.count.applyAsInt(avatar));
        if (count <= 0) return true;

        var pose = event.getPoseStack();
        var nativeLayer = (StuckInBodyLayerAccessor) original;
        var armature = patch.getArmature();
        var random = RandomSource.create(entity.getId());
        var offset = new Vec3f();
        for (int projectile = 0; projectile < count; projectile++) {
            int jointIndex = (int) (Math.abs((long) random.nextInt()) % poses.length);
            var joint = armature.searchJointById(jointIndex);
            float x = random.nextFloat();
            float y = random.nextFloat();
            float z = random.nextFloat();
            if (joint == null) continue;

            pose.pushPose();
            try {
                MathUtils.mulStack(pose, poses[jointIndex]);
                joint.getLocalTransform().toTranslationVector(offset);
                pose.translate(Mth.lerp(x, -.5F, .5F) * offset.x,
                    Mth.lerp(y, -.5F, .5F) * offset.y, Mth.lerp(z, -.5F, .5F) * offset.z);
                nativeLayer.epicfight$submitStuckItem(pose, event.getCollector(), event.getPackedLight(),
                    1 - 2 * x, 1 - 2 * y, 1 - 2 * z, avatar.outlineColor);
            } finally {
                pose.popPose();
            }
        }
        return true;
    }
}
