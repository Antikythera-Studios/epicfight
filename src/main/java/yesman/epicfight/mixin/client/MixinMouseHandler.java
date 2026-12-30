package yesman.epicfight.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import yesman.epicfight.client.events.engine.ControlEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import yesman.epicfight.api.client.camera.EpicFightCameraAPI;

@Mixin(value = MouseHandler.class)
public abstract class MixinMouseHandler {
    @WrapOperation(
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"
        ),
        method = "turnPlayer(D)V"
    )
    private void epicfight$turnPlayer(LocalPlayer player, double yRot, double xRot, Operation<Void> originalOperation) {
        if (!EpicFightCameraAPI.getInstance().turnCamera(yRot, xRot)) originalOperation.call(player, yRot, xRot);
    }

    @WrapOperation(method = "onScroll", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/player/Inventory;setSelectedSlot(I)V"))
    private void epicfight$cycleHotbar(Inventory inventory, int slot, Operation<Void> original) {
        if (!ControlEngine.isHotbarCyclingDisabled()) {
            original.call(inventory, slot);
        }
    }
}
