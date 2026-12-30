package yesman.epicfight.api.collider;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.api.utils.side.ClientOnly;
import yesman.epicfight.client.renderer.RenderingTool;

public class OBBCollider extends Collider {
	protected final Vec3[] modelVertices;
	protected final Vec3[] modelNormals;
	protected Vec3[] rotatedVertices;
	protected Vec3[] rotatedNormals;
	protected Vec3f scale;
	
	/**
	 * 
	 * @param vertexX - vertex vector starting from center of OBB
	 * @param vertexY - vertex vector starting from center of OBB
	 * @param vertexZ - vertex vector starting from center of OBB
	 * @param centerX - center of OBB
	 * @param centerY - center of OBB
	 * @param centerZ - center of OBB
	 */
	public OBBCollider(double vertexX, double vertexY, double vertexZ, double centerX, double centerY, double centerZ) {
		this(getInitialAABB(vertexX, vertexY, vertexZ, centerX, centerY, centerZ), vertexX, vertexY, vertexZ, centerX, centerY, centerZ);
	}
	
	protected OBBCollider(AABB outerAABB, double vertexX, double vertexY, double vertexZ, double centerX, double centerY, double centerZ) {
		super(new Vec3(centerX, centerY, centerZ), outerAABB);
		
		this.modelVertices = new Vec3[4];
		this.modelNormals = new Vec3[3];
		this.rotatedVertices = new Vec3[4];
		this.rotatedNormals = new Vec3[3];
		this.modelVertices[0] = new Vec3(vertexX, vertexY, -vertexZ);
		this.modelVertices[1] = new Vec3(vertexX, vertexY, vertexZ);
		this.modelVertices[2] = new Vec3(-vertexX, vertexY, vertexZ);
		this.modelVertices[3] = new Vec3(-vertexX, vertexY, -vertexZ);
		this.modelNormals[0] = new Vec3(1, 0, 0);
		this.modelNormals[1] = new Vec3(0, 1, 0);
		this.modelNormals[2] = new Vec3(0, 0, 1);
		this.rotatedVertices[0] = new Vec3(0.0D, 0.0D, 0.0D);
		this.rotatedVertices[1] = new Vec3(0.0D, 0.0D, 0.0D);
		this.rotatedVertices[2] = new Vec3(0.0D, 0.0D, 0.0D);
		this.rotatedVertices[3] = new Vec3(0.0D, 0.0D, 0.0D);
		this.rotatedNormals[0] = new Vec3(0.0D, 0.0D, 0.0D);
		this.rotatedNormals[1] = new Vec3(0.0D, 0.0D, 0.0D);
		this.rotatedNormals[2] = new Vec3(0.0D, 0.0D, 0.0D);
	}
	
	static AABB getInitialAABB(double posX, double posY, double posZ, double center_x, double center_y, double center_z) {
		double xLength = Math.abs(posX) + Math.abs(center_x);
		double yLength = Math.abs(posY) + Math.abs(center_y);
		double zLength = Math.abs(posZ) + Math.abs(center_z);
		double maxLength = Math.max(xLength, Math.max(yLength, zLength));
		return new AABB(maxLength, maxLength, maxLength, -maxLength, -maxLength, -maxLength);
	}
	
	/**
	 * make 2d obb
	 */
	public OBBCollider(
		  AABB entityCallAABB
		, double pos1_x, double pos1_y, double pos1_z
		, double pos2_x, double pos2_y, double pos2_z
		, double norm1_x, double norm1_y, double norm1_z
		, double norm2_x, double norm2_y, double norm2_z
		, double center_x, double center_y, double center_z
	) {
		super(new Vec3(center_x, center_y, center_z), entityCallAABB);
		this.modelVertices = new Vec3[2];
		this.modelNormals = new Vec3[2];
		this.rotatedVertices = new Vec3[2];
		this.rotatedNormals = new Vec3[2];
		this.modelVertices[0] = new Vec3(pos1_x, pos1_y, pos1_z);
		this.modelVertices[1] = new Vec3(pos2_x, pos2_y, pos2_z);
		this.modelNormals[0] = new Vec3(norm1_x, norm1_y, norm1_z);
		this.modelNormals[1] = new Vec3(norm2_x, norm2_y, norm2_z);
		this.rotatedVertices[0] = new Vec3(0.0D, 0.0D, 0.0D);
		this.rotatedVertices[1] = new Vec3(0.0D, 0.0D, 0.0D);
		this.rotatedNormals[0] = new Vec3(0.0D, 0.0D, 0.0D);
		this.rotatedNormals[1] = new Vec3(0.0D, 0.0D, 0.0D);
	}
	
