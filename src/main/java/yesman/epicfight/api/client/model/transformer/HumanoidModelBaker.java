package yesman.epicfight.api.client.model.transformer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import net.minecraft.SharedConstants;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.util.InclusiveRange;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.EpicFight;
import yesman.epicfight.api.client.model.SkinnedMesh;

public final class HumanoidModelBaker {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<HumanoidModel<?>, Map<Identifier, SkinnedMesh>> BAKED_MODELS = new IdentityHashMap<>();
    private static final Map<Identifier, SkinnedMesh> EXPORT_MODELS = new LinkedHashMap<>();
    private static final List<HumanoidModelTransformer> MODEL_TRANSFORMERS = new ArrayList<>();
    public static final HumanoidModelTransformer VANILLA_TRANSFORMER = new VanillaModelTransformer();

    private HumanoidModelBaker() {}

    public static void registerNewTransformer(HumanoidModelTransformer transformer) {
        MODEL_TRANSFORMERS.add(transformer);
    }

    public static @Nullable SkinnedMesh getCachedModel(Identifier itemId) {
        return EXPORT_MODELS.get(itemId);
    }

    public static @Nullable SkinnedMesh bakeArmor(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> model) {
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        Map<Identifier, SkinnedMesh> variants = BAKED_MODELS.computeIfAbsent(model, unused -> new HashMap<>());
        if (!variants.containsKey(id)) {
            SkinnedMesh baked = transform(entity, stack, slot, model, id);
            variants.put(id, baked);
            if (baked != null && !entity.isBaby()) {
                EXPORT_MODELS.putIfAbsent(id, baked);
            }
        }
        return variants.get(id);
    }

    private static @Nullable SkinnedMesh transform(LivingEntity entity, ItemStack stack, EquipmentSlot slot,
                                                   HumanoidModel<?> model, Identifier id) {
        for (var transformer : MODEL_TRANSFORMERS) {
            try {
                var mesh = transformer.transformArmorModel(model, entity, stack, slot);
                if (mesh != null && !mesh.getAllParts().isEmpty()) {
                    return mesh;
                }
            } catch (RuntimeException error) {
                EpicFight.LOGGER.warn("Cannot transform armor model {} with {}", id, transformer.getClass().getSimpleName(), error);
            }
        }
        try {
            var mesh = VANILLA_TRANSFORMER.transformArmorModel(model);
            return mesh.getAllParts().isEmpty() ? null : mesh;
        } catch (RuntimeException error) {
            EpicFight.LOGGER.warn("Cannot bake humanoid armor model {}", id, error);
            return null;
        }
    }

    public static void clearModels() {
        BAKED_MODELS.clear();
        EXPORT_MODELS.clear();
    }

    public static void exportModels(File resourcePackDirectory) throws IOException {
        Path path = resourcePackDirectory.toPath().resolve("epicfight_custom_armors.zip");
        try (var out = new ZipOutputStream(Files.newOutputStream(path))) {
            for (var entry : EXPORT_MODELS.entrySet()) {
                Identifier id = entry.getKey();
                String name = "assets/" + id.getNamespace() + "/animmodels/armor/" + id.getPath() + ".json";
                writeJson(out, name, entry.getValue().toJsonObject());
            }

            var format = SharedConstants.getCurrentVersion().packVersion(PackType.CLIENT_RESOURCES);
            var metadata = new PackMetadataSection(Component.literal("Epic Fight custom armor models"), new InclusiveRange<>(format));
            var pack = new JsonObject();
            var type = PackMetadataSection.CLIENT_TYPE;
            pack.add(type.name(), type.codec().encodeStart(JsonOps.INSTANCE, metadata).getOrThrow());
            writeJson(out, "pack.mcmeta", pack);
        }
    }

    private static void writeJson(ZipOutputStream out, String path, JsonObject json) throws IOException {
        out.putNextEntry(new ZipEntry(path));
        out.write(GSON.toJson(json).getBytes(StandardCharsets.UTF_8));
        out.closeEntry();
    }
}
