package yesman.epicfight.api.client.neoevent;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import net.minecraft.client.player.Input;
import yesman.epicfight.api.client.input.PlayerInputState;
import yesman.epicfight.api.client.input.InputManager;
import yesman.epicfight.client.input.InputUtils;
import yesman.epicfight.api.neoevent.playerpatch.PlayerPatchEvent;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;

/// Kept so addons made for older versions still work, new ones use [EpicFightClientEventHooks.Control#MAPPED_MOVEMENT_INPUT_UPDATE].
@Deprecated
public class MappedMovementInputUpdateEvent extends PlayerPatchEvent<LocalPlayerPatch> {
    @SuppressWarnings("DeprecatedIsStillUsed")
    @NotNull
    @Deprecated
    private final Input movementInput;
    
    @Nullable
    private final PlayerInputState inputState;
    
    @Deprecated
    @ApiStatus.Internal
    public MappedMovementInputUpdateEvent(LocalPlayerPatch playerPatch, @NotNull Input input) {
        super(playerPatch);
        this.movementInput = input;
        this.inputState = null;
    }
    
    @ApiStatus.Internal
    public MappedMovementInputUpdateEvent(LocalPlayerPatch playerPatch, @NotNull PlayerInputState inputState) {
        super(playerPatch);
        this.inputState = inputState;
        this.movementInput = playerPatch.getOriginal().input;
    }
    
    @Deprecated
    public @NotNull Input getMovementInput() {
        return this.movementInput;
    }
    
    @NotNull
    public PlayerInputState getInputState() {
        if (inputState == null) {
            return InputManager.getInputState(movementInput);
        }
        return inputState;
    }
    
    @ApiStatus.Experimental
    public void sneakingTick(boolean isSneaking, float sneakingSpeedMultiplier) {
        InputUtils.sneakingTick(isSneaking, sneakingSpeedMultiplier);
    }
}
