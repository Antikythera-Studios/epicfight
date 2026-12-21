package yesman.epicfight.network.server;

import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import yesman.epicfight.api.utils.ByteBufCodecsExtends;
import yesman.epicfight.network.ManagedCustomPacketPayload;

public record SPMobEffectControl(SPMobEffectControl.Action action, Holder<MobEffect> mobEffect, int entityId, int amplifier, boolean ambient, boolean visible, boolean showIcon) implements ManagedCustomPacketPayload {
	public static final StreamCodec<RegistryFriendlyByteBuf, SPMobEffectControl> STREAM_CODEC = StreamCodec.of(
		(buf, packet) -> {
			ByteBufCodecsExtends.enumCodec(SPMobEffectControl.Action.class).encode(buf, packet.action());
			MobEffect.STREAM_CODEC.encode(buf, packet.mobEffect());
			ByteBufCodecs.INT.encode(buf, packet.entityId());
			ByteBufCodecs.VAR_INT.encode(buf, packet.amplifier());
			ByteBufCodecs.BOOL.encode(buf, packet.ambient());
			ByteBufCodecs.BOOL.encode(buf, packet.visible());
			ByteBufCodecs.BOOL.encode(buf, packet.showIcon());
		},
		buf -> new SPMobEffectControl(
			ByteBufCodecsExtends.enumCodec(SPMobEffectControl.Action.class).decode(buf),
			MobEffect.STREAM_CODEC.decode(buf),
			ByteBufCodecs.INT.decode(buf),
			ByteBufCodecs.VAR_INT.decode(buf),
			ByteBufCodecs.BOOL.decode(buf),
			ByteBufCodecs.BOOL.decode(buf),
			ByteBufCodecs.BOOL.decode(buf)
		)
	);
	
	public SPMobEffectControl(SPMobEffectControl.Action action, Holder<MobEffect> mobEffect, int entityId) {
		this(action, mobEffect, entityId, 0, false, true, true);
	}
	
	public SPMobEffectControl(SPMobEffectControl.Action action, MobEffectInstance mobEffectInstance, int entityId) {
		this(action, mobEffectInstance.getEffect(), entityId, mobEffectInstance.getAmplifier(), mobEffectInstance.isAmbient(), mobEffectInstance.isVisible(), mobEffectInstance.showIcon());
	}
	
	public enum Action {
		ACTIVATE, REMOVE;
	}
}
