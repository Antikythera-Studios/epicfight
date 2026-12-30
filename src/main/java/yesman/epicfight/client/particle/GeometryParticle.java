package yesman.epicfight.client.particle;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;
import net.minecraft.world.phys.AABB;

public abstract class GeometryParticle extends Particle {
    public static final ParticleRenderType GROUP = new ParticleRenderType("epicfight:geometry", "ef_geometry");

    protected GeometryParticle(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
    }

    protected GeometryParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
        super(level, x, y, z, xd, yd, zd);
    }

    @Override
    public final ParticleRenderType getGroup() {
        return GROUP;
    }

    protected AABB geometryBounds() {
        return this.getBoundingBox();
    }

    /// Capture interpolated positions and colors. A null state skips this particle for the frame.
    protected abstract ParticleGroupRenderState captureGeometry(Camera camera, float partialTick);
}
