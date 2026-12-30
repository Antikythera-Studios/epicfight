package yesman.epicfight.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemStack;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.animation.AnimationSubFileReader.PovSettings.RootTransformation;
import yesman.epicfight.api.client.event.types.render.RenderHandEvent;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.client.model.HumanoidEquipmentPose;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.events.engine.RenderEngine;
import yesman.epicfight.client.mesh.HumanoidMesh;
import yesman.epicfight.client.renderer.patched.entity.PatchedLivingEntityRenderer;
import yesman.epicfight.client.renderer.patched.item.HeldItemSubmission;
import yesman.epicfight.client.renderer.patched.layer.WearableItemLayer;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;

public class FirstPersonRenderer extends PatchedLivingEntityRenderer<LocalPlayer, LocalPlayerPatch, PlayerModel,
        LivingEntityRenderer<? super LocalPlayer, ?, ?>, HumanoidMesh> {
    public FirstPersonRenderer(EntityRendererProvider.Context context, EntityType<?> entityType) {
        super(context, entityType);
        this.addPatchedLayer(HumanoidArmorLayer.class, new WearableItemLayer<>(
            Meshes.BIPED, true, context.getEquipmentAssets(), context.getEquipmentRenderer()));
    }

    public boolean submit(LocalPlayerPatch patch, RenderHandEvent event) {
        LocalPlayer entity = event.getPlayer();
        HumanoidMesh mesh = this.getMeshProvider(patch).get();
        var armature = patch.getArmature();
        if (mesh == null || armature == null) {
            return false;
        }

        var pov = patch.getPovSettings();
        float partialTick = event.getPartialTick();
        Pose skeleton = pov == null ? patch.getAnimator().getPose(partialTick)
            : patch.getFirstPersonLayer().getEnabledPose(patch, true, partialTick);
        OpenMatrix4f[] poses = armature.getPoseAsTransformMatrix(skeleton, false);
        PoseStack stack = event.getPoseStack();
        stack.pushPose();
        try {
            this.applyPerspective(stack, patch, event);
            mesh.initialize();
            if (!entity.isInvisible()) {
                if (pov == null) {
                    mesh.getAllParts().forEach(part -> part.setHidden(true));
                    mesh.leftArm.setHidden(false);
                    mesh.rightArm.setHidden(false);
                    mesh.leftSleeve.setHidden(!event.getAvatar().showLeftSleeve);
                    mesh.rightSleeve.setHidden(!event.getAvatar().showRightSleeve);
                } else {
                    var visibility = pov.visibilities();
                    mesh.getPartEntry().forEach(entry -> entry.getValue().setHidden(
                        !visibility.getOrDefault(entry.getKey(), pov.visibilityOthers())));
                }
                var hidden = HumanoidEquipmentPose.skinCoverage(event.getAvatar());
                if (!hidden.isEmpty()) {
                    mesh.getPartEntry().forEach(entry -> {
                        if (hidden.contains(entry.getKey())) {
                            entry.getValue().setHidden(true);
                        }
                    });
                }
                var body = RenderTypes.entityCutout(event.getAvatar().skin.body().texturePath());
                mesh.submit(stack, event.getCollector(), body, event.getPackedLight(),
                    1, 1, 1, 1, OverlayTexture.NO_OVERLAY, armature, poses);
            }
            this.submitHeldItems(patch, event, poses);
            this.submitArmor(patch, event, poses);
        } finally {
            stack.popPose();
        }
        return true;
    }

    private void applyPerspective(PoseStack stack, LocalPlayerPatch patch, RenderHandEvent event) {
        LocalPlayer entity = event.getPlayer();
        float partialTick = event.getPartialTick();
        float eyeHeight = entity.getDimensions(net.minecraft.world.entity.Pose.STANDING).eyeHeight();
        var pov = patch.getPovSettings();
        var hands = event.getHands();
        stack.rotateDegrees(Axis.XP, (hands.viewXRot - hands.xBob) * .1F);
        stack.rotateDegrees(Axis.YP, (hands.viewYRot - hands.yBob) * .1F);
        if (pov == null) {
            float correction = entity.isVisuallySwimming() ? .25F : 0;
            if (entity.isFallFlying() && !entity.isVisuallySwimming()) {
                correction = 100;
            }
            stack.translate(0, -eyeHeight - .05F, correction);
            return;
        }
        if (patch.hasCameraAnimation()) {
            var layer = patch.getFirstPersonLayer();
            var animation = layer.animationPlayer;
            float time = Mth.lerp(partialTick, animation.getPrevElapsedTime(), animation.getElapsedTime());
            var track = animation.getAnimation().get().isLinkAnimation() ? layer.getLinkCameraTransform()
                : pov.cameraTransform();
            MathUtils.mulStack(stack, track.getInterpolatedTransform(time).toMatrix().invert());
        }
        if (pov.rootTransformation() == RootTransformation.WORLD) {
            float playerYaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
            float modelYaw = Mth.rotLerp(partialTick, patch.getYRotO(), patch.getYRot());
            stack.rotateDegrees(Axis.XP, Mth.rotLerp(partialTick, entity.xRotO, entity.getXRot()));
            stack.rotateDegrees(Axis.YP, playerYaw - modelYaw);
        }
        stack.translate(0, -eyeHeight, 0);
    }

    private void submitHeldItems(LocalPlayerPatch patch, RenderHandEvent event, OpenMatrix4f[] poses) {
        var hands = event.getHands();
        var selection = hands.handRenderSelection;
        if (selection.renderMainHand && patch.isMainhandItemValid()) {
            this.submitItem(patch, event, poses, InteractionHand.MAIN_HAND, hands.mainHandItem);
        }
        if (selection.renderOffHand && patch.isOffhandItemValid()) {
            this.submitItem(patch, event, poses, InteractionHand.OFF_HAND, hands.offHandItem);
        }
    }

    private void submitItem(LocalPlayerPatch patch, RenderHandEvent event, OpenMatrix4f[] poses, InteractionHand hand,
                            ItemStack item) {
        if (item.isEmpty() || !HeldItemSubmission.visibleInHand(patch.getOriginal(), hand, item)) {
            return;
        }
        var renderer = RenderEngine.getInstance().getItemRenderer(item);
        if (renderer != null) {
            renderer.renderItemInHand(item, patch, hand, poses, event.getCollector(), event.getPoseStack(),
                event.getPackedLight(), event.getPartialTick());
        }
    }

    private void submitArmor(LocalPlayerPatch patch, RenderHandEvent event, OpenMatrix4f[] poses) {
        var client = Minecraft.getInstance();
        var renderer = client.getEntityRenderDispatcher().getRenderer(event.getPlayer());
        if (renderer instanceof LivingEntityRenderer<?, ?, ?> living) {
            var armor = this.patchedLayers.get(HumanoidArmorLayer.class);
            var camera = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
            var source = new EntityRenderSource(event.getPlayer(), event.getPartialTick());
            var layerEvent = new RenderLivingPreEvent(source, renderer, event.getAvatar(),
                event.getPoseStack(), event.getCollector(), camera);
            HumanoidEquipmentPose.begin(event.getAvatar(), event.getPoseStack(), patch.getArmature(), poses, true);
            try {
                for (var layer : living.layers) {
                    if (layer instanceof HumanoidArmorLayer<?, ?, ?>) {
                        armor.submit(event.getPlayer(), patch, layer, layerEvent, poses);
                    } else {
                        HumanoidEquipmentPose.submitRegistered(layer, event.getAvatar(), event.getPoseStack(),
                            event.getCollector(), event.getPackedLight());
                    }
                }
            } finally {
                HumanoidEquipmentPose.end(event.getAvatar());
            }
        }
    }

    @Override
    public AssetAccessor<HumanoidMesh> getMeshProvider(LocalPlayerPatch patch) {
        return patch.getOriginal().getSkin().model() == PlayerModelType.SLIM ? Meshes.ALEX : Meshes.BIPED;
    }

    @Override
    public AssetAccessor<HumanoidMesh> getDefaultMesh() {
        return Meshes.BIPED;
    }
}
