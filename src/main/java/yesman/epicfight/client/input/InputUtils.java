package yesman.epicfight.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;


import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDLScancode;
import yesman.epicfight.api.client.input.InputManager;
import yesman.epicfight.api.client.input.action.InputAction;
import yesman.epicfight.mixin.client.KeyMappingAccessor;
import yesman.epicfight.mixin.client.ClientInputAccessor;

/// Internal utility for simplified input checks.
/// Consumers should avoid calling these methods, as they may break in future versions.
///
/// @see InputManager
@ApiStatus.Internal
public final class InputUtils {
    private InputUtils() {
    }

    /// Gets the [InputConstants.Key] bound to a [KeyMapping].
    /// On Fabric, KeyMapping.getKey() is not available, so we use the accessor mixin.
    public static InputConstants.Key getKey(@NotNull KeyMapping keyMapping) {
        return ((KeyMappingAccessor) keyMapping).epicfight$getKey();
    }

    /// Reads SDL's current key state even while Minecraft has a screen open.
    public static boolean isPhysicalKeyDown(KeyMapping mapping) {
        if (!RenderSystem.isOnRenderThread()) {
            return mapping.isDown();
        }

        InputConstants.Key key = getKey(mapping);
        int code = key.getValue();
        return switch (key.getType()) {
            case KEYBOARD -> code > SDLScancode.SDL_SCANCODE_UNKNOWN && code < SDLScancode.SDL_SCANCODE_COUNT
                && InputConstants.isKeyDown(code);
            case MOUSE -> code >= InputConstants.MOUSE_BUTTON_LEFT && code <= InputConstants.MOUSE_BUTTON_8
                && (SDLMouse.SDL_GetMouseState(null, null) & (1 << (code - 1))) != 0;
        };
    }

    /// Handles firing the [Object.InteractionKeyMappingTriggered] input event for keyboard/mouse actions
    /// and runs the callback only if the event is not canceled.
    public static void runKeyboardMouseEvent(@NotNull InputAction action, @NotNull Runnable handler) {
        final KeyMapping keyMapping = action.keyMapping();

        final InputConstants.Key key = getKey(keyMapping);
        final boolean isMouse = InputConstants.Type.MOUSE == key.getType();

        final int mouseButton = isMouse ? key.getValue() : -1;

        if (checkInteractionKeyUsable(mouseButton, keyMapping)) {
            handler.run();
        }
    }

    public static void sneakingTick(boolean isSneaking, float sneakingSpeedMultiplier) {
        final LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer != null) {
            sneakingTick(localPlayer, isSneaking, sneakingSpeedMultiplier);
        }
    }

    /// Checks if the given key mapping is interaction key (block or entity interaction) and triggers
    /// [Object.InteractionKeyMappingTriggered] event
    public static boolean checkInteractionKeyUsable(int mouseButton, KeyMapping keyMapping) {
        Options option = Minecraft.getInstance().options;

        // On Fabric, Epic Fight's CombatKeyMapping instances are separate objects from
        // the vanilla option key mappings, so these identity checks will be false for
        // Epic Fight's combat keys. This is intentional — Epic Fight handles its own
        // input cancellation via mixins on Minecraft.startAttack / startUseItem.
        // The NeoForge InteractionKeyMappingTriggered event is not needed on Fabric
        // because the cancellation is handled at the Minecraft class level.
        if (
            keyMapping == option.keyAttack ||
                keyMapping == option.keyUse ||
                keyMapping == option.keyPickItem
        ) {
            return false;
        }

        return true;
    }

    /// Resamples the physical movement keys and applies the requested input scale.
    public static void sneakingTick(@NotNull LocalPlayer player, boolean isSneaking, float sneakingSpeedMultiplier) {
        player.input.tick();
        if (isSneaking && !player.isMovingSlowly()) {
            ((ClientInputAccessor) player.input).epicfight$setMoveVector(
                player.input.getMoveVector().scale(sneakingSpeedMultiplier));
        }
    }
}
