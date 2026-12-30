package yesman.epicfight.api.client.input;

import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.client.player.LocalPlayer;

/** Input overrides for items with their own charge or right-click behavior. */
public final class ItemCombatInput {
    private static final Event<BiPredicate<LocalPlayer, BooleanSupplier>> ATTACK = EventFactory.createArrayBacked(
        BiPredicate.class, callbacks -> (player, held) -> {
            for (var callback : callbacks) {
                if (callback.test(player, held)) return true;
            }
            return false;
        });
    private static final Event<Predicate<LocalPlayer>> KEEP_ITEM_USE = EventFactory.createArrayBacked(
        Predicate.class, callbacks -> player -> {
            for (var callback : callbacks) {
                if (callback.test(player)) return true;
            }
            return false;
        });

    private static Predicate<LocalPlayer> battleMode = player -> false;

    private ItemCombatInput() {}

    public static void register(BiPredicate<LocalPlayer, BooleanSupplier> attack, Predicate<LocalPlayer> itemUse) {
        ATTACK.register(attack);
        KEEP_ITEM_USE.register(itemUse);
    }

    public static boolean interceptAttack(LocalPlayer player, BooleanSupplier held) {
        return ATTACK.invoker().test(player, held);
    }

    public static boolean keepsItemUse(LocalPlayer player) {
        return KEEP_ITEM_USE.invoker().test(player);
    }

    public static boolean ownsAttack(LocalPlayer player) {
        return battleMode.test(player);
    }

    public static void setBattleMode(Predicate<LocalPlayer> active) {
        battleMode = active;
    }
}
