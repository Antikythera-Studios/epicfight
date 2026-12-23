package yesman.epicfight.mixin.client;

import net.minecraft.client.gui.components.AbstractSliderButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/// Reaches the private method without making it public, which would let it be overridden by sliders of other mods.
@Mixin(value = AbstractSliderButton.class)
public interface AccessorAbstractSliderButton {
	@Invoker("setValue")
	void invokeSetValue(double value);
}
