package yesman.epicfight.compat.trinkets;

import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EntityTypes;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.client.renderer.patched.entity.PPlayerRenderer;
import yesman.epicfight.client.renderer.patched.layer.RenderOriginalModelLayer;
import yesman.epicfight.compat.ICompatModule;

public class TrinketsCompat implements ICompatModule {
    private static final String LAYER_CLASS = "eu.pb4.trinkets.impl.client.render.TrinketRenderLayer";

    @Override
    public void onInitialize() {}

    @Override
    public void onInitializeServer() {}

    @Override
    public void onInitializeClient() {
        Class<?> trinketLayer;
        try {
            trinketLayer = Class.forName(LAYER_CLASS, false, TrinketsCompat.class.getClassLoader());
        } catch (ClassNotFoundException exception) {
            return;
        }
        if (!RenderLayer.class.isAssignableFrom(trinketLayer)) return;

        EpicFightClientEventHooks.Registry.MODIFY_PATCHED_ENTITY.registerEvent(event -> {
            if (event.get(EntityTypes.PLAYER) instanceof PPlayerRenderer renderer) {
                renderer.addPatchedLayerAlways(trinketLayer,
                    new RenderOriginalModelLayer<>("Root", new Vec3f(0, .75F, 0), new Vec3f(0, 0, 0)));
            }
        });
    }

    @Override
    public void onInitializeClientServer() {}
}
