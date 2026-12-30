package yesman.epicfight.mixin.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(BufferBuilder.class)
public interface SkinningBufferAccessor {
    @Invoker("beginElement")
    long epicfight$beginSkinningElement(int index);
}
