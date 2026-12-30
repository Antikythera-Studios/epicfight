package yesman.epicfight.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;

@Mixin(HumanoidArmorLayer.class)
public interface MixinHumanoidArmorLayer {
	@Invoker("setPartVisibility")
	void epicfight$setPartVisibility(HumanoidModel<?> model, EquipmentSlot slot);
}
