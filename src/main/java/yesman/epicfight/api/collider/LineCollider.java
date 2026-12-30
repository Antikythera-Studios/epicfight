package yesman.epicfight.api.collider;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.side.ClientOnly;
import yesman.epicfight.client.renderer.EpicFightRenderTypes;
import yesman.epicfight.client.renderer.RenderingTool;

public class LineCollider extends Collider {
	protected Vec3 modelVec;
	protected Vec3 worldVec;
	
	public LineCollider(double posX, double posY, double posZ, double vecX, double vecY, double vecZ) {
		this(getInitialAABB(posX, posY, posZ, vecX, vecY, vecZ), posX, posY, posZ, vecX, vecY, vecZ);
	}
	
	protected LineCollider(AABB outerAABB, double posX, double posY, double posZ, double vecX, double vecY, double vecZ) {
		super(new Vec3(posX, posY, posZ), outerAABB);
		this.modelVec = new Vec3(vecX, vecY, vecZ);
		this.worldVec = new Vec3(0.0D, 0.0D, 0.0D);
	}
	
	static AABB getInitialAABB(double posX, double posY, double posZ, double vecX, double vecY, double vecZ) {
		Vec3 start = new Vec3(posX, posY, posZ);
		Vec3 end = new Vec3(vecX + posX, vecY + posY, vecZ + posZ);
		double length = Math.max(start.length(), end.length());
		return new AABB(length, length, length, -length, -length, -length);
	}
	
	@Override
	public void transform(OpenMatrix4f mat) {
		this.worldVec = OpenMatrix4f.transform(mat.removeTranslation(), this.modelVec);
		super.transform(mat);
	}
	
	@Override
	public boolean isCollide(Entity entity) {
		AABB opponent = entity.getBoundingBox();
		double maxStart;
		double minEnd;
		double startX;
		double startY;
		double startZ;
		double endX;
		double endY;
		double endZ;
		
		if (this.worldVec.x == 0) {
			if (this.worldCenter.x < opponent.minX || this.worldCenter.x > opponent.maxX) {
				return false;
			}
		}
		
		startX = Math.clamp((opponent.minX + this.worldCenter.x) / -this.worldVec.x, 0, 1);
		endX = Math.clamp((opponent.maxX + this.worldCenter.x) / -this.worldVec.x, 0, 1);

		if (startX > endX) {
			double temp = startX;
			startX = endX;
			endX = temp;
		}
		
		maxStart = startX;
		minEnd = endX;
		
		if (minEnd == maxStart) {
			return false;
		}
		
		if (this.worldVec.y == 0) {
			if (this.worldCenter.y < opponent.minY || this.worldCenter.y > opponent.maxY) {
				return false;
			}
		}
		
		startY = Math.clamp((float)(opponent.minY - this.worldCenter.y) / this.worldVec.y, 0, 1);
		endY = Math.clamp((float)(opponent.maxY - this.worldCenter.y) / this.worldVec.y, 0, 1);
		
		if (startY > endY) {
			double temp = startY;
			startY = endY;
			endY = temp;
		}
		
		maxStart = maxStart < startY ? startY : maxStart;
		minEnd = minEnd > endY ? endY : minEnd;
		
		if (maxStart >= minEnd) {
			return false;
		}
		
		if (this.worldVec.z == 0) {
			if (this.worldCenter.z < opponent.minZ || this.worldCenter.z > opponent.maxZ) {
				return false;
			}
		}
		
		startZ = Math.clamp((float)(opponent.minZ + this.worldCenter.z) / -this.worldVec.z, 0, 1);
		endZ = Math.clamp((float)(opponent.maxZ + this.worldCenter.z) / -this.worldVec.z, 0, 1);
		
		if (startZ > endZ) {
			double temp = startZ;
			startZ = endZ;
			endZ = temp;
		}
		
		maxStart = maxStart < startZ ? startZ : maxStart;
		minEnd = minEnd > endZ ? endZ : minEnd;

		return !(maxStart >= minEnd);
	}
	
	@Override
	public LineCollider deepCopy() {
		return new LineCollider(this.modelCenter.x, this.modelCenter.y, this.modelCenter.z, this.modelVec.x, this.modelVec.y, this.modelVec.z);
	}
	
	@Override @ClientOnly
	public RenderType getRenderType() {
		return EpicFightRenderTypes.debugCollider();
	}
	
    @Override @ClientOnly
    public void drawInternal(PoseStack poseStack, VertexConsumer output, Armature armature, Joint joint,
                             Pose previous, Pose current, float partialTick, int color) {
        poseStack.pushPose();
        try {
            MathUtils.mulStack(poseStack, boundTransform(armature, joint, Pose.interpolatePose(previous, current, partialTick)));
            this.drawLine(poseStack.last(), output, color);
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
            collector.submitCustomGeometry(poseStack, this.getRenderType(),
                (pose, output) -> this.drawLine(pose, output, color));
        } finally {
            poseStack.popPose();
        }
    }

    private void drawLine(PoseStack.Pose pose, VertexConsumer output, int color) {
        RenderingTool.drawLine(pose, output, color, (float) this.modelCenter.x, (float) this.modelCenter.y, (float) this.modelCenter.z,
            (float) (this.modelCenter.x + this.modelVec.x), (float) (this.modelCenter.y + this.modelVec.y), (float) (this.modelCenter.z + this.modelVec.z));
    }
}
