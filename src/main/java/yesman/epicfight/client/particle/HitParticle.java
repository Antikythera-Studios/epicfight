package yesman.epicfight.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.SingleQuadParticle;

public abstract class HitParticle extends SingleQuadParticle {
	protected final SpriteSet animatedSprite;
	
	public HitParticle(ClientLevel world, double x, double y, double z, SpriteSet animatedSprite) {
		super(world, x, y, z, animatedSprite.first());
	    this.rCol = 1.0F;
	    this.gCol = 1.0F;
	    this.bCol = 1.0F;
		this.animatedSprite = animatedSprite;
	}
	
	@Override
	public void tick() {
		this.xo = this.x;
		this.yo = this.y;
		this.zo = this.z;
		
		if (this.age++ >= this.lifetime) {
			this.remove();
		} else {
			this.setSpriteFromAge(this.animatedSprite);
		}
	}
	
	@Override
	public Layer getLayer() {
		return Layer.TRANSLUCENT;
	}
	
	@Override
	public int getLightCoords(float partialTick) {
		return net.minecraft.util.LightCoordsUtil.FULL_BRIGHT;
	}
}
