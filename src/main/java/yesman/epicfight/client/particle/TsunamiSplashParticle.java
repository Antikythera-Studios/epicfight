package yesman.epicfight.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class TsunamiSplashParticle extends SingleQuadParticle {
    TsunamiSplashParticle(ClientLevel level, double x, double y, double z,
                          double velocityX, double velocityY, double velocityZ, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
        this.lifetime = 16;
        this.hasPhysics = true;
        this.gravity = 1.0F;
        this.xd = velocityX;
        this.yd = velocityY;
        this.zd = velocityZ;
    }

    @Override
    public Layer getLayer() {
        return Layer.OPAQUE;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double velocityX, double velocityY, double velocityZ, RandomSource random) {
            return new TsunamiSplashParticle(level, x, y, z, velocityX, velocityY, velocityZ, this.sprites.get(random));
        }
    }
}
