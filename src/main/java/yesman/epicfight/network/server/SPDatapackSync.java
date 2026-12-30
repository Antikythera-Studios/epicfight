package yesman.epicfight.network.server;

import java.util.ArrayList;
import java.util.List;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import yesman.epicfight.network.ManagedCustomPacketPayload;

public record SPDatapackSync(PacketType packetType, List<CompoundTag> tags) implements ManagedCustomPacketPayload {
    private static final PacketType[] PACKET_TYPES = PacketType.values();
    public static final StreamCodec<ByteBuf, SPDatapackSync> STREAM_CODEC = StreamCodec.of(
        SPDatapackSync::encode, SPDatapackSync::decode);

    private static void encode(ByteBuf buffer, SPDatapackSync packet) {
        buffer.writeInt(packet.packetType().ordinal());
        buffer.writeInt(packet.tags().size());
        packet.tags().forEach(tag -> ByteBufCodecs.COMPOUND_TAG.encode(buffer, tag));
    }

    private static SPDatapackSync decode(ByteBuf buffer) {
        int type = buffer.readInt();
        if (type < 0 || type >= PACKET_TYPES.length) {
            throw new DecoderException("Invalid Epic Fight datapack type: " + type);
        }
        int size = buffer.readInt();
        if (size < 0 || size > buffer.readableBytes()) {
            throw new DecoderException("Invalid Epic Fight datapack entry count: " + size);
        }

        var tags = new ArrayList<CompoundTag>(size);
        for (int index = 0; index < size; index++) {
            tags.add(ByteBufCodecs.COMPOUND_TAG.decode(buffer));
        }
        return new SPDatapackSync(PACKET_TYPES[type], tags);
    }

    public SPDatapackSync(PacketType packetType) {
        this(packetType, new ArrayList<>());
    }


    public void addTag(CompoundTag compound) {
        this.tags.add(compound);
    }

    public enum PacketType {
        ARMOR, WEAPON, MOB, SKILL_PARAMS, WEAPON_TYPE, ITEM_KEYWORD, MANDATORY_RESOURCE_PACK_ANIMATION, RESOURCE_PACK_ANIMATION,
        ITEM_PRESET, MOVESET, PROVIDER_CONDITIONAL, MODIFIER, EX_CAP_INJECTION, EX_CAP_DATA
    }
}
