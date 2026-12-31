package yesman.epicfight.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.FastColor;
import yesman.epicfight.config.ClientConfig;

/// [CutParticle] that draws the slash and the colored blood drops as separate layers
public class BloodCutParticle extends CutParticle {
	private static final int FRAMES = 4;
	private static final int LAST_SPRITE = FRAMES * 2 - 1;
	
	private final int color;
	private TextureAtlasSprite bloodSprite;
	
	public BloodCutParticle(ClientLevel world, double x, double y, double z, SpriteSet animatedSprite, int color) {
		super(world, x, y, z, animatedSprite);
		this.color = color;
	}
	
	@Override
	public void setSpriteFromAge(SpriteSet spriteSet) {
		int frame = Math.min(this.age * (FRAMES - 1) / this.lifetime, FRAMES - 1);
		this.setSprite(spriteSet.get(frame, LAST_SPRITE));
		this.bloodSprite = spriteSet.get(FRAMES + frame, LAST_SPRITE);
	}
	
	@Override
	public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
		TextureAtlasSprite slashSprite = this.sprite;
		this.setColor(1.0F, 1.0F, 1.0F);
		super.render(buffer, camera, partialTicks);
		
		this.setSprite(this.bloodSprite);
		this.setColor(FastColor.ARGB32.red(this.color) / 255.0F, FastColor.ARGB32.green(this.color) / 255.0F, FastColor.ARGB32.blue(this.color) / 255.0F);
		super.render(buffer, camera, partialTicks);
		this.setSprite(slashSprite);
	}
	
	public static class Provider implements ParticleProvider<SimpleParticleType> {
		private final SpriteSet spriteSet;
		
		public Provider(SpriteSet spriteSet) {
			this.spriteSet = spriteSet;
		}
		
		@Override
		public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
			return ClientConfig.bloodEffects ? new BloodCutParticle(worldIn, x, y, z, this.spriteSet, (int)xSpeed) : null;
		}
	}
}
