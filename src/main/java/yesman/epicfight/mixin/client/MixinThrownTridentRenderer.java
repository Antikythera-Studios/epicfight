package yesman.epicfight.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.ThrownTridentRenderer;
import net.minecraft.client.renderer.entity.state.ThrownTridentRenderState;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.client.renderer.TridentRecallPose;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.projectile.ThrownTridentPatch;

@Mixin(ThrownTridentRenderer.class)
public abstract class MixinThrownTridentRenderer {
    @Unique
    private static final RenderStateDataKey<TridentRecallPose> RECALL_POSE =
        RenderStateDataKey.create(() -> "epicfight:trident_recall_pose");
    @Unique
    private static final String SUBMIT =
        "submit(Lnet/minecraft/client/renderer/entity/state/ThrownTridentRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";
    @Unique
    private static final String ROTATE =
        "Lcom/mojang/blaze3d/vertex/PoseStack;rotateDegrees(Lcom/mojang/math/Axis;F)V";

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/projectile/arrow/ThrownTrident;"
        + "Lnet/minecraft/client/renderer/entity/state/ThrownTridentRenderState;F)V", at = @At("TAIL"))
    private void epicfight$extractRecall(ThrownTrident trident, ThrownTridentRenderState state, float partialTick,
                                         CallbackInfo callback) {
        var patch = EpicFightCapabilities.getEntityPatch(trident, ThrownTridentPatch.class);
        var owner = trident.getOwner();
        TridentRecallPose recall = patch != null && patch.isInnateActivated() && owner != null
            ? TridentRecallPose.capture(owner.getPosition(partialTick).subtract(trident.getPosition(partialTick)), state.xRot)
            : null;
        ((FabricRenderState) state).setData(RECALL_POSE, recall);
    }

    @WrapOperation(method = SUBMIT, at = @At(value = "INVOKE", target = ROTATE, ordinal = 0))
    private void epicfight$submitRecallPose(PoseStack pose, Axis axis, float degrees, Operation<Void> original,
                                           ThrownTridentRenderState state) {
        var recall = ((FabricRenderState) state).getData(RECALL_POSE);
        if (recall == null) {
            original.call(pose, axis, degrees);
        } else {
            recall.apply(pose);
        }
    }

    @WrapOperation(method = SUBMIT, at = @At(value = "INVOKE", target = ROTATE, ordinal = 1))
    private void epicfight$skipVanillaPitchWhileRecalling(PoseStack pose, Axis axis, float degrees,
                                                        Operation<Void> original, ThrownTridentRenderState state) {
        if (((FabricRenderState) state).getData(RECALL_POSE) == null) {
            original.call(pose, axis, degrees);
        }
    }
}
