package yesman.epicfight.compat.battlearts.mixin;

import net.neoforged.fml.event.config.ModConfigEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/// Battle Arts reads its config when it is unloaded too, which threw an error each time a world was closed.
@Pseudo
@Mixin(targets = "net.forixaim.battle_arts.Config", remap = false)
public abstract class MixinBattleArtsConfig {
	@Inject(at = @At(value = "HEAD"), method = "onLoad", cancellable = true, require = 0)
	private static void epicfight$onLoad(ModConfigEvent event, CallbackInfo callbackInfo) {
		if (event instanceof ModConfigEvent.Unloading) {
			callbackInfo.cancel();
		}
	}
}
