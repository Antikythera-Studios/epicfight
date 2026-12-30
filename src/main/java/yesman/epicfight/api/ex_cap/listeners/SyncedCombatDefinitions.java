package yesman.epicfight.api.ex_cap.listeners;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import yesman.epicfight.EpicFight;
import yesman.epicfight.network.server.SPDatapackSync;

final class SyncedCombatDefinitions {
    private SyncedCombatDefinitions() {}

    static List<CompoundTag> encode(Map<Identifier, JsonElement> definitions) {
        return definitions.entrySet().stream().sorted(Map.Entry.comparingByKey()).map(entry -> {
            var tag = new CompoundTag();
            tag.putString("registry_name", entry.getKey().toString());
            tag.putString("definition", entry.getValue().toString());
            return tag;
        }).toList();
    }

    static Map<Identifier, JsonElement> decode(SPDatapackSync packet) {
        var definitions = new LinkedHashMap<Identifier, JsonElement>();
        for (CompoundTag tag : packet.tags()) {
            var id = tag.getString("registry_name").map(Identifier::tryParse).orElse(null);
            var definition = tag.getString("definition").orElse(null);
            if (id == null || definition == null) {
                EpicFight.LOGGER.warn("Missing name or definition in Epic Fight {} transfer", packet.packetType());
                continue;
            }

            try {
                definitions.put(id, JsonParser.parseString(definition));
            } catch (JsonParseException exception) {
                EpicFight.LOGGER.warn("Invalid Epic Fight {} definition {}: {}", packet.packetType(), id, exception.getMessage());
            }
        }
        return definitions;
    }
}
