package yesman.epicfight.compat.oldaddon.mixin;

import dev.isxander.controlify.api.entrypoint.InitContext;
import dev.isxander.controlify.api.entrypoint.PreInitContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.echoellet.epicfight_controlify.EpicFightControlifyEntrypoint", remap = false)
public abstract class MixinEpicFightControlifyEntrypoint {
	@Inject(at = @At(value = "HEAD"), method = "onControlifyPreInit", cancellable = true)
	private void epicfight$onControlifyPreInit(PreInitContext context, CallbackInfo callbackInfo) {
		callbackInfo.cancel();
	}
	
	@Inject(at = @At(value = "HEAD"), method = "onControlifyInit", cancellable = true)
	private void epicfight$onControlifyInit(InitContext context, CallbackInfo callbackInfo) {
		callbackInfo.cancel();
	}
}
