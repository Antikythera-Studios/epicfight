package yesman.epicfight.api.client.model.rebake;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.common.collect.Maps;

import yesman.epicfight.api.client.model.MeshPart;
import yesman.epicfight.api.client.model.MeshPartDefinition;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.client.model.VertexBuilder;
import yesman.epicfight.api.client.model.rebake.JointNames.Region;

public class RebakedMesh extends SkinnedMesh {
	/// A render type the whole piece was drawn with, and the color and light it was given.
	public record Pass(net.minecraft.client.renderer.RenderType renderType, float red, float green, float blue, float alpha, boolean fullBright) {
	}

	private final Map<String, Region> regions = Maps.newHashMap();
	private final Map<String, net.minecraft.resources.ResourceLocation> textures = Maps.newLinkedHashMap();
	private final Map<String, net.minecraft.client.renderer.RenderType> renderTypes = Maps.newLinkedHashMap();

	@Nullable
	private SurfaceBinding binding;
	private final java.util.List<LiveSource> liveSources = com.google.common.collect.Lists.newArrayList();
	private String provenance = "unknown";

	@Nullable
	private float[] tints;
	private boolean coloursObserved;
	private java.util.List<Pass> extraPasses = com.google.common.collect.Lists.newArrayList();
	private boolean directGlint;
	private boolean drawingTrim;
	private java.util.Set<String> untrimmed = java.util.Set.of();
	@Nullable
	private LiveMotion liveMotion;
	private long lastDrawnAt = System.currentTimeMillis();

	public RebakedMesh(Map<String, Number[]> arrayMap, Map<MeshPartDefinition, List<VertexBuilder>> partBuilders, @Nullable SkinnedMesh parent, RenderProperties properties) {
		super(arrayMap, partBuilders, parent, properties);
	}

	long lastDrawnAt() {
		return this.lastDrawnAt;
	}

	void setVertexTints(float[] tints) {
		this.tints = tints;
	}

	public boolean hasVertexTints() {
		return this.tints != null;
	}

	public boolean coloursObserved() {
		return this.coloursObserved;
	}

	void setColoursObserved(boolean observed) {
		this.coloursObserved = observed;
	}

	void setBinding(@Nullable SurfaceBinding binding) {
		this.binding = binding;
	}

	@Nullable
	public SurfaceBinding binding() {
		return this.binding;
	}

	@Override
	public void drawPosed(com.mojang.blaze3d.vertex.PoseStack poseStack, com.mojang.blaze3d.vertex.VertexConsumer buffer,
			yesman.epicfight.api.client.model.Mesh.DrawingFunction drawingFunction, int packedLight,
			float red, float green, float blue, float alpha, int overlay,
			@Nullable yesman.epicfight.api.model.Armature armature, yesman.epicfight.api.utils.math.OpenMatrix4f[] poses) {
		float[] corners = this.binding == null ? null : BodyDeformation.deformedCorners();
		float[] tints = this.drawingTrim ? null : this.tints;

		if (corners == null && tints == null) {
			super.drawPosed(poseStack, buffer, drawingFunction, packedLight, red, green, blue, alpha, overlay, armature, poses);

			return;
		}

		org.joml.Matrix4f pose = poseStack.last().pose();
		org.joml.Matrix3f normalMatrix = poseStack.last().normal();
		float[] point = new float[3];
		float[] normal = new float[3];
		org.joml.Vector4f position = new org.joml.Vector4f();
		org.joml.Vector3f direction = new org.joml.Vector3f();

		boolean posesReady = false;
		yesman.epicfight.api.utils.math.OpenMatrix4f readyFor = null;

		for (Map.Entry<String, ? extends MeshPart> entry : this.getPartEntry()) {
			MeshPart part = entry.getValue();

			if (part.isHidden()) {
				continue;
			}

			yesman.epicfight.api.utils.math.OpenMatrix4f transform = part.getVanillaPartTransform();
			posesReady &= transform == readyFor;
			readyFor = transform;

			for (yesman.epicfight.api.client.model.VertexBuilder vertex : part.getVertices()) {
				if (corners != null && this.binding != null && this.binding.evaluate(vertex.position, corners, point, normal)) {
					position.set(point[0], point[1], point[2], 1.0F);
					direction.set(normal[0], normal[1], normal[2]);
				} else {
					if (!posesReady) {
						prepareJointMatrices(armature, poses, transform);
						posesReady = true;
					}

					this.getVertexPosition(vertex.position, position, yesman.epicfight.client.renderer.shader.compute.ComputeShaderSetup.TOTAL_POSES);
					this.getVertexNormal(vertex.position, vertex.normal, direction, yesman.epicfight.client.renderer.shader.compute.ComputeShaderSetup.TOTAL_NORMALS);
				}

				position.mul(pose);
				direction.mul(normalMatrix);

				float vr = red;
				float vg = green;
				float vb = blue;

				float va = alpha;
				int vertexLight = packedLight;

				if (tints != null && vertex.position * 5 + 4 < tints.length) {
					vr *= tints[vertex.position * 5];
					vg *= tints[vertex.position * 5 + 1];
					vb *= tints[vertex.position * 5 + 2];

					va *= tints[vertex.position * 5 + 3];

					if (tints[vertex.position * 5 + 4] > 0.5F) {
						vertexLight = net.minecraft.client.renderer.LightTexture.FULL_BRIGHT;
					}
				}

				drawingFunction.draw(buffer, position.x(), position.y(), position.z(), direction.x(), direction.y(), direction.z(),
					vertexLight, vr, vg, vb, va, this.uvs[vertex.uv * 2], this.uvs[vertex.uv * 2 + 1], overlay);
			}
		}
	}

