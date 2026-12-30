package yesman.epicfight.client.renderer.patched.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.client.renderer.EntityRenderSource;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/// Supplies a living preset to an entity whose normal renderer uses a custom state.
public class PresetRenderer extends PatchedLivingEntityRenderer<LivingEntity, LivingEntityPatch<LivingEntity>,
        EntityModel<?>, LivingEntityRenderer<LivingEntity, ?, ?>, SkinnedMesh> {
    private final LivingEntityRenderer<?, ?, ?> preset;
    private final AssetAccessor<SkinnedMesh> mesh;

    public PresetRenderer(EntityRendererProvider.Context context, EntityType<?> entityType,
                          LivingEntityRenderer<?, ?, ?> preset, AssetAccessor<SkinnedMesh> mesh) {
        super(context, entityType);
        this.preset = preset;
        this.mesh = mesh;
    }

    public boolean submitPreset(EntityRenderSource source, LivingEntityPatch<LivingEntity> patch,
                                EntityRenderState original, PoseStack pose, SubmitNodeCollector collector,
                                CameraRenderState camera) {
        LivingEntity entity = source.entity();
        LivingEntityRenderState state = this.preset.createRenderState();
        float partialTick = source.partialTick();
        state.entityType = original.entityType;
        state.x = original.x;
        state.y = original.y;
        state.z = original.z;
        state.ageInTicks = original.ageInTicks;
        state.boundingBoxWidth = original.boundingBoxWidth;
        state.boundingBoxHeight = original.boundingBoxHeight;
        state.eyeHeight = original.eyeHeight;
        state.distanceToCameraSq = original.distanceToCameraSq;
        state.lightCoords = original.lightCoords;
        state.outlineColor = original.outlineColor;
        state.isInvisible = original.isInvisible;
        state.isInvisibleToPlayer = Minecraft.getInstance().player != null
            && entity.isInvisibleTo(Minecraft.getInstance().player);
        state.bodyRot = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        state.yRot = Mth.wrapDegrees(entity.getViewYRot(partialTick) - state.bodyRot);
        state.xRot = entity.getViewXRot(partialTick);
        state.walkAnimationPos = entity.walkAnimation.position(partialTick);
        state.walkAnimationSpeed = entity.walkAnimation.speed(partialTick);
        state.deathTime = entity.deathTime > 0 ? entity.deathTime + partialTick : 0;
        state.scale = entity.getScale();
        state.ageScale = entity.getAgeScale();
        state.isBaby = entity.isBaby();
        state.isFullyFrozen = entity.isFullyFrozen();
        state.isInWater = entity.isInWater();
        state.isAutoSpinAttack = entity.isAutoSpinAttack();
        state.hasRedOverlay = entity.hurtTime > 0 || entity.deathTime > 0;
        state.pose = entity.getPose();
        state.bedOrientation = entity.getBedOrientation();

        var event = new RenderLivingPreEvent(source, this.preset, state, pose, collector, camera);
        this.submitLiving(entity, patch, event, false);
        return event.hasReplacedModel();
    }

    @Override
    public AssetAccessor<SkinnedMesh> getDefaultMesh() {
        return this.mesh;
    }
}
