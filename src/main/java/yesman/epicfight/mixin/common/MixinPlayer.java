package yesman.epicfight.mixin.common;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import yesman.epicfight.api.client.camera.EpicFightCameraAPI;
import yesman.epicfight.api.event.impl.VanillaEntityEventHooks;

@Mixin(value = Player.class)
public abstract class MixinPlayer {
	@WrapMethod(method = "actuallyHurt")
	private void epicfight$actualDamage(ServerLevel level, DamageSource source, float amount, Operation<Void> original) {
		VanillaEntityEventHooks.applyActualDamage(level, (Player)(Object)this, source, amount,
			modified -> original.call(level, source, modified));
	}

    @WrapOperation(
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getYRot()F"
        ),
        method = "aiStep()V"
    )
    private float epicfight$aiStep(Player player, Operation<Float> originalOperation) {
        if (player.isLocalPlayer()) {
            return EpicFightCameraAPI.getInstance().getYRotForHead(player);
        }

        return originalOperation.call(player);
    }
}