	private static void prepareJointMatrices(@Nullable yesman.epicfight.api.model.Armature armature, yesman.epicfight.api.utils.math.OpenMatrix4f[] poses,
			@Nullable yesman.epicfight.api.utils.math.OpenMatrix4f transform) {
		for (int i = 0; i < poses.length; i++) {
			yesman.epicfight.client.renderer.shader.compute.ComputeShaderSetup.TOTAL_POSES[i].load(poses[i]);

			if (armature != null) {
				yesman.epicfight.client.renderer.shader.compute.ComputeShaderSetup.TOTAL_POSES[i].mulBack(armature.searchJointById(i).getToOrigin());
			}

			if (transform != null) {
				yesman.epicfight.client.renderer.shader.compute.ComputeShaderSetup.TOTAL_POSES[i].mulBack(transform);
			}

			yesman.epicfight.client.renderer.shader.compute.ComputeShaderSetup.TOTAL_NORMALS[i] = yesman.epicfight.client.renderer.shader.compute.ComputeShaderSetup.TOTAL_POSES[i].removeTranslation();
		}
	}

	@Override
	public void draw(com.mojang.blaze3d.vertex.PoseStack poseStack, net.minecraft.client.renderer.MultiBufferSource bufferSources,
			net.minecraft.client.renderer.RenderType renderType, yesman.epicfight.api.client.model.Mesh.DrawingFunction drawingFunction,
			int packedLight, float red, float green, float blue, float alpha, int overlay,
			@Nullable yesman.epicfight.api.model.Armature armature, yesman.epicfight.api.utils.math.OpenMatrix4f[] poses) {
		this.lastDrawnAt = System.currentTimeMillis();

		if (this.tints != null || (this.binding != null && BodyDeformation.deformedCorners() != null)) {
			this.drawPosed(poseStack, bufferSources.getBuffer(yesman.epicfight.client.renderer.EpicFightRenderTypes.getTriangulated(renderType)),
				drawingFunction, packedLight, red, green, blue, alpha, overlay, armature, poses);

			return;
		}

		super.draw(poseStack, bufferSources, renderType, drawingFunction, packedLight, red, green, blue, alpha, overlay, armature, poses);
	}

	void addLiveSources(java.util.List<LiveSource> sources) {
		this.liveSources.addAll(sources);
	}

	void setLiveMotion(@Nullable LiveMotion liveMotion) {
		this.liveMotion = liveMotion;
	}

	@Nullable
	LiveMotion liveMotion() {
		return this.liveMotion;
	}

	public void bindAnimationSource(net.minecraft.client.model.HumanoidModel<?> model) {
		for (LiveSource source : this.liveSources) {
			source.bindFrom(model);
		}
	}

	void putTexture(String partName, net.minecraft.resources.ResourceLocation texture) {
		this.textures.put(partName, texture);
	}

	void putRenderType(String partName, net.minecraft.client.renderer.RenderType renderType) {
		this.renderTypes.put(partName, renderType);
	}

	public java.util.List<net.minecraft.client.renderer.RenderType> capturedPasses() {
		java.util.List<net.minecraft.client.renderer.RenderType> distinct = com.google.common.collect.Lists.newArrayList();

		for (net.minecraft.client.renderer.RenderType type : this.renderTypes.values()) {
			if (!distinct.contains(type)) {
				distinct.add(type);
			}
		}

		return distinct;
	}

	public boolean hasCapturedPasses() {
		return !this.renderTypes.isEmpty();
	}

	/// Whether the renderer of the item was seen drawing, so the piece can be drawn the same way.
	public boolean hasRecordedPasses() {
		return this.hasCapturedPasses() || !this.extraPasses.isEmpty();
	}

	public boolean hasDirectGlint() {
		return this.directGlint;
	}

	void setDirectGlint(boolean directGlint) {
		this.directGlint = directGlint;
	}

