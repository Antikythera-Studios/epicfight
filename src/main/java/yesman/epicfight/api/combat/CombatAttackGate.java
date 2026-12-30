package yesman.epicfight.api.combat;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerPlayer;

/** Lets an equipped item or combat system restrict the start of a normal combo. */
public final class CombatAttackGate {
    public static final Event<Predicate<ServerPlayer>> ALLOW = EventFactory.createArrayBacked(
        Predicate.class, callbacks -> player -> {
            for (var callback : callbacks) {
                if (!callback.test(player)) return false;
            }
            return true;
        });

    private static final Event<Function<ServerPlayer, Consumer<Runnable>>> HIT_CONTEXTS = EventFactory.createArrayBacked(
        Function.class, callbacks -> player -> {
            Consumer<Runnable> chain = Runnable::run;
            for (var factory : callbacks) {
                var previous = chain;
                var wrapper = Objects.requireNonNull(factory.apply(player));
                chain = hit -> previous.accept(() -> wrapper.accept(hit));
            }
            return chain;
        });

    private CombatAttackGate() {}

    /// Provides one synchronous hit wrapper per melee animation, shared by all of its contacts.
    /// The wrapper runs after Epic Fight equips the effective attack hand and before vanilla resolves the hit.
    public static void registerHitContext(Function<ServerPlayer, Consumer<Runnable>> factory) {
        HIT_CONTEXTS.register(factory);
    }

    public static Consumer<Runnable> newHitContext(ServerPlayer player) {
        return HIT_CONTEXTS.invoker().apply(player);
    }

    public static void register(Predicate<ServerPlayer> callback) {
        ALLOW.register(callback);
    }

    public static boolean allows(ServerPlayer player) {
        return ALLOW.invoker().test(player);
    }
}