	/**
	 * convert an AABB to OBB
	 * @param aabb
	 */
	public OBBCollider(AABB aabb) {
		super(null, null);
		this.modelVertices = null;
		this.modelNormals = null;
		double xSize = (aabb.maxX - aabb.minX) / 2;
		double ySize = (aabb.maxY - aabb.minY) / 2;
		double zSize = (aabb.maxZ - aabb.minZ) / 2;
		this.worldCenter = new Vec3(-((float)aabb.minX + xSize), (float)aabb.minY + ySize, -((float)aabb.minZ + zSize));
		this.rotatedVertices = new Vec3[4];
		this.rotatedNormals = new Vec3[3];
		this.rotatedVertices[0] = new Vec3(-xSize, ySize, -zSize);
		this.rotatedVertices[1] = new Vec3(-xSize, ySize, zSize);
		this.rotatedVertices[2] = new Vec3(xSize, ySize, zSize);
		this.rotatedVertices[3] = new Vec3(xSize, ySize, -zSize);
		this.rotatedNormals[0] = new Vec3(1, 0, 0);
		this.rotatedNormals[1] = new Vec3(0, 1, 0);
		this.rotatedNormals[2] = new Vec3(0, 0, 1);
	}
	
	/**
	 * Transform the bounding box
	 **/
	@Override
	public void transform(OpenMatrix4f modelMatrix) {
		OpenMatrix4f noTranslation = modelMatrix.removeTranslation();
		
		for (int i = 0; i < this.modelVertices.length; i++) {
			this.rotatedVertices[i] = OpenMatrix4f.transform(noTranslation, this.modelVertices[i]);
		}
		
		for (int i = 0; i < this.modelNormals.length; i++) {
			this.rotatedNormals[i] = OpenMatrix4f.transform(noTranslation, this.modelNormals[i]);
		}
		
		this.scale = noTranslation.toScaleVector();
		
		super.transform(modelMatrix);
	}
	
	@Override
	protected AABB getHitboxAABB() {
		return this.outerAABB.inflate(
			  (this.outerAABB.maxX - this.outerAABB.minX) * this.scale.x
			, (this.outerAABB.maxY - this.outerAABB.minY) * this.scale.y
			, (this.outerAABB.maxZ - this.outerAABB.minZ) * this.scale.z
		).move(-this.worldCenter.x, this.worldCenter.y, -this.worldCenter.z);
	}
	
	public boolean isCollide(OBBCollider opponent) {
		Vec3 toOpponent = opponent.worldCenter.subtract(this.worldCenter);
		
		for (Vec3 seperateAxis : this.rotatedNormals) {
			if (!checkSeparateAxisOverlap(seperateAxis, toOpponent, this, opponent)) {
				return false;
			}
		}
		
		for (Vec3 seperateAxis : opponent.rotatedNormals) {
			if (!checkSeparateAxisOverlap(seperateAxis, toOpponent, this, opponent)) {
				return false;
			}
		}
		
		//Detects if lines are collide to opponent obb lines, but disabled for better performance
		/** 
		for(Vector3f norm1 : this.rotatedNormal)
		{
			for(Vector3f norm2 : opponent.rotatedNormal)
			{
				Vector3f seperateAxis = Vector3f.cross(norm1, norm2, null);
				
				if(seperateAxis.x + seperateAxis.y + seperateAxis.z == 0)
				{
					continue;
				}
				
				if(!collisionLogic(seperateAxis, toOpponent, this, opponent))
				{
					return false;
				}
			}
		}
		**/
		
		return true;
	}
	
	@Override
	public boolean isCollide(Entity entity) {
		OBBCollider obb = new OBBCollider(entity.getBoundingBox());
		return isCollide(obb);
	}
	
	@Override
	public OBBCollider deepCopy() {
        if (this.modelVertices.length == 2) {
            Vec3 first = this.modelVertices[0], second = this.modelVertices[1];
            Vec3 normal = this.modelNormals[0], otherNormal = this.modelNormals[1];
            return new OBBCollider(this.outerAABB, first.x, first.y, first.z, second.x, second.y, second.z,
                normal.x, normal.y, normal.z, otherNormal.x, otherNormal.y, otherNormal.z,
                this.modelCenter.x, this.modelCenter.y, this.modelCenter.z);
        }
		Vec3 xyzVec = this.modelVertices[1];
		return new OBBCollider(xyzVec.x, xyzVec.y, xyzVec.z, this.modelCenter.x, this.modelCenter.y, this.modelCenter.z);
	}
	
	private static boolean checkSeparateAxisOverlap(Vec3 seperateAxis, Vec3 toOpponent, OBBCollider box1, OBBCollider box2) {
		Vec3 maxProj1 = null, maxProj2 = null;//, distance;
		double maxDot1 = -1, maxDot2 = -1;
		
		if (seperateAxis.dot(toOpponent) < 0.0F) {
			seperateAxis.scale(-1.0D);
		}
		
		for (Vec3 vertexVector : box1.rotatedVertices) {
			Vec3 temp = seperateAxis.dot(vertexVector) > 0.0F ? vertexVector : vertexVector.scale(-1.0D);
			double dot = seperateAxis.dot(temp);
			
			if (dot > maxDot1) {
				maxDot1 = dot;
				maxProj1 = temp;
			}
		}
		
		for (Vec3 vertexVector : box2.rotatedVertices) {
			Vec3 temp = seperateAxis.dot(vertexVector) > 0.0F ? vertexVector : vertexVector.scale(-1.0D);
			double dot = seperateAxis.dot(temp);
			
			if (dot > maxDot2) {
				maxDot2 = dot;
				maxProj2 = temp;
			}
		}
		
		return MathUtils.projectVector(toOpponent, seperateAxis).length() < MathUtils.projectVector(maxProj1, seperateAxis).length() + MathUtils.projectVector(maxProj2, seperateAxis).length();
	}
	
