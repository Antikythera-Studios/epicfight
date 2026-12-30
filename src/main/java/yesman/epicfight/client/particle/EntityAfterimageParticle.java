package yesman.epicfight.client.particle;

import net.minecraft.util.RandomSource;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.utils.EntitySnapshot;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.QuaternionUtils;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import java.util.function.Consumer;

public class EntityAfterimageParticle extends CustomModelParticle<SkinnedMesh> {
	protected final EntitySnapshot<?> entitySnapshot;
	protected final Consumer<EntityAfterimageParticle> ticktask;
	protected float alphaO;

	public EntityAfterimageParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, EntitySnapshot<?> entitySnapshot, Consumer<EntityAfterimageParticle> ticktask) {
		super(level, x, y, z, null);
		
		this.entitySnapshot = entitySnapshot;
		this.ticktask = ticktask;
		this.rCol = 1.0F;
		this.gCol = 1.0F;
		this.bCol = 1.0F;
		this.alphaO = 1.0F;
		this.alpha = 1.0F;
		this.yawO = entitySnapshot.getYRot();
		this.yaw = entitySnapshot.getYRot();
	}
	
	@Override
	public void tick() {
		super.tick();
		this.alphaO = this.alpha;
		this.ticktask.accept(this);
	}
	
	@Override
    protected ParticleGroupRenderState captureGeometry(Camera camera, float partialTick) {
        float opacity = Math.clamp(Mth.lerp(partialTick, this.alphaO, this.alpha), 0, 1);
        if (opacity == 0.0F) {
            return null;
        }

        PoseStack pose = new PoseStack();
        this.setupPoseStack(pose, camera, partialTick);
        int light = this.getLightCoords(partialTick);
        boolean white = this instanceof WhiteAfterimageParticle;
        float red = this.rCol;
        float green = this.gCol;
        float blue = this.bCol;
        return (collector, cameraState) -> this.entitySnapshot.submit(pose, collector, white, light, red, green, blue, opacity);
    }

    @Override
    protected void setupPoseStack(PoseStack pose, Camera camera, float partialTick) {
        this.translateFromCamera(pose, camera, partialTick);
        pose.rotate(QuaternionUtils.YP.rotationDegrees(180.0F));
        pose.mulPose(OpenMatrix4f.exportToMojangMatrix(this.entitySnapshot.getModelMatrix()));

        float size = Mth.lerp(partialTick, this.scaleO, this.scale);
        float middle = this.entitySnapshot.getHeightHalf();
        pose.translate(0.0F, middle, 0.0F);
        pose.scale(size, size, size);
        pose.translate(0.0F, -middle, 0.0F);
    }

    public static class WhiteAfterimageParticle extends EntityAfterimageParticle {
        public WhiteAfterimageParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
                                       EntitySnapshot<?> entitySnapshot, Consumer<EntityAfterimageParticle> ticktask) {
            super(level, x, y, z, xd, yd, zd, entitySnapshot, ticktask);
        }
    }

	public static class AdrenalineParticleProvider implements ParticleProvider<SimpleParticleType> {
		public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
			Entity entity = level.getEntity((int) Double.doubleToLongBits(xSpeed));
			LivingEntityPatch<?> entitypatch = EpicFightCapabilities.getEntityPatch(entity, LivingEntityPatch.class);
			
			if (entitypatch != null) {
				EntitySnapshot<?> entitySnapshot = entitypatch.captureEntitySnapshot();
				
				if (entitySnapshot != null) {
					EntityAfterimageParticle adrenalineparticle = new EntityAfterimageParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, entitySnapshot,
						particle -> {
							particle.alpha -= 0.025F;
							particle.scale += (-0.0025F * particle.age * particle.age + 1.0F) * 0.1F;
						}
					);
					
					adrenalineparticle.setLifetime(20);
					adrenalineparticle.alphaO = adrenalineparticle.alpha = 0.6F;
					
					return adrenalineparticle;
				}
			}
			
			return null;
		}
	}

	public static class WhiteAfterimageProvider implements ParticleProvider<SimpleParticleType> {
		@Override
		public Particle createParticle(SimpleParticleType typeIn, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
			Entity entity = level.getEntity((int)Double.doubleToLongBits(xSpeed));
			LivingEntityPatch<?> entitypatch = EpicFightCapabilities.getEntityPatch(entity, LivingEntityPatch.class);
			
			if (entitypatch != null) {
				EntitySnapshot<?> entitySnapshot = entitypatch.captureEntitySnapshot();
				
				if (entitySnapshot != null) {
					EntityAfterimageParticle.WhiteAfterimageParticle afterimage = new EntityAfterimageParticle.WhiteAfterimageParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, entitySnapshot, particle -> {
						particle.alpha = (float)(particle.lifetime - particle.age) / particle.lifetime;
					});
					afterimage.setLifetime(20);

					return afterimage;
				}
			}
			
			return null;
		}
	}
}
