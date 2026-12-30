package yesman.epicfight.client.renderer;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.joml.Vector2f;
import org.joml.Vector3f;
import yesman.epicfight.EpicFight;

/** Bakes the four authored Legacy meshes while retaining normal item-model transforms. */
public final class LegacyItemModels {
    private static final String LEGACY_PACK = EpicFight.identifier("epicfight_legacy").toString();
    private static final Map<String, String> MESH_NAMES = Map.of(
        "uchigatana", "uchigatana", "uchigatana_sheath", "uchigatana_sheath",
        "iron_greatsword", "greatsword", "glove", "glove"
    );

    private LegacyItemModels() {}

    public static void register() {
        PreparableModelLoadingPlugin.register(
            (state, executor) -> CompletableFuture.supplyAsync(() -> load(state.resourceManager()), executor),
            (meshes, context) -> context.modifyModelOnLoad().register((model, modelContext) -> {
                UnbakedGeometry mesh = meshes.get(modelContext.id());
                return mesh == null ? model : new MeshModel(model, mesh);
            })
        );
    }

    private static Map<Identifier, UnbakedGeometry> load(ResourceManager resources) {
        Map<Identifier, UnbakedGeometry> meshes = new HashMap<>();
        for (var entry : MESH_NAMES.entrySet()) {
            String path = "item/" + entry.getKey();
            Identifier obj = EpicFight.identifier("models/item/obj/" + entry.getValue() + ".obj");
            var meshFile = resources.getResource(obj);
            var modelFile = resources.getResource(EpicFight.identifier("models/" + path + ".json"));
            // Let a higher-priority pack replace the model without inheriting Legacy's geometry.
            if (meshFile.isEmpty() || modelFile.isEmpty()
                || !LEGACY_PACK.equals(meshFile.get().sourcePackId())
                || !LEGACY_PACK.equals(modelFile.get().sourcePackId())) {
                continue;
            }
            try (var reader = meshFile.get().openAsReader()) {
                meshes.put(EpicFight.identifier(path), new Mesh(readQuads(reader)));
            } catch (IOException | IllegalArgumentException | IndexOutOfBoundsException error) {
                EpicFight.LOGGER.warn("Using the flat model after failing to load Legacy mesh {}", obj, error);
            }
        }
        return Map.copyOf(meshes);
    }

    private static List<Face> readQuads(BufferedReader reader) throws IOException {
        List<Vector3f> positions = new ArrayList<>();
        List<Vector2f> texCoords = new ArrayList<>();
        List<Face> faces = new ArrayList<>();
        for (String line; (line = reader.readLine()) != null;) {
            String[] values = line.strip().split("\\s+");
            switch (values[0]) {
                case "v" -> positions.add(new Vector3f(Float.parseFloat(values[1]), Float.parseFloat(values[2]), Float.parseFloat(values[3])));
                case "vt" -> texCoords.add(new Vector2f(Float.parseFloat(values[1]), 1.0F - Float.parseFloat(values[2])));
                case "f" -> {
                    if (values.length != 5) throw new IOException("Expected a textured quad in the Legacy mesh");
                    faces.add(new Face(
                        vertex(values[1], positions, texCoords), vertex(values[2], positions, texCoords),
                        vertex(values[3], positions, texCoords), vertex(values[4], positions, texCoords)
                    ));
                }
                default -> {}
            }
        }
        if (faces.isEmpty()) throw new IOException("Legacy mesh has no faces");
        return List.copyOf(faces);
    }

    private static Vertex vertex(String value, List<Vector3f> positions, List<Vector2f> texCoords) {
        String[] indices = value.split("/");
        return new Vertex(positions.get(Integer.parseInt(indices[0]) - 1), texCoords.get(Integer.parseInt(indices[1]) - 1));
    }

    private record Vertex(Vector3f position, Vector2f uv) {
        Vector3f transform(ModelState state) {
            // OBJ coordinates are centered on the item's origin. Vanilla subtracts half a block when drawing.
            return state.transformation().getMatrix().transformPosition(new Vector3f(position)).add(.5F, .5F, .5F);
        }
    }

    private record Face(Vertex a, Vertex b, Vertex c, Vertex d) {}

    private record Mesh(List<Face> faces) implements UnbakedGeometry {
        @Override
        public QuadCollection bake(TextureSlots textures, ModelBaker baker, ModelState state, ModelDebugName name) {
            var material = baker.materials().resolveSlot(textures, "#surface", name);
            var sprite = material.sprite();
            var info = baker.interner().materialInfo(BakedQuad.MaterialInfo.of(material, sprite.transparency(), -1, null, 0));
            var result = new QuadCollection.Builder();
            for (Face face : faces) {
                Vector3f a = face.a.transform(state);
                Vector3f b = face.b.transform(state);
                Vector3f c = face.c.transform(state);
                Vector3f d = face.d.transform(state);
                Vector3f normal = new Vector3f(b).sub(a).cross(new Vector3f(c).sub(a));
                Direction direction = Direction.getApproximateNearest(normal.x(), normal.y(), normal.z());
                result.addUnculledFace(new BakedQuad(a, b, c, d,
                    UVPair.pack(sprite.getU(face.a.uv.x()), sprite.getV(face.a.uv.y())),
                    UVPair.pack(sprite.getU(face.b.uv.x()), sprite.getV(face.b.uv.y())),
                    UVPair.pack(sprite.getU(face.c.uv.x()), sprite.getV(face.c.uv.y())),
                    UVPair.pack(sprite.getU(face.d.uv.x()), sprite.getV(face.d.uv.y())),
                    direction, info));
            }
            return result.build();
        }
    }

    private record MeshModel(UnbakedModel model, UnbakedGeometry geometry) implements UnbakedModel {
        @Override public Boolean ambientOcclusion() { return model.ambientOcclusion(); }
        @Override public GuiLight guiLight() { return model.guiLight(); }
        @Override public ItemTransforms transforms() { return model.transforms(); }
        @Override public TextureSlots.Data textureSlots() { return model.textureSlots(); }
        @Override public Identifier parent() { return model.parent(); }
    }
}
