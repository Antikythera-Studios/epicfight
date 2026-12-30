package yesman.epicfight.world.gamerule;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

/** Server-authoritative world rule and the values received by each client level. */
final class FabricGameRule<T> {
    private final GameRule<T> key;
    private final Map<Level, T> clientValues = new WeakHashMap<>();

    FabricGameRule(Identifier id, GameRuleCategory category, GameRuleBuilder<T> builder,
                  BiConsumer<MinecraftServer, T> sync) {
        key = builder.category(category).buildAndRegister(id);
        if (sync != null) {
            GameRuleEvents.changeCallback(key).register((value, server) -> sync.accept(server, value));
        }
    }

    GameRule<T> key() {
        return key;
    }

    T get(Level level) {
        if (level instanceof ServerLevel serverLevel) {
            return serverLevel.getGameRules().get(key);
        }

        return clientValues.getOrDefault(level, key.defaultValue());
    }

    void applyFromServer(Level level, T value) {
        if (level.isClientSide()) clientValues.put(level, value);
    }
}
