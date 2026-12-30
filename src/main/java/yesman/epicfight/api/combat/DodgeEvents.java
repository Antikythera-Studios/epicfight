package yesman.epicfight.api.combat;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;

/** Integration hooks for an ordinary dodge. Knockdown recovery and other mobility skills have their own rules. */
public final class DodgeEvents {
    private record Listener(boolean starterRoll, Predicate<ServerPlayer> canDodge, Consumer<ServerPlayer> dodgeStarted) {}

    private static final List<Listener> LISTENERS = new ArrayList<>();

    private DodgeEvents() {}

    /**
     * Register on both physical sides during mod initialization. The integration manages ordinary dodge
     * recovery on the server in place of Epic Fight's stamina cost.
     */
    public static void register(boolean starterRoll, Predicate<ServerPlayer> canDodge, Consumer<ServerPlayer> dodgeStarted) {
        LISTENERS.add(new Listener(starterRoll, Objects.requireNonNull(canDodge), Objects.requireNonNull(dodgeStarted)));
    }

    public static boolean grantsStarterRoll(boolean slotEmpty, boolean knowsDodge) {
        return slotEmpty && !knowsDodge && LISTENERS.stream().anyMatch(Listener::starterRoll);
    }

    public static boolean managesRecovery() {
        return !LISTENERS.isEmpty();
    }

    public static boolean canDodge(ServerPlayer player) {
        for (var listener : LISTENERS) {
            if (!listener.canDodge().test(player)) return false;
        }
        return true;
    }

    public static void dodgeStarted(ServerPlayer player) {
        for (var listener : LISTENERS) {
            listener.dodgeStarted().accept(player);
        }
    }
}
