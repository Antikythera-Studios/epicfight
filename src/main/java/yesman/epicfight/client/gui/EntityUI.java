package yesman.epicfight.client.gui;

import com.google.common.collect.Lists;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.client.camera.EpicFightCameraAPI;
import yesman.epicfight.client.renderer.EpicFightRenderTypes;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.EpicFight;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import javax.annotation.Nullable;
import java.util.List;

public abstract class EntityUI {
	public static final List<EntityUI> ENTITY_UI_LIST = Lists.newArrayList();
	public static final TargetIndicator TARGET_INDICATOR = new TargetIndicator();
	public static final HealthBar HEALTH_BAR  = new HealthBar();
    public static final Identifier BATTLE_ICON = EpicFight.identifier("textures/gui/battle_icons.png");
	
	public EntityUI() {
		ENTITY_UI_LIST.add(this);
	}
	
	public static void setupPoseStack(PoseStack poseStack, LivingEntity entity, float uiX, float uiY, float uiZ, boolean lockRotation, float partialTick) {
        EpicFightCameraAPI cameraApi = EpicFightCameraAPI.getInstance();
		float xRot = -cameraApi.getCameraXRot();
		float yRot = -cameraApi.getCameraYRot() + 180.0F;
		poseStack.translate(uiX, uiY, uiZ);
		poseStack.rotate(Axis.YP.rotationDegrees(yRot));
		poseStack.rotate(Axis.XP.rotationDegrees(xRot));
	}
	
    public static void drawUIAsLevelModel(PoseStack pose, Identifier texture, SubmitNodeCollector collector,
                                           float minX, float minY, float maxX, float maxY,
                                           int minU, int minV, int maxU, int maxV, int uvSize) {
        float texel = 1.0F / uvSize;
        drawUIAsLevelModel(pose, texture, collector, minX, minY, maxX, maxY,
            minU * texel, minV * texel, maxU * texel, maxV * texel);
    }

    public static void drawUIAsLevelModel(PoseStack pose, Identifier texture, SubmitNodeCollector collector,
                                           float minX, float minY, float maxX, float maxY,
                                           float minU, float minV, float maxU, float maxV) {
        collector.submitCustomGeometry(pose, EpicFightRenderTypes.entityUITexture(texture), (frame, vertices) -> {
            vertices.addVertex(frame, minX, minY, 0).setUv(minU, maxV).setColor(0xffffffff);
            vertices.addVertex(frame, maxX, minY, 0).setUv(maxU, maxV).setColor(0xffffffff);
            vertices.addVertex(frame, maxX, maxY, 0).setUv(maxU, minV).setColor(0xffffffff);
            vertices.addVertex(frame, minX, maxY, 0).setUv(minU, minV).setColor(0xffffffff);
        });
    }

    public static void drawColoredQuadAsLevelModel(PoseStack pose, SubmitNodeCollector collector,
                                                    float minX, float minY, float maxX, float maxY, int color) {
        collector.submitCustomGeometry(pose, EpicFightRenderTypes.entityUIColor(), (frame, vertices) -> {
            vertices.addVertex(frame, minX, minY, 0).setColor(color);
            vertices.addVertex(frame, maxX, minY, 0).setColor(color);
            vertices.addVertex(frame, maxX, maxY, 0).setColor(color);
            vertices.addVertex(frame, minX, maxY, 0).setColor(color);
        });
    }

	public abstract boolean shouldDraw(LivingEntity entity, @Nullable LivingEntityPatch<?> entitypatch, LocalPlayerPatch playerpatch, float partialTick);
	
	public abstract void draw(LivingEntity entity, @Nullable LivingEntityPatch<?> entitypatch, LocalPlayerPatch playerpatch, PoseStack poseStack, SubmitNodeCollector collector, float partialTick);
}
