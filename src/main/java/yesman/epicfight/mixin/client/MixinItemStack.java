package yesman.epicfight.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.item.ItemStack;
import yesman.epicfight.api.client.model.rebake.ArmorRebaker;

@Mixin(ItemStack.class)
public abstract class MixinItemStack {
	@Inject(at = @At("HEAD"), method = "hasFoil()Z", cancellable = true)
	private void epicfight$hasFoil(CallbackInfoReturnable<Boolean> callback) {
		if (ArmorRebaker.isCapturing()) {
			callback.setReturnValue(ArmorRebaker.isCapturingGlint());
		}
	}
}
