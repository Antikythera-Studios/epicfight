package yesman.epicfight.client.particle;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.client.events.engine.RenderEngine;
import yesman.epicfight.client.renderer.LightningRenderHelper;
import yesman.epicfight.client.renderer.RenderLayerVariants;

public class ForceFieldEndParticle extends GeometryParticle {
	private boolean init;
	
	protected ForceFieldEndParticle(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z);
		this.lifetime = 10;
		Minecraft mc = Minecraft.getInstance();
		mc.particleEngine.add(new DustParticle.ExpansiveMetaParticle(level, x, y, z, 6.0D, 80));
	}
	
	@Override
	protected AABB geometryBounds() {
		return this.getBoundingBox().inflate(15);
	}

	@Override
	protected ParticleGroupRenderState captureGeometry(Camera camera, float partialTick) {
		if (!this.init) {
			RenderEngine.getInstance().getOverlayManager().flickering("flickering", 0.05F, 1.2F);
			this.init = true;
		}
		if (this.age == 0) {
			return null;
		}

		Vec3 position = camera.position();
		PoseStack framePose = new PoseStack();
		framePose.translate(
			Mth.lerp(partialTick, this.xo, this.x) - position.x(),
			Mth.lerp(partialTick, this.yo, this.y) - position.y(),
			Mth.lerp(partialTick, this.zo, this.z) - position.z());
		float progression = (this.age + partialTick) / this.lifetime;
		var layer = RenderLayerVariants.triangles(RenderTypes.lightning());
		return (collector, cameraState) -> collector.submitCustomGeometry(framePose, layer, (pose, vertices) -> {
			PoseStack geometryPose = new PoseStack();
			geometryPose.last().set(pose);
			LightningRenderHelper.renderFlashingLight(vertices, geometryPose, 255, 0, 255, 15, 1.0F, progression);
		});
	}
	
	public static class Provider implements ParticleProvider<SimpleParticleType> {
		@Override
		public Particle createParticle(SimpleParticleType typeIn, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
			return new ForceFieldEndParticle(level, x, y, z);
		}
	}
}
