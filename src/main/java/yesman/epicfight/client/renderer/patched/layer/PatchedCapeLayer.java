package yesman.epicfight.client.renderer.patched.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.client.physics.cloth.ClothSimulator;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.QuaternionUtils;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.client.events.engine.RenderEngine;
import yesman.epicfight.client.online.EpicSkins;
import yesman.epicfight.client.world.capabilites.entitypatch.player.AbstractClientPlayerPatch;
import yesman.epicfight.config.ClientConfig;
import yesman.epicfight.gameasset.Armatures;

public class PatchedCapeLayer extends PatchedLayer<AbstractClientPlayer, AbstractClientPlayerPatch<AbstractClientPlayer>,
    PlayerModel, CapeLayer> {
    @Override
    protected boolean submitLayer(AbstractClientPlayer player, AbstractClientPlayerPatch<AbstractClientPlayer> patch,
                                  @Nullable CapeLayer original, RenderLivingPreEvent event, OpenMatrix4f[] poses) {
        if (original == null || !(event.getState() instanceof AvatarRenderState avatar)
            || avatar.isInvisible || !avatar.showCape || player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
            return false;
        }

        PoseStack pose = event.getPoseStack();
        if (!ClientConfig.enableCosmetics) {
            submitAttachedCape(original, event, avatar, poses);
            return true;
        }

        if (event.isGuiPreview()) return false;
        var skin = patch.isEpicSkinsLoaded() ? patch.getEpicSkinsInformation() : null;
        Identifier texture = skin == null ? EpicSkins.vanillaCape(player.getSkin()) : skin.capeTexture().get();
        var simulation = patch.getClothSimulator().getRunningObject(ClothSimulator.PLAYER_CLOAK);
        if (texture == null || simulation.isEmpty()) {
            if (EpicSkins.vanillaCape(player.getSkin()) == null) return false;
            submitAttachedCape(original, event, avatar, poses);
            return true;
        }

        float partialTick = event.getPartialTick();
        var cloth = simulation.get();
        cloth.tick(patch, frame -> {
            Vec3 position = player.getPosition(frame);
            float rotation = Mth.rotLerp(frame, patch.getYRotO(), patch.getYRot());
            return OpenMatrix4f.createTranslation((float) position.x, (float) position.y, (float) position.z)
                .rotateDeg(180 - rotation, Vec3f.Y_AXIS);
        }, partialTick, patch.getArmature(), poses);

        var local = new PoseStack();
        var renderer = RenderEngine.getInstance().getEntityRenderer(EntityTypes.PLAYER);
        renderer.mulPoseStack(local, patch.getArmature(), player, patch, partialTick);
        Matrix4f inverse = local.last().pose().invert(new Matrix4f());
        Vec3 origin = player.getPosition(partialTick);

        pose.pushPose();
        try {
            float scale = patch.getScale();
            pose.scale(scale, scale, scale);
            if (player.hasItemInSlot(EquipmentSlot.CHEST)) {
                OpenMatrix4f chest = poses[Armatures.BIPED.get().chest.getId()];
                pose.translate(chest.m30, chest.m31, chest.m32);
                pose.scale(1.17F, 1.17F, 1.17F);
                pose.translate(-chest.m30, -chest.m31, -chest.m32);
            }
            cloth.scaleFromPose(pose, poses);
            var modelPose = pose.last().copy();
            pose.mulPose(inverse);
            pose.translate(-inverse.m30() - origin.x, -inverse.m31() - origin.y, -inverse.m32() - origin.z);
            pose.last().normal().rotate(QuaternionUtils.YP.rotationDegrees(Mth.rotLerp(partialTick, patch.getYRotO(), patch.getYRot())));
            cloth.submitPosed(pose, modelPose, event.getCollector(), RenderTypes.entityCutout(texture),
                event.getPackedLight(), skin == null ? 1 : skin.r(), skin == null ? 1 : skin.g(),
                skin == null ? 1 : skin.b(), 1, OverlayTexture.NO_OVERLAY, patch.getArmature(), poses);
        } finally {
            pose.popPose();
        }
        return true;
    }

    private void submitAttachedCape(CapeLayer original, RenderLivingPreEvent event,
                                    AvatarRenderState avatar, OpenMatrix4f[] poses) {
        PoseStack pose = event.getPoseStack();
        OpenMatrix4f chest = poses[Armatures.BIPED.get().chest.getId()];
        pose.pushPose();
        try {
            MathUtils.mulStack(pose, new OpenMatrix4f().scale(new Vec3f(-1, -1, 1)).mulFront(chest));
            pose.translate(0, -0.4, -0.025);
            original.submit(pose, event.getCollector(), event.getPackedLight(), avatar, avatar.yRot, avatar.xRot);
        } finally {
            pose.popPose();
        }
    }
}
