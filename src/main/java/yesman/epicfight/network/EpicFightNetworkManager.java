package yesman.epicfight.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamEncoder;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

public class EpicFightNetworkManager {

    @SuppressWarnings("unchecked")
    public static FriendlyByteBuf encodeObjectToBuffer(StreamEncoder<ByteBuf, ?> encoder, Object value) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        ((StreamEncoder<ByteBuf, Object>)encoder).encode(buf, value);
        return buf;
    }

    public static void sendToServer(CustomPacketPayload message, CustomPacketPayload... others) {
        ClientPlayNetworking.send(message);
        for (CustomPacketPayload other : others) {
            ClientPlayNetworking.send(other);
        }
    }

    public static void sendToAll(MinecraftServer server, CustomPacketPayload message, CustomPacketPayload... others) {
        PlayerLookup.all(server).forEach(player -> sendToPlayer(message, player, others));
    }

    public static void sendToAllPlayerTrackingThisEntity(CustomPacketPayload message, Entity entity, CustomPacketPayload... others) {
        if (entity.level() instanceof ServerLevel) {
            PlayerLookup.tracking(entity).forEach(player -> sendToPlayer(message, player, others));
        }
    }

    public static void sendToPlayer(CustomPacketPayload message, ServerPlayer player, CustomPacketPayload... others) {
        if (player.connection == null) return;
        if (ServerPlayNetworking.canSend(player, message.type())) ServerPlayNetworking.send(player, message);
        for (CustomPacketPayload other : others) {
            if (ServerPlayNetworking.canSend(player, other.type())) ServerPlayNetworking.send(player, other);
        }
    }

    public static void sendToAllPlayerTrackingThisEntityWithSelf(CustomPacketPayload message, ServerPlayer entity, CustomPacketPayload... others) {
        sendToPlayer(message, entity, others);
        if (entity.level() instanceof ServerLevel) {
            PlayerLookup.tracking(entity).stream().filter(player -> player != entity)
                .forEach(player -> sendToPlayer(message, player, others));
        }
    }

    public static void sendToAllPlayerTrackingThisChunkWithSelf(CustomPacketPayload message, ServerLevel serverLevel, ChunkPos chunkPos, CustomPacketPayload... others) {
        PlayerLookup.tracking(serverLevel, chunkPos).forEach(player -> sendToPlayer(message, player, others));
    }

    public static class PayloadBundleBuilder {
        public static PayloadBundleBuilder create() {
            return new PayloadBundleBuilder();
        }

        public static PayloadBundleBuilder beginWith(CustomPacketPayload payload) {
            return new PayloadBundleBuilder().and(payload);
        }

        private final List<CustomPacketPayload> payloads = new ArrayList<> ();

        public PayloadBundleBuilder and(CustomPacketPayload payload) {
            this.payloads.add(payload);
            return this;
        }

        public void send(BiConsumer<CustomPacketPayload, CustomPacketPayload[]> sendTo) {
            if (this.payloads.size() == 1) {
                sendTo.accept(this.payloads.getFirst(), new CustomPacketPayload[0]);
            } else if (!this.payloads.isEmpty()) {
                sendTo.accept(this.payloads.getFirst(), this.payloads.subList(1, this.payloads.size()).toArray(new CustomPacketPayload[0]));
            }
        }
    }
}
