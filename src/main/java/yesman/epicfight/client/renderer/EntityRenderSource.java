package yesman.epicfight.client.renderer;

import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.LivingEntity;

/// Source of an entity render state, valid until the frame is submitted.
public record EntityRenderSource(LivingEntity entity, float partialTick) {
    private static final RenderStateDataKey<EntityRenderSource> KEY =
        RenderStateDataKey.create(() -> "epicfight:living_entity_render_source");

    public void attachTo(EntityRenderState state) {
        ((FabricRenderState) state).setData(KEY, this);
    }

    public static EntityRenderSource get(EntityRenderState state) {
        return ((FabricRenderState) state).getData(KEY);
    }
}
