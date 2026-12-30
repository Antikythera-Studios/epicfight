package yesman.epicfight.api.ex_cap.managers;

import com.google.common.collect.Maps;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import org.jetbrains.annotations.ApiStatus;
import yesman.epicfight.api.ex_cap.data.Moveset;
import net.minecraft.resources.Identifier;
import yesman.epicfight.EpicFight;
import yesman.epicfight.api.ex_cap.data.modifier.WeaponModifier;
import yesman.epicfight.api.ex_cap.modules.core.events.ExCapMovesetRegistryEvent;
import yesman.epicfight.registry.EpicFightRegistries;

import java.util.Map;

@ApiStatus.Experimental
public class MovesetManager
{
    private static final Map<Identifier, Moveset.Builder> MOVESETS = Maps.newHashMap();
    private static final Map<Identifier, Moveset.Builder> BUILDER_DECLARED_MOVESETS = Maps.newHashMap();

    public static void acceptEvent(@Deprecated ExCapMovesetRegistryEvent event) {
        acceptEvent(event, Map.of());
    }

    public static void acceptEvent(@Deprecated ExCapMovesetRegistryEvent event, Map<Identifier, JsonElement> definitions) {
        MOVESETS.clear();
        EpicFightRegistries.MOVESETS.entrySet().forEach(entry -> MOVESETS.put(entry.getKey().identifier(), entry.getValue()));
        MOVESETS.putAll(BUILDER_DECLARED_MOVESETS);
        MOVESETS.putAll(event.getMovesets());
        MOVESETS.values().forEach( builder -> EpicFightRegistries.MOVESET_DATA.listElements().forEach(builder::registerCustomData));
        definitions.forEach(MovesetManager::add);
        ModifierManager.modifyMovesets();
    }

    public static void addMoveset(Identifier rl, Moveset.Builder builder)
    {
        BUILDER_DECLARED_MOVESETS.put(rl, builder);
    }

    public static void add(Identifier id, JsonElement jsonElement)
    {
        try {
            Moveset.Builder builder = Moveset.Builder.deserialize(jsonElement);
            EpicFightRegistries.MOVESET_DATA.listElements().forEach(builder::registerCustomData);
            MOVESETS.put(id, builder);
        } catch (JsonParseException e) {
            EpicFight.LOGGER.warn(e.getMessage());
        }
    }

    public static void modifyData(WeaponModifier modifier)
    {
        modifier.movesetCustomData().forEach((id, data) -> {
            var builder = MOVESETS.get(id);
            if (builder != null) {
                builder.addCustomData(data);
            }
        });
    }

    public static Moveset.Builder getBuilder(Identifier id)
    {
        return MOVESETS.get(id);
    }
}
