package yesman.epicfight.client.renderer.patched.entity;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.datafixers.util.Pair;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelType;
import yesman.epicfight.EpicFight;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.client.model.HumanoidEquipmentPose;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.client.renderer.LayerRenderer;
import yesman.epicfight.client.renderer.patched.layer.LayerUtil;
import yesman.epicfight.client.renderer.patched.layer.PatchedLayer;
import yesman.epicfight.client.renderer.patched.layer.RenderOriginalModelLayer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public abstract class PatchedLivingEntityRenderer<E extends LivingEntity, T extends LivingEntityPatch<E>,
        M extends EntityModel<?>, R extends LivingEntityRenderer<? super E, ?, ?>, AM extends SkinnedMesh>
        extends PatchedEntityRenderer<E, T, R, AM> implements LayerRenderer<E, T, M> {
    private static final Gson GSON = new Gson();
    protected final Map<Class<?>, PatchedLayer<E, T, M, ? extends RenderLayer<?, ?>>> patchedLayers = new HashMap<>();
    protected final List<PatchedLayer<E, T, M, ? extends RenderLayer<?, ?>>> customLayers = new ArrayList<>();

    protected PatchedLivingEntityRenderer(EntityRendererProvider.Context context, EntityType<?> entityType) {
        var type = EntityType.getKey(entityType);
        var converter = FileToIdConverter.json("animated_layers/" + type.getPath());
        var layers = new ArrayList<Pair<net.minecraft.resources.Identifier, JsonElement>>();
        for (Map.Entry<net.minecraft.resources.Identifier, Resource> entry :
                converter.listMatchingResources(context.getResourceManager()).entrySet()) {
            try (Reader reader = entry.getValue().openAsReader()) {
                layers.add(Pair.of(entry.getKey(), GSON.fromJson(reader, JsonElement.class)));
            } catch (IOException | JsonParseException exception) {
                EpicFight.LOGGER.error("Failed to parse layer file {} for {}", entry.getKey(), type, exception);
            }
        }
        LayerUtil.addLayer(this, entityType, layers);
    }

    public PatchedLivingEntityRenderer<E, T, M, R, AM> initLayerLast(EntityRendererProvider.Context context, EntityType<?> entityType) {
        var dispatcher = context.getEntityRenderDispatcher();
        EntityRenderer<?, ?> renderer = entityType == EntityTypes.PLAYER
            ? dispatcher.playerRenderers.get(PlayerModelType.WIDE) : dispatcher.renderers.get(entityType);
        if (renderer instanceof LivingEntityRenderer<?, ?, ?> living) {
            for (RenderLayer<?, ?> layer : living.layers) {
                Class<?> layerClass = layerClass(layer);
                if (!this.patchedLayers.containsKey(layerClass)) {
                    this.addPatchedLayer(layerClass, new RenderOriginalModelLayer<>("Root",
                        new Vec3f(0, this.getDefaultLayerHeightCorrection(), 0), new Vec3f(0, 0, 0)));
                }
            }
        }
        return this;
    }

    @Override
    protected void submitLayers(E entity, T patch, RenderLivingPreEvent event, OpenMatrix4f[] poses) {
        if (event.getRenderer() instanceof LivingEntityRenderer<?, ?, ?> living) {
            for (RenderLayer<?, ?> layer : living.layers) {
                if (event.getState() instanceof AvatarRenderState avatar
                    && HumanoidEquipmentPose.submitRegistered(layer, avatar, event.getPoseStack(),
                        event.getCollector(), event.getPackedLight())) {
                    event.replaceLayer(layer);
                    continue;
                }
                var patched = this.patchedLayers.get(layerClass(layer));
                if (patched != null && patched.submit(entity, patch, layer, event, poses)) {
                    event.replaceLayer(layer);
                }
            }
        }
        this.customLayers.forEach(layer -> layer.submit(entity, patch, null, event, poses));
    }

    private static Class<?> layerClass(RenderLayer<?, ?> layer) {
        Class<?> type = layer.getClass();
        return type.isAnonymousClass() ? type.getSuperclass() : type;
    }

    @Override
    public void mulPoseStack(PoseStack pose, Armature armature, E entity, T patch, float partialTick) {
        super.mulPoseStack(pose, armature, entity, patch, partialTick);
        if (entity.isCrouching()) {
            pose.translate(0, .15F, 0);
        }
    }

    @Override
    public void addPatchedLayer(Class<?> vanilla, PatchedLayer<E, T, M, ? extends RenderLayer<?, ?>> patched) {
        this.patchedLayers.putIfAbsent(vanilla, patched);
    }

    public void addPatchedLayerAlways(Class<?> vanilla, PatchedLayer<E, T, M, ? extends RenderLayer<?, ?>> patched) {
        this.patchedLayers.put(vanilla, patched);
    }

    @Override
    public void addCustomLayer(PatchedLayer<E, T, M, ? extends RenderLayer<?, ?>> patched) {
        this.customLayers.add(patched);
    }

    protected float getDefaultLayerHeightCorrection() {
        return 1.15F;
    }
}
