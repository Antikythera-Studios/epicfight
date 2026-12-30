package yesman.epicfight.api.client.model;


import javax.annotation.Nullable;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;

import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;

public interface Mesh {
	
	void initialize();
	
	/* Draw wihtout mesh deformation */
	void draw(PoseStack poseStack, VertexConsumer vertexConsumer, Mesh.DrawingFunction drawingFunction, int packedLight, float r, float g, float b, float a, int overlay);
	
	/* Draw with mesh deformation */
	void drawPosed(PoseStack poseStack, VertexConsumer vertexConsumer, Mesh.DrawingFunction drawingFunction, int packedLight, float r, float g, float b, float a, int overlay, @Nullable Armature armature, OpenMatrix4f[] poses);
	
	public static record RenderProperties(Identifier customTexturePath, Vec3f customColor, boolean isTransparent) {
		public static class Builder {
			protected String customTexturePath;
			protected Vec3f customColor = new Vec3f();
			protected boolean isTransparent;
			
			public RenderProperties.Builder customTexturePath(String path) {
				this.customTexturePath = path;
				return this;
			}
			
			public RenderProperties.Builder transparency(boolean isTransparent) {
				this.isTransparent = isTransparent;
				return this;
			}
			
			public RenderProperties.Builder customColor(float r, float g, float b) {
				this.customColor.x = r;
				this.customColor.y = g;
				this.customColor.z = b;
				return this;
			}
			
			public RenderProperties build() {
				return new RenderProperties(this.customTexturePath == null ? null : Identifier.parse(this.customTexturePath), this.customColor, this.isTransparent);
			}
			
			public static RenderProperties.Builder create() {
				return new RenderProperties.Builder();
			}
		}
	}
	
	@FunctionalInterface
	public interface DrawingFunction {
		public static final DrawingFunction NEW_ENTITY = (builder, posX, posY, posZ, normX, normY, normZ, packedLight, r, g, b, a, u, v, overlay) -> {
			builder.addVertex(posX, posY, posZ)
			        .setColor(r, g, b, a)
			        .setUv(u, v)
			        .setOverlay(overlay)
			        .setLight(packedLight)
			        .setNormal(normX, normY, normZ);
		};
		
		public static final DrawingFunction POSITION_TEX = (builder, posX, posY, posZ, normX, normY, normZ, packedLight, r, g, b, a, u, v, overlay) -> {
			builder.addVertex(posX, posY, posZ)
					.setUv(u, v);
		};

		public static final DrawingFunction POSITION_TEX_WHITE = (builder, x, y, z, nx, ny, nz, light, r, g, b, a, u, v, overlay) ->
			builder.addVertex(x, y, z).setUv(u, v).setColor(0xffffffff);
		
		public static final DrawingFunction POSITION_TEX_COLOR_NORMAL = (builder, posX, posY, posZ, normX, normY, normZ, packedLight, r, g, b, a, u, v, overlay) -> {
			builder.addVertex(posX, posY, posZ)
					.setUv(u, v)
					.setColor(r, g, b, a)
					.setNormal(normX, normY, normZ);
		};
		
		public static final DrawingFunction POSITION_TEX_COLOR_LIGHTMAP = (builder, posX, posY, posZ, normX, normY, normZ, packedLight, r, g, b, a, u, v, overlay) -> {
			builder.addVertex(posX, posY, posZ)
					.setUv(u, v)
					.setColor(r, g, b, a)
					.setLight(packedLight);
		};
		
		public static final DrawingFunction POSITION_COLOR_LIGHTMAP = (builder, posX, posY, posZ, normX, normY, normZ, packedLight, r, g, b, a, u, v, overlay) -> {
			builder.addVertex(posX, posY, posZ)
					.setColor(r, g, b, a)
					.setLight(packedLight);
		};
		
		public static final DrawingFunction POSITION_COLOR_NORMAL = (builder, posX, posY, posZ, normX, normY, normZ, packedLight, r, g, b, a, u, v, overlay) -> {
			builder.addVertex(posX, posY, posZ)
					.setColor(r, g, b, a)
					.setNormal(normX, normY, normZ);
		};
		
		public static final DrawingFunction POSITION_COLOR_TEX_LIGHTMAP = (builder, posX, posY, posZ, normX, normY, normZ, packedLight, r, g, b, a, u, v, overlay) -> {
			builder.addVertex(posX, posY, posZ)
					.setColor(r, g, b, a)
					.setUv(u, v)
					.setLight(packedLight);
		};
		
		public void draw(VertexConsumer vertexConsumer, float posX, float posY, float posZ, float normX, float normY, float normZ, int packedLight, float r, float g, float b, float a, float u, float v, int overlay);
		
        default void putBulkData(PoseStack.Pose pose, BakedQuad quad, VertexConsumer consumer, float red, float green,
                                 float blue, float alpha, int packedLight, int packedOverlay) {
            int light = LightCoordsUtil.lightCoordsWithEmission(packedLight, quad.materialInfo().lightEmission());
            Vector3f normal = pose.transformNormal(quad.direction().getUnitVec3f(), new Vector3f());
            Vector3f position = new Vector3f();

            for (int index = 0; index < BakedQuad.VERTEX_COUNT; index++) {
                pose.pose().transformPosition(quad.position(index), position);
                long uv = quad.packedUV(index);
                this.draw(consumer, position.x, position.y, position.z, normal.x, normal.y, normal.z,
                    light, red, green, blue, alpha, UVPair.unpackU(uv), UVPair.unpackV(uv), packedOverlay);
            }
        }
    }
}
