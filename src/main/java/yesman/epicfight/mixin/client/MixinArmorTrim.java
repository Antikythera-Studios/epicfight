package yesman.epicfight.mixin.client;

import java.util.Optional;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.armortrim.ArmorTrim;
import yesman.epicfight.api.client.model.rebake.ArmorRebaker;

@Mixin(ArmorTrim.class)
public abstract class MixinArmorTrim {
	@Inject(at = @At("HEAD"), method = "getTrim", cancellable = true)
	private static void epicfight$getTrim(RegistryAccess registryAccess, ItemStack armor, CallbackInfoReturnable<Optional<ArmorTrim>> callback) {
		if (ArmorRebaker.isCapturing()) {
			callback.setReturnValue(ArmorRebaker.capturedTrim());
		}
	}
}