	public java.util.List<net.minecraft.client.renderer.RenderType> extraPasses() {
		return this.extraPasses.stream().map(Pass::renderType).toList();
	}

	/// The same passes with the color and light they were recorded with.
	public java.util.List<Pass> recordedPasses() {
		return this.extraPasses;
	}

	void setExtraPasses(java.util.List<Pass> passes) {
		this.extraPasses = passes;
	}

	public boolean hasUnrecordedParts() {
		for (Map.Entry<String, ? extends MeshPart> entry : this.getPartEntry()) {
			if (this.renderTypes.get(entry.getKey()) == null) {
				return true;
			}
		}

		return false;
	}

	public boolean[] restrictToUnrecorded() {
		java.util.List<Boolean> saved = com.google.common.collect.Lists.newArrayList();

		for (Map.Entry<String, ? extends MeshPart> entry : this.getPartEntry()) {
			MeshPart part = entry.getValue();
			saved.add(part.isHidden());

			if (this.renderTypes.get(entry.getKey()) != null) {
				part.setHidden(true);
			}
		}

		boolean[] flags = new boolean[saved.size()];

		for (int i = 0; i < flags.length; i++) {
			flags[i] = saved.get(i);
		}

		return flags;
	}

	void setUntrimmed(java.util.Set<String> untrimmed) {
		this.untrimmed = untrimmed;
	}

	/// Hides the pieces that the armor's own renderer draws without a trim, and keeps the dye off the trim.
	public boolean[] beginTrim() {
		this.drawingTrim = true;
		boolean[] saved = new boolean[this.getPartEntry().size()];
		int i = 0;

		for (Map.Entry<String, ? extends MeshPart> entry : this.getPartEntry()) {
			MeshPart part = entry.getValue();
			saved[i++] = part.isHidden();

			if (this.untrimmed.contains(entry.getKey())) {
				part.setHidden(true);
			}
		}

		return saved;
	}

	public void endTrim(boolean[] saved) {
		this.drawingTrim = false;
		this.restoreVisibility(saved);
	}

	public boolean[] restrictToPass(net.minecraft.client.renderer.RenderType pass) {
		java.util.List<Boolean> saved = com.google.common.collect.Lists.newArrayList();

		for (Map.Entry<String, ? extends MeshPart> entry : this.getPartEntry()) {
			MeshPart part = entry.getValue();
			saved.add(part.isHidden());

			if (!pass.equals(this.renderTypes.get(entry.getKey()))) {
				part.setHidden(true);
			}
		}

		boolean[] flags = new boolean[saved.size()];

		for (int i = 0; i < flags.length; i++) {
			flags[i] = saved.get(i);
		}

		return flags;
	}

	public boolean hasCapturedTextures() {
		return !this.textures.isEmpty();
	}

	public java.util.List<net.minecraft.resources.ResourceLocation> capturedTextures() {
		java.util.List<net.minecraft.resources.ResourceLocation> distinct = com.google.common.collect.Lists.newArrayList();

		for (net.minecraft.resources.ResourceLocation texture : this.textures.values()) {
			if (!distinct.contains(texture)) {
				distinct.add(texture);
			}
		}

		return distinct;
	}

	public boolean[] restrictToTexture(net.minecraft.resources.ResourceLocation texture) {
		java.util.List<Boolean> saved = com.google.common.collect.Lists.newArrayList();

		for (Map.Entry<String, ? extends MeshPart> entry : this.getPartEntry()) {
			MeshPart part = entry.getValue();
			saved.add(part.isHidden());

			if (!texture.equals(this.textures.get(entry.getKey()))) {
				part.setHidden(true);
			}
		}

		boolean[] flags = new boolean[saved.size()];

		for (int i = 0; i < flags.length; i++) {
			flags[i] = saved.get(i);
		}

		return flags;
	}

	public void restoreVisibility(boolean[] saved) {
		int i = 0;

		for (Map.Entry<String, ? extends MeshPart> entry : this.getPartEntry()) {
			if (i >= saved.length) {
				return;
			}

			entry.getValue().setHidden(saved[i++]);
		}
	}

	void putRegion(String partName, Region region) {
		this.regions.put(partName, region);
	}

	void setProvenance(String provenance) {
		this.provenance = provenance;
	}

	public String provenance() {
		return this.provenance;
	}

	public Region regionOf(String partName) {
		return this.regions.getOrDefault(partName, Region.UNKNOWN);
	}

	public void showOnlyRegions(Region... visible) {
		for (Map.Entry<String, ? extends MeshPart> entry : this.getPartEntry()) {
			boolean show = false;
			Region region = this.regionOf(entry.getKey());

			for (Region candidate : visible) {
				if (region == candidate) {
					show = true;

					break;
				}
			}

			entry.getValue().setHidden(!show);
		}
	}
}
