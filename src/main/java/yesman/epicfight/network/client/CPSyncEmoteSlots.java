package yesman.epicfight.network.client;

import java.util.function.Supplier;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.emote.PlayerEmoteSlots;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/// Sends the emotes a player picked to the server
public record CPSyncEmoteSlots(CompoundTag emotes) {
	public CPSyncEmoteSlots(PlayerEmoteSlots emoteSlots) {
		this(emoteSlots.getSerialized());
	}
	
	public static CPSyncEmoteSlots fromBytes(FriendlyByteBuf buf) {
		return new CPSyncEmoteSlots(buf.readNbt());
	}
	
	public static void toBytes(CPSyncEmoteSlots msg, FriendlyByteBuf buf) {
		buf.writeNbt(msg.emotes);
	}
	
	public static void handle(CPSyncEmoteSlots msg, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> {
			if (msg.emotes != null) {
				EpicFightCapabilities.getUnparameterizedEntityPatch(ctx.get().getSender(), ServerPlayerPatch.class).ifPresent(playerpatch -> {
					playerpatch.getEmoteSlots().deserialize(msg.emotes, playerpatch.getOriginal().level().registryAccess());
				});
			}
		});
		ctx.get().setPacketHandled(true);
	}
}
