package yesman.epicfight.client.renderer.patched.layer;

import net.minecraft.client.model.monster.wither.WitherBossModel;
import net.minecraft.client.renderer.entity.layers.WitherArmorLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.mesh.WitherMesh;
import yesman.epicfight.client.renderer.EpicFightRenderTypes;
import yesman.epicfight.client.renderer.patched.entity.PWitherRenderer;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.boss.WitherPatch;

public class PatchedWitherArmorLayer extends ModelRenderLayer<WitherBoss, WitherPatch, WitherBossModel, WitherArmorLayer, WitherMesh> {
    private static final Identifier WITHER_ARMOR_LOCATION = Identifier.withDefaultNamespace("textures/entity/wither/wither_armor.png");

    public PatchedWitherArmorLayer() {
        super(Meshes.WITHER);
    }

    @Override
    protected boolean submitLayer(WitherBoss entity, WitherPatch patch, WitherArmorLayer original,
                                  RenderLivingPreEvent event, OpenMatrix4f[] poses) {
        if (!patch.isArmorActivated()) {
            return true;
        }
        WitherMesh model = this.mesh.get();
        if (model == null) {
            return false;
        }

        float partialTick = event.getPartialTick();
        float progress = entity.tickCount + partialTick;
        float shade = 0.5F * armorOpacity(patch, partialTick);
        var layer = EpicFightRenderTypes.makeTriangulated(RenderTypes.energySwirl(WITHER_ARMOR_LOCATION,
            Mth.cos(progress * 0.02F) * 3.0F % 1.0F, progress * 0.01F % 1.0F));
        var pose = event.getPoseStack();
        pose.pushPose();
        try {
            pose.translate(0, -0.1F, 0);
            pose.scale(1.05F, 1.05F, 1.05F);
            model.initialize();
            model.submit(pose, event.getCollector(), layer, event.getPackedLight(),
                shade, shade, shade, 1, OverlayTexture.NO_OVERLAY, patch.getArmature(), poses);
        } finally {
            pose.popPose();
        }
        return true;
    }

    private static float armorOpacity(WitherPatch patch, float partialTick) {
        int count = patch.getTransparency();
        if (count != 0) {
            return PWitherRenderer.transitionAlpha(count, partialTick);
        }
        var player = patch.getAnimator().getPlayerFor(null);
        if (player != null && player.getAnimation().get() == Animations.WITHER_SPELL_ARMOR.get()) {
            float elapsed = Mth.lerp(partialTick, player.getPrevElapsedTime(), player.getElapsedTime());
            return Math.clamp(elapsed / (Animations.WITHER_SPELL_ARMOR.get().getTotalTime() - 0.5F), 0, 1);
        }
        return patch.isGhost() ? 0 : 1;
    }
}
