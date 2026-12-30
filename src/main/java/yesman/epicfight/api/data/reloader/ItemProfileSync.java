package yesman.epicfight.api.data.reloader;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.network.server.SPDatapackSync;
import yesman.epicfight.network.server.SPDatapackSync.PacketType;

/** Buffers the item portion of a datapack transfer until all dependencies have arrived. */
final class ItemProfileSync {
    private static final EnumSet<PacketType> ITEM_PACKETS =
        EnumSet.of(PacketType.WEAPON_TYPE, PacketType.ARMOR, PacketType.WEAPON, PacketType.ITEM_KEYWORD);
    private final EnumMap<PacketType, SPDatapackSync> pending = new EnumMap<>(PacketType.class);

    @Nullable Map<PacketType, SPDatapackSync> receive(SPDatapackSync packet) {
        if (!ITEM_PACKETS.contains(packet.packetType())) {
            return null;
        }
        this.pending.put(packet.packetType(), new SPDatapackSync(packet.packetType(), List.copyOf(packet.tags())));
        if (this.pending.size() < ITEM_PACKETS.size()) {
            return null;
        }

        var complete = Map.copyOf(this.pending);
        this.reset();
        return complete;
    }

    void reset() {
        this.pending.clear();
    }

    static CompoundTag encodeItem(Item item, CompoundTag data) {
        var copy = data.copy();
        copy.putString("registry_name", BuiltInRegistries.ITEM.getKey(item).toString());
        copy.putInt("id", Item.getId(item));
        return copy;
    }

    static Optional<Item> decodeItem(CompoundTag data) {
        if (data.contains("registry_name")) {
            return data.getString("registry_name").map(Identifier::tryParse)
                .flatMap(BuiltInRegistries.ITEM::get).map(reference -> reference.value());
        }

        // Older transfers only carried the registry's numeric ID.
        return data.getInt("id").flatMap(BuiltInRegistries.ITEM::get).map(reference -> reference.value());
    }
}
