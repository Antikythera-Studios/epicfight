package yesman.epicfight.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.model.ClassicMesh;
import yesman.epicfight.client.renderer.EpicFightRenderTypes;

public abstract class TexturedCustomModelParticle extends CustomModelParticle<ClassicMesh> {
    protected final Identifier texture;

    protected TexturedCustomModelParticle(ClientLevel level, double x, double y, double z,
                                          AssetAccessor<ClassicMesh> particleMesh, Identifier texture) {
        super(level, x, y, z, particleMesh);
        this.texture = texture;
    }

    @Override
    protected RenderType geometryLayer() {
        return EpicFightRenderTypes.particleModel(this.texture);
    }
}
