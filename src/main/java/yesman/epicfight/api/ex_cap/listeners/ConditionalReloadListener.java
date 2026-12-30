package yesman.epicfight.api.ex_cap.listeners;

import com.google.gson.JsonElement;
import org.jetbrains.annotations.ApiStatus;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.ex_cap.modules.core.events.ConditionalRegistryEvent;
import yesman.epicfight.api.ex_cap.managers.ConditionalManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.NotNull;
import yesman.epicfight.network.server.SPDatapackSync;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@ApiStatus.Experimental
public class ConditionalReloadListener extends SimpleJsonResourceReloadListener<JsonElement>
{
    public static final String DIRECTORY = "capabilities/weapons/conditionals";
    private static List<CompoundTag> serverDefinitions = List.of();

    public static Stream<CompoundTag> getDataStream() {
        return serverDefinitions.stream().map(CompoundTag::copy);
    }


    public ConditionalReloadListener()
    {
        super(ExtraCodecs.JSON, FileToIdConverter.json(DIRECTORY));
    }

    @Override
    protected void apply(@NotNull Map<Identifier, JsonElement> elementMap, @NotNull ResourceManager resourceManager, @NotNull ProfilerFiller profilerFiller)
    {
        @Deprecated
        ConditionalRegistryEvent event = createEvent();
        ConditionalManager.acceptEvent(event);
        elementMap.forEach(ConditionalManager::add);
        serverDefinitions = SyncedCombatDefinitions.encode(elementMap);
    }

    @Deprecated
    private static ConditionalRegistryEvent createEvent()
    {
        return EpicFightEventHooks.Registry.EX_CAP_CONDITIONAL_REGISTRATION.post(new ConditionalRegistryEvent());
    }

    public static void processServerPacket(SPDatapackSync packet) {
        if (packet.packetType() == SPDatapackSync.PacketType.PROVIDER_CONDITIONAL) {
            @Deprecated
            ConditionalRegistryEvent event = createEvent();
            ConditionalManager.acceptEvent(event);
            SyncedCombatDefinitions.decode(packet).forEach(ConditionalManager::add);
        }
    }
}
