package yesman.epicfight.client.particle;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.model.Mesh;
import yesman.epicfight.api.utils.math.QuaternionUtils;
import yesman.epicfight.client.renderer.EpicFightRenderTypes;

public abstract class CustomModelParticle<M extends Mesh> extends GeometryParticle {
    private final AssetAccessor<M> particleMeshProvider;
    protected float pitch;
    protected float pitchO;
    protected float yaw;
    protected float yawO;
    protected float roll;
    protected float oRoll;
    protected float scale = 1.0F;
    protected float scaleO = 1.0F;
    protected float rCol = 1.0F;
    protected float gCol = 1.0F;
    protected float bCol = 1.0F;
    protected float alpha = 1.0F;

    protected CustomModelParticle(ClientLevel level, double x, double y, double z, AssetAccessor<M> particleMesh) {
        super(level, x, y, z);
        this.particleMeshProvider = particleMesh;
    }

    @Override
    protected ParticleGroupRenderState captureGeometry(Camera camera, float partialTick) {
        M mesh = this.particleMeshProvider.get();
        if (mesh == null || this.alpha <= 0.0F) {
            return null;
        }

        PoseStack poseStack = new PoseStack();
        this.setupPoseStack(poseStack, camera, partialTick);
        RenderType layer = this.geometryLayer();
        int light = this.getLightCoords(partialTick);
        float red = this.rCol;
        float green = this.gCol;
        float blue = this.bCol;
        float opacity = this.alpha;
        return (collector, cameraState) -> collector.submitCustomGeometry(poseStack, layer, (pose, output) -> {
            PoseStack framePose = new PoseStack();
            framePose.last().set(pose);
            mesh.draw(framePose, output, Mesh.DrawingFunction.POSITION_TEX_COLOR_LIGHTMAP, light, red, green, blue,
                opacity, OverlayTexture.NO_OVERLAY);
        });
    }

    protected RenderType geometryLayer() {
        return EpicFightRenderTypes.untexturedParticleModel();
    }

    @Override
    protected AABB geometryBounds() {
        return super.geometryBounds().inflate(1.25F * Math.max(this.scale, this.scaleO));
    }

    @Override
    public void tick() {
        if (this.age++ >= this.lifetime) {
            this.remove();
        } else {
            this.pitchO = this.pitch;
            this.yawO = this.yaw;
            this.oRoll = this.roll;
            this.scaleO = this.scale;
        }
    }

    protected void translateFromCamera(PoseStack poseStack, Camera camera, float partialTicks) {
        Vec3 cameraPosition = camera.position();
        poseStack.translate(Mth.lerp(partialTicks, this.xo, this.x) - cameraPosition.x(),
            Mth.lerp(partialTicks, this.yo, this.y) - cameraPosition.y(),
            Mth.lerp(partialTicks, this.zo, this.z) - cameraPosition.z());
    }

    protected void setupPoseStack(PoseStack poseStack, Camera camera, float partialTicks) {
        this.translateFromCamera(poseStack, camera, partialTicks);
        float roll = Mth.lerp(partialTicks, this.oRoll, this.roll);
        float pitch = Mth.lerp(partialTicks, this.pitchO, this.pitch);
        float yaw = Mth.lerp(partialTicks, this.yawO, this.yaw);
        Quaternionf rotation = QuaternionUtils.YP.rotationDegrees(180.0F - yaw)
            .mul(QuaternionUtils.XP.rotationDegrees(pitch))
            .mul(QuaternionUtils.ZP.rotationDegrees(roll));
        poseStack.rotate(rotation);

        float size = Mth.lerp(partialTicks, this.scaleO, this.scale);
        poseStack.scale(size, size, size);
    }
}
