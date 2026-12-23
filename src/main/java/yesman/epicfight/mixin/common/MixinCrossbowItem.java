package yesman.epicfight.mixin.common;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.api.event.impl.VanillaPlayerEventHooks;

@Mixin(value = CrossbowItem.class)
public abstract class MixinCrossbowItem {
	/// Plays the shot animation of players, there is no loose event for crossbows.
	@Inject(at = @At(value = "HEAD"), method = "performShooting")
	private void epicfight$performShooting(Level level, LivingEntity shooter, InteractionHand hand, ItemStack crossbow, float velocity, float inaccuracy, LivingEntity target, CallbackInfo callbackInfo) {
		if (shooter instanceof Player player) {
			VanillaPlayerEventHooks.onLooseArrow(player);
		}
	}
}
