package yesman.epicfight.api.client.model;
import yesman.epicfight.EpicFight;

import com.google.common.collect.Maps;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;
import yesman.epicfight.api.asset.JsonAssetLoader;
import yesman.epicfight.api.client.model.SkinnedMesh.SkinnedMeshPart;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.ParseUtil;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec4f;
import yesman.epicfight.client.renderer.EpicFightRenderTypes;
import yesman.epicfight.client.renderer.GpuSkinningPalette;
import yesman.epicfight.client.renderer.RenderLayerVariants;
import yesman.epicfight.main.EpicFightMod;
import yesman.epicfight.main.EpicFightSharedConstants;
import yesman.epicfight.mixin.client.SkinningBufferAccessor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class SkinnedMesh extends StaticMesh<SkinnedMeshPart> {
	protected final float[] weights;
	protected final int[] affectingJointCounts;
	protected final int[][] affectingWeightIndices;
	protected final int[][] affectingJointIndices;
	
	private final int maxJointCount;
    private final Map<List<VertexBuilder>, PartSkin> gpuParts = new IdentityHashMap<>();
	
	
	public SkinnedMesh(@Nullable Map<String, Number[]> arrayMap, @Nullable Map<MeshPartDefinition, List<VertexBuilder>> partBuilders, @Nullable SkinnedMesh parent, RenderProperties properties) {
		super(arrayMap, partBuilders, parent, properties);
		
		this.weights = parent == null ? ParseUtil.unwrapFloatWrapperArray(arrayMap.get("weights")) : parent.weights;
		this.affectingJointCounts = parent == null ? ParseUtil.unwrapIntWrapperArray(arrayMap.get("vcounts")) : parent.affectingJointCounts;
		
		if (parent != null) {
			this.affectingJointIndices = parent.affectingJointIndices;
			this.affectingWeightIndices = parent.affectingWeightIndices;
		} else {
			int[] vindices = ParseUtil.unwrapIntWrapperArray(arrayMap.get("vindices"));
			this.affectingJointIndices = new int[this.affectingJointCounts.length][];
			this.affectingWeightIndices = new int[this.affectingJointCounts.length][];
			int idx = 0;
			
			for (int i = 0; i < this.affectingJointCounts.length; i++) {
				int count = this.affectingJointCounts[i];
				int[] jointId = new int[count];
				int[] weights = new int[count];
				
				for (int j = 0; j < count; j++) {
					jointId[j] = vindices[idx * 2];
					weights[j] = vindices[idx * 2 + 1];
					idx++;
				}
				
				this.affectingJointIndices[i] = jointId;
				this.affectingWeightIndices[i] = weights;
			}
		}
		
		int maxJointId = 0;
		
		for (int[] i : this.affectingJointIndices) {
			for (int j : i) {
				if (maxJointId < j) {
					maxJointId = j;
				}
			}
		}
		
		this.maxJointCount = maxJointId;

    }



	@Override
	protected Map<String, SkinnedMeshPart> createModelPart(Map<MeshPartDefinition, List<VertexBuilder>> partBuilders) {
		Map<String, SkinnedMeshPart> parts = Maps.newHashMap();
		
		partBuilders.forEach((partDefinition, vertexBuilder) -> {
			parts.put(partDefinition.partName(), new SkinnedMeshPart(vertexBuilder, partDefinition.renderProperties(), partDefinition.getModelPartAnimationProvider()));
		});
		
		return parts;
	}
	
	@Override
	protected SkinnedMeshPart getOrLogException(Map<String, SkinnedMeshPart> parts, String name) {
		if (!parts.containsKey(name)) {
			if (EpicFightSharedConstants.IS_DEV_ENV) {
				EpicFight.LOGGER.debug("Cannot find the mesh part named " + name + " in " + this.getClass().getCanonicalName());
			}
			return null;
		}
		return parts.get(name);
	}
	
	@Override
	public void getVertexPosition(int positionIndex, Vector4f dest, @Nullable OpenMatrix4f[] poses) {
		if (poses == null || this.affectingJointCounts[positionIndex] == 0) {
			this.getVertexPosition(positionIndex, dest);
			return;
		}
		int index = positionIndex * 3;
		float x = this.positions[index];
		float y = this.positions[index + 1];
		float z = this.positions[index + 2];
		float resultX = 0, resultY = 0, resultZ = 0;
		for (int i = 0; i < this.affectingJointCounts[positionIndex]; i++) {
			OpenMatrix4f matrix = poses[this.affectingJointIndices[positionIndex][i]];
			float weight = this.weights[this.affectingWeightIndices[positionIndex][i]];
			resultX += (matrix.m00 * x + matrix.m10 * y + matrix.m20 * z + matrix.m30) * weight;
			resultY += (matrix.m01 * x + matrix.m11 * y + matrix.m21 * z + matrix.m31) * weight;
			resultZ += (matrix.m02 * x + matrix.m12 * y + matrix.m22 * z + matrix.m32) * weight;
		}
		dest.set(resultX, resultY, resultZ, 1.0F);
	}
	
	@Override
	public void getVertexNormal(int positionIndex, int normalIndex, Vector3f dest, @Nullable OpenMatrix4f[] poses) {
		if (poses == null || this.affectingJointCounts[positionIndex] == 0) {
			this.getVertexNormal(normalIndex, dest);
			return;
		}
		int index = normalIndex * 3;
		float x = this.normals[index];
		float y = this.normals[index + 1];
		float z = this.normals[index + 2];
		float resultX = 0, resultY = 0, resultZ = 0;
		for (int i = 0; i < this.affectingJointCounts[positionIndex]; i++) {
			OpenMatrix4f matrix = poses[this.affectingJointIndices[positionIndex][i]];
			float weight = this.weights[this.affectingWeightIndices[positionIndex][i]];
			resultX += (matrix.m00 * x + matrix.m10 * y + matrix.m20 * z) * weight;
			resultY += (matrix.m01 * x + matrix.m11 * y + matrix.m21 * z) * weight;
			resultZ += (matrix.m02 * x + matrix.m12 * y + matrix.m22 * z) * weight;
		}
		dest.set(resultX, resultY, resultZ);
	}
	
	/**
	 * Draws the model without applying animation
	 */
	@Override
	public void draw(PoseStack poseStack, VertexConsumer bufferbuilder, Mesh.DrawingFunction drawingFunction, int packedLight, float r, float g, float b, float a, int overlay) {
		for (SkinnedMeshPart part : this.parts.values()) {
			part.draw(poseStack, bufferbuilder, drawingFunction, packedLight, r, g, b, a, overlay);
		}
	}

	protected static final Vector4f POSITION = new Vector4f();
	protected static final Vector3f NORMAL = new Vector3f();
	
	/**
	 * Draws the model to vanilla buffer
	 */
	@Override
	public void drawPosed(PoseStack poseStack, VertexConsumer bufferbuilder, Mesh.DrawingFunction drawingFunction, int packedLight, float r, float g, float b, float a, int overlay, @Nullable Armature armature, OpenMatrix4f[] poses) {
		this.writeSkin(poseStack.last(), bufferbuilder, this.visibleParts(armature, poses),
			drawingFunction, packedLight, r, g, b, a, overlay);
	}

	public void submit(PoseStack poseStack, OrderedSubmitNodeCollector collector, RenderType layer, int packedLight,
		float r, float g, float b, float a, int overlay, @Nullable Armature armature, OpenMatrix4f[] poses) {
		this.submit(poseStack, collector, layer, Mesh.DrawingFunction.NEW_ENTITY, packedLight, r, g, b, a, overlay, armature, poses);
	}

    public void submit(PoseStack poseStack, OrderedSubmitNodeCollector collector, RenderType layer, int packedLight,
                       float r, float g, float b, float a, int overlay, @Nullable Armature armature, OpenMatrix4f[] poses,
                       @Nullable UvMapping uvMapping) {
        if (uvMapping == null) {
            this.submit(poseStack, collector, layer, packedLight, r, g, b, a, overlay, armature, poses);
            return;
        }
        var parts = this.visibleParts(armature, poses);
        if (!parts.isEmpty() && !this.submitGpu(poseStack, collector, layer, parts, uvMapping, packedLight, r, g, b, a, overlay)) {
            collector.submitCustomGeometry(poseStack, EpicFightRenderTypes.getTriangulated(layer), (pose, consumer) ->
                this.writeSkin(pose, uvMapping.wrap(consumer), parts, Mesh.DrawingFunction.NEW_ENTITY, packedLight,
                    r, g, b, a, overlay));
        }
    }

	public void submit(PoseStack poseStack, OrderedSubmitNodeCollector collector, RenderType layer, Mesh.DrawingFunction drawingFunction,
		int packedLight, float r, float g, float b, float a, int overlay, @Nullable Armature armature, OpenMatrix4f[] poses) {
		// A mesh and its armature can be reused before the collector emits vertices for this entity.
		List<PartPose> visibleParts = this.visibleParts(armature, poses);
		if (!visibleParts.isEmpty() && (drawingFunction != Mesh.DrawingFunction.NEW_ENTITY
                || !this.submitGpu(poseStack, collector, layer, visibleParts, null, packedLight, r, g, b, a, overlay))) {
			collector.submitCustomGeometry(poseStack, EpicFightRenderTypes.getTriangulated(layer), (pose, consumer) ->
				this.writeSkin(pose, consumer, visibleParts, drawingFunction, packedLight, r, g, b, a, overlay));
		}
	}

    private boolean submitGpu(PoseStack poseStack, OrderedSubmitNodeCollector collector, RenderType layer,
            List<PartPose> parts, @Nullable UvMapping uvMapping, int packedLight, float r, float g, float b, float a, int overlay) {
        if (!GpuSkinningPalette.available()) return false;
        RenderType skinned = RenderLayerVariants.skinned(layer);
        if (skinned == null) return false;

        var prepared = new ArrayList<GpuPart>(parts.size());
        int entries = 0;
        for (var part : parts) {
            var skin = this.gpuParts.computeIfAbsent(part.vertices(), this::buildPartSkin);
            prepared.add(new GpuPart(part, skin, entries));
            entries += skin.positions().length;
        }

        var pose = poseStack.last();
        int base = GpuSkinningPalette.stage(entries, buffer -> {
            var blend = new Matrix4f();
            var position = new Matrix4f();
            var jointNormals = new Matrix3f();
            var normal = new Matrix3f();
            for (var part : prepared) {
                for (int vertex : part.skin().positions()) {
                    part.pose().pose().writeTransform(buffer, pose, this.affectingJointIndices[vertex],
                        this.affectingWeightIndices[vertex], this.weights, blend, position, jointNormals, normal);
                }
            }
        });
        if (base < 0) return false;

        collector.submitCustomGeometry(poseStack, skinned, (unused, consumer) -> {
            var writable = (SkinningBufferAccessor) consumer;
            for (var part : prepared) {
                var vertices = part.pose().vertices();
                for (int i = 0; i < vertices.size(); i++) {
                    var vertex = vertices.get(i);
                    int position = vertex.position * 3, normal = vertex.normal * 3, uv = vertex.uv * 2;
                    float u = this.uvs[uv], v = this.uvs[uv + 1];
                    if (uvMapping != null) {
                        u = uvMapping.getU(u);
                        v = uvMapping.getV(v);
                    }
                    consumer.addVertex(this.positions[position], this.positions[position + 1], this.positions[position + 2])
                        .setColor(r, g, b, a).setUv(u, v).setOverlay(overlay).setLight(packedLight)
                        .setUv3(base + part.offset() + part.skin().entries()[i], 0);
                    long target = writable.epicfight$beginSkinningElement(6);
                    if (target == -1L) throw new IllegalStateException("Missing skinning normal attribute");
                    MemoryUtil.memPutFloat(target, this.normals[normal]);
                    MemoryUtil.memPutFloat(target + 4, this.normals[normal + 1]);
                    MemoryUtil.memPutFloat(target + 8, this.normals[normal + 2]);
                }
            }
        });
        return true;
    }

    private PartSkin buildPartSkin(List<VertexBuilder> vertices) {
        var profiles = new HashMap<IntList, Integer>();
        var positions = new IntArrayList();
        int[] palette = new int[vertices.size()];
        for (int i = 0; i < vertices.size(); i++) {
            int position = vertices.get(i).position;
            int[] joints = affectingJointIndices[position];
            int[] weights = affectingWeightIndices[position];
            var key = new IntArrayList(joints.length * 2);
            key.addElements(0, joints);
            key.addElements(joints.length, weights);
            palette[i] = profiles.computeIfAbsent(key, ignored -> {
                int index = positions.size();
                positions.add(position);
                return index;
            });
        }
        return new PartSkin(positions.toIntArray(), palette);
    }

    private record PartSkin(int[] positions, int[] entries) {}
    private record GpuPart(PartPose pose, PartSkin skin, int offset) {}

	private List<PartPose> visibleParts(@Nullable Armature armature, OpenMatrix4f[] poses) {
		Matrix4f[] boundPoses = new Matrix4f[poses.length];
		for (int index = 0; index < poses.length; index++) {
			OpenMatrix4f source = poses[index];
			if (armature != null) {
				source = new OpenMatrix4f(source).mulBack(armature.searchJointById(index).getToOrigin());
			}
			boundPoses[index] = toRenderMatrix(source);
		}
		SkinningPose basePose = new SkinningPose(boundPoses);

		List<PartPose> snapshots = new ArrayList<>(this.parts.size());
		for (SkinnedMeshPart part : this.parts.values()) {
			if (part.isHidden() || part.getVertices().isEmpty()) {
				continue;
			}
			OpenMatrix4f transform = part.getVanillaPartTransform();
			SkinningPose partPose = basePose;
			if (transform != null) {
				Matrix4f matrix = toRenderMatrix(transform);
				Matrix4f[] partJoints = new Matrix4f[boundPoses.length];
				for (int i = 0; i < boundPoses.length; i++) {
					partJoints[i] = new Matrix4f(boundPoses[i]).mul(matrix);
				}
				partPose = new SkinningPose(partJoints);
			}
			snapshots.add(new PartPose(part.getVertices(), partPose));
		}
		return snapshots;
	}

	private void writeSkin(PoseStack.Pose pose, VertexConsumer consumer, List<PartPose> parts,
		Mesh.DrawingFunction drawingFunction, int packedLight, float r, float g, float b, float a, int overlay) {
		Vector3f vertex = new Vector3f();
		Vector3f direction = new Vector3f();

		for (PartPose part : parts) {
			for (VertexBuilder vi : part.vertices()) {
				int position = vi.position * 3;
				vertex.set(this.positions[position], this.positions[position + 1], this.positions[position + 2]);
				this.getVertexNormal(vi.normal, direction);
				int[] joints = this.affectingJointIndices[vi.position];
				int[] blend = this.affectingWeightIndices[vi.position];
				part.pose().blend(vertex, direction, joints, blend, this.weights);
				pose.pose().transformPosition(vertex);
				pose.transformNormal(direction, direction);
				drawingFunction.draw(consumer, vertex.x, vertex.y, vertex.z, direction.x, direction.y, direction.z,
					packedLight, r, g, b, a, this.uvs[vi.uv * 2], this.uvs[vi.uv * 2 + 1], overlay);
			}
		}
	}

	private static Matrix4f toRenderMatrix(OpenMatrix4f value) {
		return new Matrix4f(value.m00, value.m01, value.m02, value.m03, value.m10, value.m11, value.m12, value.m13,
			value.m20, value.m21, value.m22, value.m23, value.m30, value.m31, value.m32, value.m33);
	}

	private record PartPose(List<VertexBuilder> vertices, SkinningPose pose) {}
	
	public int getMaxJointCount() {
		return this.maxJointCount;
	}
	
	public float[] weights() {
		return this.weights;
	}
	
	public int[] affectingJointCounts() {
		return this.affectingJointCounts;
	}
	
	public int[][] affectingWeightIndices() {
		return this.affectingWeightIndices;
	}
	
	public int[][] affectingJointIndices() {
		return this.affectingJointIndices;
	}
	
	public class SkinnedMeshPart extends MeshPart {

		public SkinnedMeshPart(List<VertexBuilder> animatedMeshPartList, @Nullable Mesh.RenderProperties renderProperties, @Nullable Supplier<OpenMatrix4f> vanillaPartTracer) {
			super(animatedMeshPartList, renderProperties, vanillaPartTracer);
		}
		
		@Override
		public void draw(PoseStack poseStack, VertexConsumer bufferBuilder, Mesh.DrawingFunction drawingFunction, int packedLight, float r, float g, float b, float a, int overlay) {
			if (this.isHidden()) {
				return;
			}
			
			Vector4f color = this.getColor(r, g, b, a);
			Matrix4f pose = poseStack.last().pose();
			Matrix3f normal = poseStack.last().normal();
			
			for (VertexBuilder vi : this.getVertices()) {
				getVertexPosition(vi.position, POSITION);
				getVertexNormal(vi.normal, NORMAL);
				POSITION.mul(pose);
				NORMAL.mul(normal);
				drawingFunction.draw(bufferBuilder, POSITION.x(), POSITION.y(), POSITION.z(), NORMAL.x(), NORMAL.y(), NORMAL.z(), packedLight, color.x, color.y, color.z, color.w, uvs[vi.uv * 2], uvs[vi.uv * 2 + 1], overlay);
			}
		}
	}
	
	/**
	 * Export this model as Json format
	 */
	public JsonObject toJsonObject() {
		JsonObject root = new JsonObject();
		JsonObject vertices = new JsonObject();
		float[] positions = this.positions.clone();
		float[] normals = this.normals.clone();
		
		for (int i = 0; i < positions.length / 3; i++) {
			int k = i * 3;
			Vec4f posVector = new Vec4f(positions[k], positions[k+1], positions[k+2], 1.0F);
			posVector.transform(JsonAssetLoader.MINECRAFT_TO_BLENDER_COORD);
			positions[k] = posVector.x;
			positions[k+1] = posVector.y;
			positions[k+2] = posVector.z;
		}
		
		for (int i = 0; i < normals.length / 3; i++) {
			int k = i * 3;
			Vec4f normVector = new Vec4f(normals[k], normals[k+1], normals[k+2], 0.0F);
			normVector.transform(JsonAssetLoader.MINECRAFT_TO_BLENDER_COORD);
			normals[k] = normVector.x;
			normals[k+1] = normVector.y;
			normals[k+2] = normVector.z;
		}
		
		IntList affectingJointAndWeightIndices = new IntArrayList();
		
		for (int i = 0; i < this.affectingJointCounts.length; i++) {
			for (int j = 0; j < this.affectingJointCounts[i]; j++) {
				affectingJointAndWeightIndices.add(this.affectingJointIndices[i][j]);
				affectingJointAndWeightIndices.add(this.affectingWeightIndices[i][j]);
			}
		}
		
		vertices.add("positions", ParseUtil.farrayToJsonObject(positions, 3));
		vertices.add("uvs", ParseUtil.farrayToJsonObject(this.uvs, 2));
		vertices.add("normals", ParseUtil.farrayToJsonObject(normals, 3));
		vertices.add("vcounts", ParseUtil.iarrayToJsonObject(this.affectingJointCounts, 1));
		vertices.add("weights", ParseUtil.farrayToJsonObject(this.weights, 1));
		vertices.add("vindices", ParseUtil.iarrayToJsonObject(affectingJointAndWeightIndices.toIntArray(), 1));
		
		if (!this.parts.isEmpty()) {
			JsonObject parts = new JsonObject();
			
			for (Map.Entry<String, SkinnedMeshPart> partEntry : this.parts.entrySet()) {
				IntList indicesArray = new IntArrayList();
				
				for (VertexBuilder vertexIndicator : partEntry.getValue().getVertices()) {
					indicesArray.add(vertexIndicator.position);
					indicesArray.add(vertexIndicator.uv);
					indicesArray.add(vertexIndicator.normal);
				}
				
				parts.add(partEntry.getKey(), ParseUtil.iarrayToJsonObject(indicesArray.toIntArray(), 3));
			}
			
			vertices.add("parts", parts);
		} else {
			int i = 0;
			int[] indices = new int[this.vertexCount * 3];
			
			for (SkinnedMeshPart part : this.parts.values()) {
				for (VertexBuilder vertexIndicator : part.getVertices()) {
					indices[i * 3] = vertexIndicator.position;
					indices[i * 3 + 1] = vertexIndicator.uv;
					indices[i * 3 + 2] = vertexIndicator.normal;
					i++;
				}
			}
			
			vertices.add("indices", ParseUtil.iarrayToJsonObject(indices, 3));
		}
		
		root.add("vertices", vertices);
		
		if (this.renderProperties != null) {
			JsonObject renderProperties = new JsonObject();
			renderProperties.addProperty("texture_path", this.renderProperties.customTexturePath().toString());
			renderProperties.addProperty("transparent", this.renderProperties.isTransparent());
			root.add("render_properties", renderProperties);
		}
		
		return root;
	}
}
