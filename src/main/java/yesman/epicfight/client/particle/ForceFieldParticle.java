package yesman.epicfight.client.particle;

import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.model.ClassicMesh;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.boss.enderdragon.DragonCrystalLinkPhase;

public class ForceFieldParticle extends TexturedCustomModelParticle {
	private LivingEntityPatch<?> caster;
	
	public ForceFieldParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, AssetAccessor<ClassicMesh> particleMesh, Identifier texture) {
		super(level, x, y, z, particleMesh, texture);
		this.lifetime = DragonCrystalLinkPhase.CHARGING_TICK;
		this.hasPhysics = false;
		this.oRoll = this.roll = (float)xd;
		this.pitchO = this.pitch = (float)zd;
		
		Entity entity = level.getEntity((int)Double.doubleToLongBits(yd));
		
		if (entity != null) {
			this.caster = EpicFightCapabilities.getEntityPatch(entity, LivingEntityPatch.class);
		}
	}
	
	@Override
	public void tick() {
		super.tick();
		
		this.yaw += 36.0F;
		this.scale += (float)(Math.max(30 - this.age, 0)) / 140.0F;
		
		if (this.caster != null && this.caster.getStunShield() <= 0.0F) {
			this.remove();
			return;
		}
		
		for (int x = -1; x <= 1; x+=2) {
			for (int z = -1; z <= 1; z += 2) {
				Vec3 rand = new Vec3(this.random.nextDouble() * x, this.random.nextDouble(), this.random.nextDouble() * z).normalize().scale(10.0D);
				this.level.addParticle(EpicFightParticles.DUST_CONTRACTIVE.get(), this.x + rand.x, this.y + rand.y - 1.0D, this.z + rand.z, -rand.x, -rand.y, -rand.z);
			}
		}
	}
	
	@Override
	protected int getLightCoords(float partialTick) {
		return LightCoordsUtil.withBlock(super.getLightCoords(partialTick), 15);
	}
	
	public static class Provider implements ParticleProvider<SimpleParticleType> {
		@Override
		public Particle createParticle(SimpleParticleType typeIn, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
			return new ForceFieldParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, Meshes.FORCE_FIELD, EnderDragonRenderer.CRYSTAL_BEAM_LOCATION);
		}
	}
}
