package yesman.epicfight.compat.playeranimator;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.world.entity.Avatar;
import yesman.epicfight.EpicFight;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.render.ValidatePlayerModelEvent;
import yesman.epicfight.compat.ICompatModule;

public class PlayerAnimatorCompat implements ICompatModule {
    private MethodHandle animationsActive;
    private boolean reportedFailure;

    @Override
    public void onInitialize() {}

    @Override
    public void onInitializeServer() {}

    @Override
    public void onInitializeClient() {
        try {
            var api = Class.forName("com.zigythebird.playeranim.api.PlayerAnimationAccess");
            var manager = api.getMethod("getPlayerAnimManager", Avatar.class);
            var lookup = MethodHandles.publicLookup();
            var active = lookup.findVirtual(manager.getReturnType(), "isActive", MethodType.methodType(boolean.class));
            this.animationsActive = MethodHandles.filterReturnValue(lookup.unreflect(manager), active);
            EpicFightClientEventHooks.Render.VALIDATE_PLAYER_MODEL_TO_RENDER.registerEvent(this::renderEvent);
        } catch (ReflectiveOperationException | LinkageError failure) {
            EpicFight.LOGGER.warn("Player Animation Library client API is unavailable", failure);
        }
    }

    @Override
    public void onInitializeClientServer() {}

    private void renderEvent(ValidatePlayerModelEvent event) {
        var patch = event.getPlayerPatch();
        if (patch.isEpicFightMode()) {
            return;
        }
        var player = patch.getClientAnimator().getPlayerFor(null);
        if (player != null && player.getRealAnimation() != null && player.getRealAnimation().get().isMainFrameAnimation()) {
            return;
        }

        try {
            if ((boolean) this.animationsActive.invokeExact((Avatar) patch.getOriginal())) {
                event.setShouldRender(false);
            }
        } catch (RuntimeException | LinkageError failure) {
            if (!this.reportedFailure) {
                this.reportedFailure = true;
                EpicFight.LOGGER.warn("Could not read the player's external animation state", failure);
            }
        } catch (Throwable failure) {
            throw new IllegalStateException("Could not read the player's external animation state", failure);
        }
    }
}
