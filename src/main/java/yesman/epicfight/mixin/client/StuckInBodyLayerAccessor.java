package yesman.epicfight.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.StuckInBodyLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(StuckInBodyLayer.class)
public interface StuckInBodyLayerAccessor {
    @Invoker("submitStuckItem")
    void epicfight$submitStuckItem(PoseStack pose, SubmitNodeCollector collector, int light,
                                   float directionX, float directionY, float directionZ, int outlineColor);
}