	@Override
	public String toString() {
		return super.toString() + " worldCenter : " + this.worldCenter + " world direction : " + this.rotatedVertices[0];
	}
	
	@Override @ClientOnly
	public RenderType getRenderType() {
		return RenderTypes.lines();
	}

    @ClientOnly
    public void draw(PoseStack poseStack, VertexConsumer output, int color) {
        drawEdges(poseStack.last(), output, this.worldCenter, this.rotatedVertices, color);
    }

    @ClientOnly
    public void submitWorldOutline(PoseStack pose, OrderedSubmitNodeCollector collector, int color) {
        Vec3 center = this.worldCenter;
        Vec3[] vertices = this.rotatedVertices.clone();
        collector.submitCustomGeometry(pose, this.getRenderType(),
            (frame, output) -> drawEdges(frame, output, center, vertices, color));
    }

    @Override @ClientOnly
    public void drawInternal(PoseStack poseStack, VertexConsumer output, Armature armature, Joint joint,
                             Pose previous, Pose current, float partialTick, int color) {
        poseStack.pushPose();
        try {
            MathUtils.mulStack(poseStack, boundTransform(armature, joint, Pose.interpolatePose(previous, current, partialTick)));
            drawEdges(poseStack.last(), output, this.modelCenter, this.modelVertices, color);
        } finally {
            poseStack.popPose();
        }
    }

    @Override @ClientOnly
    protected void submitDebugShape(PoseStack poseStack, SubmitNodeCollector collector, Armature armature, Joint joint,
                                    Pose previous, Pose current, float partialTick, float scale, int color) {
        poseStack.pushPose();
        try {
            MathUtils.mulStack(poseStack, boundTransform(armature, joint, Pose.interpolatePose(previous, current, partialTick)));
            poseStack.scale(scale, scale, scale);
            collector.submitCustomGeometry(poseStack, this.getRenderType(), (pose, output) ->
                drawEdges(pose, output, this.modelCenter, this.modelVertices, color));
        } finally {
            poseStack.popPose();
        }
    }

    private static void drawEdges(PoseStack.Pose pose, VertexConsumer output, Vec3 center, Vec3[] vertices, int color) {
        int faceSize = vertices.length;
        if (faceSize == 2) {
            Vec3 first = vertices[0], second = vertices[1];
            drawEdge(pose, output, center, first, second, color);
            drawEdge(pose, output, center, second, first.reverse(), color);
            drawEdge(pose, output, center, first.reverse(), second.reverse(), color);
            drawEdge(pose, output, center, second.reverse(), first, color);
            return;
        }

        for (int i = 0; i < faceSize; i++) {
            int next = (i + 1) % faceSize;
            Vec3 top = vertices[i];
            Vec3 topNext = vertices[next];
            Vec3 bottom = vertices[(i + 2) % faceSize].reverse();
            Vec3 bottomNext = vertices[(next + 2) % faceSize].reverse();
            drawEdge(pose, output, center, top, topNext, color);
            drawEdge(pose, output, center, bottom, bottomNext, color);
            drawEdge(pose, output, center, top, bottom, color);
        }
    }

    private static void drawEdge(PoseStack.Pose pose, VertexConsumer output, Vec3 center, Vec3 from, Vec3 to, int color) {
        RenderingTool.drawLine(pose, output, color,
            (float) (center.x + from.x), (float) (center.y + from.y), (float) (center.z + from.z),
            (float) (center.x + to.x), (float) (center.y + to.y), (float) (center.z + to.z));
    }

	public CompoundTag serialize(CompoundTag resultTag) {
		if (resultTag == null) {
			resultTag = new CompoundTag();
		}
		
		resultTag.putInt("number", 1);
		
		ListTag center = new ListTag();
		center.add(DoubleTag.valueOf(this.modelCenter.x));
		center.add(DoubleTag.valueOf(this.modelCenter.y));
		center.add(DoubleTag.valueOf(this.modelCenter.z));
		
		resultTag.put("center", center);
		
		ListTag size = new ListTag();
		size.add(DoubleTag.valueOf(this.modelVertices[1].x));
		size.add(DoubleTag.valueOf(this.modelVertices[1].y));
		size.add(DoubleTag.valueOf(this.modelVertices[1].z));
		
		resultTag.put("size", size);
		
		return resultTag;
	}
}
