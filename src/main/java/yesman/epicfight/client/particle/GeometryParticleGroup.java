package yesman.epicfight.client.particle;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;

public final class GeometryParticleGroup extends ParticleGroup<GeometryParticle> {
    public GeometryParticleGroup(ParticleEngine engine) {
        super(engine);
    }

    @Override
    public ParticleGroupRenderState extractRenderState(Frustum frustum, Camera camera, float partialTick) {
        List<ParticleGroupRenderState> geometry = new ArrayList<>();
        for (GeometryParticle particle : this.particles) {
            if (frustum.isVisible(particle.geometryBounds())) {
                ParticleGroupRenderState state = particle.captureGeometry(camera, partialTick);
                if (state != null) {
                    geometry.add(state);
                }
            }
        }
        return (collector, cameraState) -> {
            for (ParticleGroupRenderState state : geometry) {
                state.submit(collector, cameraState);
            }
        };
    }
}
