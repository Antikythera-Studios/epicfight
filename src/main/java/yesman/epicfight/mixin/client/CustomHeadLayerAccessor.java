package yesman.epicfight.mixin.client;

import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CustomHeadLayer.class)
public interface CustomHeadLayerAccessor {
    @Accessor("transforms")
    CustomHeadLayer.Transforms epicfight$transforms();
}
