package yesman.epicfight.compat.gecko26;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.GeoArmorRenderer;
import com.geckolib.renderer.GeoArmorRenderer.ArmorSegment;
import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import yesman.epicfight.api.client.model.Mesh;
import yesman.epicfight.api.client.model.MeshPartDefinition;
import yesman.epicfight.api.client.model.SingleGroupVertexBuilder;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.client.model.transformer.HumanoidModelBaker;
import yesman.epicfight.api.client.model.transformer.HumanoidModelTransformer;
import yesman.epicfight.api.client.model.transformer.VanillaModelTransformer;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.compat.ICompatModule;

public final class Gecko26Compat implements ICompatModule {
    @Override
    public void onInitialize() {}

    @Override
    public void onInitializeServer() {}

    @Override
    public void onInitializeClient() {
        HumanoidModelBaker.registerNewTransformer(new ArmorTransformer());
    }

    @Override
    public void onInitializeClientServer() {}

    private static final class ArmorTransformer extends HumanoidModelTransformer {
        @Override
        public SkinnedMesh transformArmorModel(HumanoidModel<?> model) {
            return null;
        }

        @Override
        @SuppressWarnings({"rawtypes", "unchecked"})
        public SkinnedMesh transformArmorModel(HumanoidModel<?> model, LivingEntity entity, ItemStack item,
                                               EquipmentSlot slot) {
            if (!(item.getItem() instanceof GeoItem geoItem)) {
                return null;
            }
            GeoArmorRenderer renderer = GeoRenderProvider.of(item).getGeoArmorRenderer(item, slot);
            if (renderer == null) {
                return null;
            }
            var data = new GeoArmorRenderer.RenderData(item, slot, entity, model);
            // GeckoLib adds its render-state interface to HumanoidRenderState at runtime.
            var initialState = renderer.createRenderState(item.getItem(), data);
            if (!(initialState instanceof GeoRenderState geckoState)) {
                return null;
            }
            var prepared = renderer.fillRenderState(geoItem, data, geckoState, 0);
            var state = (HumanoidRenderState) prepared;
            var geoModel = renderer.getGeoModel();
            var baked = geoModel.getBakedModel(geoModel.getModelResource(prepared));
            if (baked.isMissingno()) {
                return null;
            }

            var parts = new HashMap<String, ArmorPart>();
            java.util.List<ArmorSegment> segments = renderer.getSegmentsForSlot(state, slot);
            for (var segment : segments) {
                parts.put(renderer.getBoneNameForSegment(state, segment), new ArmorPart(partName(segment)));
            }
            var mesh = new Shape();
            var pose = new PoseStack();
            // The humanoid weighting thresholds are expressed in model pixels.
            pose.scale(16, 16, 16);
            for (var root : baked.topLevelBones()) {
                mesh.bake(pose, root, parts, null);
            }
            var texture = renderer.getTextureLocation(prepared);
            var material = texture == null ? null : renderer.getRenderType(state, texture);
            return SingleGroupVertexBuilder.loadVertexInformation(mesh.vertices, mesh.indices,
                new Mesh.RenderProperties(texture, null, material != null && material.sortOnUpload()));
        }
    }

    private static String partName(ArmorSegment segment) {
        return switch (segment) {
            case HEAD -> "head";
            case CHEST -> "body";
            case LEFT_ARM -> "leftArm";
            case RIGHT_ARM -> "rightArm";
            case LEFT_LEG -> "leftLeg";
            case RIGHT_LEG -> "rightLeg";
            case LEFT_FOOT -> "leftFoot";
            case RIGHT_FOOT -> "rightFoot";
        };
    }

    private static final class Shape {
        private final ArrayList<SingleGroupVertexBuilder> vertices = new ArrayList<>();
        private final Map<MeshPartDefinition, IntList> indices = new HashMap<>();
        private final HumanoidModelTransformer.PartTransformer.IndexCounter counter =
            new HumanoidModelTransformer.PartTransformer.IndexCounter();

        private void bake(PoseStack pose, GeoBone bone, Map<String, ArmorPart> parts, ArmorPart inherited) {
            var part = parts.getOrDefault(bone.name(), inherited);
            pose.pushPose();
            bone.translateToPivotPoint(pose);
            pose.rotate(new Quaternionf().rotationZYX(bone.baseRotZ(), bone.baseRotY(), bone.baseRotX()));
            bone.translateAwayFromPivotPoint(pose);
            if (part != null && bone instanceof CuboidGeoBone cuboids) {
                for (var cube : cuboids.cubes) {
                    bakeCube(pose, part, cube);
                }
            }
            for (var child : bone.children()) {
                bake(pose, child, parts, part);
            }
            pose.popPose();
        }

        private void bakeCube(PoseStack pose, ArmorPart part, GeoCube cube) {
            pose.pushPose();
            cube.translateToPivotPoint(pose);
            cube.rotate(pose);
            cube.translateAwayFromPivotPoint(pose);
            var faces = new ArrayList<ModelPart.Polygon>(6);
            for (GeoQuad quad : cube.quads()) {
                if (quad == null) continue;
                var points = quad.vertices();
                var polygon = new ModelPart.Vertex[points.length];
                for (int index = 0; index < points.length; index++) {
                    var point = points[index];
                    polygon[index] = new ModelPart.Vertex(point.posX(), point.posY(), point.posZ(), point.texU(), point.texV());
                }
                faces.add(new ModelPart.Polygon(polygon, quad.normalVec()));
            }
            VanillaModelTransformer.bakeArmorFaces(pose, part, faces.toArray(ModelPart.Polygon[]::new),
                this.vertices, this.indices, this.counter);
            pose.popPose();
        }
    }

    private record ArmorPart(String partName) implements MeshPartDefinition {
        @Override
        public Mesh.RenderProperties renderProperties() {
            return null;
        }

        @Override
        public Supplier<OpenMatrix4f> getModelPartAnimationProvider() {
            return () -> null;
        }
    }
}
