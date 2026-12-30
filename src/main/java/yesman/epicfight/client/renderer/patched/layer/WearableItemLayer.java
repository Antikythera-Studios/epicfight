package yesman.epicfight.client.renderer.patched.layer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.fabricmc.fabric.impl.client.rendering.ArmorRendererRegistryImpl;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.EquipmentClientInfo.LayerType;
import net.minecraft.client.resources.model.EquipmentAssetManager;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import yesman.epicfight.EpicFight;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.asset.JsonAssetLoader;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.render.AnimatedArmorTextureEvent;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.client.model.transformer.HumanoidModelBaker;
import yesman.epicfight.api.exception.AssetLoadingException;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.mesh.HumanoidMesh;
import yesman.epicfight.client.renderer.EpicFightRenderTypes;
import yesman.epicfight.mixin.client.HumanoidArmorLayerAccessor;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public class WearableItemLayer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends HumanoidModel<?>,
        AM extends HumanoidMesh> extends ModelRenderLayer<E, T, M, HumanoidArmorLayer<?, ?, ?>, AM> {
    private static final Map<Identifier, SkinnedMesh> ARMOR_MODELS = new HashMap<>();
    private static final EquipmentSlot[] ARMOR_SLOTS = {
        EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.HEAD
    };
    // Temporary material passes are consumed as descriptors without rendering this model.
    private static final Model<HumanoidRenderState> MATERIAL_MODEL =
        new Model<>(new ModelPart(List.of(), Map.of()), RenderTypes::armorCutoutNoCull) {};
    private static EquipmentAssetManager equipmentAssets;
    private final EquipmentLayerRenderer equipmentRenderer;
    private final boolean firstPerson;

    public WearableItemLayer(AssetAccessor<AM> mesh, boolean firstPerson, EquipmentAssetManager assets,
                             EquipmentLayerRenderer equipmentRenderer) {
        super(mesh);
        equipmentAssets = assets;
        this.equipmentRenderer = equipmentRenderer;
        this.firstPerson = firstPerson;
    }

    public static void clearModels() {
        ARMOR_MODELS.clear();
        HumanoidModelBaker.clearModels();
    }

    public static void putModel(Identifier id, SkinnedMesh mesh) {
        ARMOR_MODELS.put(id, mesh);
    }

    public static @Nullable SkinnedMesh getCachedModel(Item item) {
        Identifier id = BuiltInRegistries.ITEM.getKey(item);
        SkinnedMesh resource = ARMOR_MODELS.get(id);
        return resource == null ? HumanoidModelBaker.getCachedModel(id) : resource;
    }

    @Override
    protected boolean submitLayer(E entity, T patch, HumanoidArmorLayer<?, ?, ?> original,
                                  RenderLivingPreEvent event, OpenMatrix4f[] poses) {
        if (original == null || !(event.getState() instanceof HumanoidRenderState state)) {
            return false;
        }

        var armor = new ArrayList<ArmorPiece>(4);
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (this.firstPerson && slot != EquipmentSlot.CHEST) {
                continue;
            }
            ItemStack item = getEquipment(state, slot);
            if (!HumanoidArmorLayer.shouldRender(item, slot)) {
                continue;
            }
            SkinnedMesh model = this.getArmorMesh(entity, item, slot, original, state);
            if (model == null) {
                // Keep the original combined equipment layer for a mixed outfit.
                return false;
            }
            armor.add(new ArmorPiece(slot, item, model));
        }

        for (var piece : armor) {
            this.submitArmorPiece(entity, patch, event, state, original.getParentModel(), poses, piece);
        }
        return true;
    }

    private void submitArmorPiece(E entity, T patch, RenderLivingPreEvent event, HumanoidRenderState state,
                                  HumanoidModel<?> reference, OpenMatrix4f[] poses, ArmorPiece piece) {
        var item = piece.item();
        var model = piece.mesh();
        model.initialize();
        if (this.firstPerson) {
            model.getPartEntry().forEach(entry -> entry.getValue().setHidden(
                !isSleevePart(entry.getKey())));
        }

        var override = EpicFightClientEventHooks.Render.ANIMATED_ARMOR_TEXTURE.post(
            new AnimatedArmorTextureEvent(entity, item, piece.slot(), reference)).getResultLocation();
        var renderProperties = model.getRenderProperties();
        if (override == null && renderProperties != null) {
            override = renderProperties.customTexturePath();
        }
        boolean translucent = renderProperties != null && renderProperties.isTransparent();
        // Resolve layers, dye, trims and glint using the same equipment assets as the vanilla renderer.
        SubmitNodeStorage materialPasses = new SubmitNodeStorage();
        var equippable = item.get(DataComponents.EQUIPPABLE);
        this.equipmentRenderer.renderLayers(layerType(piece.slot(), state.isBaby), equippable.assetId().orElseThrow(),
            MATERIAL_MODEL, state, item, event.getPoseStack(), materialPasses, event.getPackedLight(), 0);
        Identifier texture = override;
        materialPasses.getSubmitsPerOrder().forEach((order, collection) ->
            collection.allPhases().forEach(phase -> phase.sortInto((node, ordered) -> {
                if (node instanceof ModelFeatureRenderer.Submit<?> pass) {
                    var originalLayer = pass.renderType();
                    var layer = originalLayer;
                    if (texture != null && pass.uvMapping() == null && originalLayer != RenderTypes.trimmedArmorGlint()) {
                        layer = translucent ? RenderTypes.entityTranslucent(texture)
                            : EpicFightRenderTypes.replaceTexture(texture, originalLayer);
                    }
                    int color = pass.tintedColor();
                    model.submit(event.getPoseStack(), event.getCollector().order(order), layer, pass.lightCoords(),
                        ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color), ARGB.alphaFloat(color),
                        pass.overlayCoords(), patch.getArmature(), poses, pass.uvMapping());
                }
            }))
        );
    }

    private @Nullable SkinnedMesh getArmorMesh(E entity, ItemStack item, EquipmentSlot slot,
                                                HumanoidArmorLayer<?, ?, ?> nativeLayer, HumanoidRenderState state) {
        var id = BuiltInRegistries.ITEM.getKey(item.getItem());
        if (!ARMOR_MODELS.containsKey(id)) {
            putModel(id, loadArmorResource(id));
        }

        var resource = ARMOR_MODELS.get(id);
        if (resource != null) {
            return resource;
        }
        if (ArmorRendererRegistryImpl.get(item.getItem()) != null) {
            // Let Fabric run a custom renderer when there is no corresponding skinned asset.
            return null;
        }
        if (id.getNamespace().equals("minecraft")) {
            var humanoid = this.mesh.get();
            if (humanoid != null) {
                return humanoid.getHumanoidArmorModel(slot).get();
            }
        }

        var armorModel = ((HumanoidArmorLayerAccessor)nativeLayer).epicfight$getArmorModel(state, slot);
        return HumanoidModelBaker.bakeArmor(entity, item, slot, armorModel);
    }

    private static @Nullable SkinnedMesh loadArmorResource(Identifier id) {
        var resources = Minecraft.getInstance().getResourceManager();
        var path = id.withPath("animmodels/armor/" + id.getPath() + ".json");
        if (resources.getResource(path).isEmpty()) {
            return null;
        }
        try {
            return new JsonAssetLoader(resources, path).loadSkinnedMesh(SkinnedMesh::new);
        } catch (AssetLoadingException error) {
            EpicFight.LOGGER.warn("Cannot load armor mesh {}", path, error);
            return null;
        }
    }

    private static boolean isSleevePart(String name) {
        return name.equals("leftArm") || name.startsWith("leftArm/")
            || name.equals("rightArm") || name.startsWith("rightArm/");
    }

    private static ItemStack getEquipment(HumanoidRenderState state, EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> state.headEquipment;
            case CHEST -> state.chestEquipment;
            case LEGS -> state.legsEquipment;
            case FEET -> state.feetEquipment;
            default -> ItemStack.EMPTY;
        };
    }

    private static LayerType layerType(EquipmentSlot slot, boolean baby) {
        if (baby) {
            return LayerType.HUMANOID_BABY;
        }
        return slot == EquipmentSlot.LEGS ? LayerType.HUMANOID_LEGGINGS : LayerType.HUMANOID;
    }

    public static @Nullable Identifier getArmorResource(Entity entity, ItemStack item, EquipmentSlot slot, @Nullable String type) {
        Equippable equippable = item.get(DataComponents.EQUIPPABLE);
        if (equipmentAssets == null || equippable == null || equippable.assetId().isEmpty()) {
            return null;
        }
        LayerType layer = layerType(slot, entity instanceof LivingEntity living && living.isBaby());
        var resolved = equipmentAssets.get(equippable.assetId().get()).getLayers(layer);
        return resolved.isEmpty() ? null : resolved.getFirst().getTextureLocation(layer);
    }

    private record ArmorPiece(EquipmentSlot slot, ItemStack item, SkinnedMesh mesh) {}
}
