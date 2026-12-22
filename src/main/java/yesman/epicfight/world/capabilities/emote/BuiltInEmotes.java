package yesman.epicfight.world.capabilities.emote;

import net.minecraft.resources.ResourceKey;
import yesman.epicfight.client.online.cosmetics.Emote;
import yesman.epicfight.main.EpicFightMod;

public interface BuiltInEmotes {
	ResourceKey<Emote> FRUSTRATED = ResourceKey.create(Emote.REGISTRY_KEY, EpicFightMod.identifier("frustrated"));
	ResourceKey<Emote> HOPAK = ResourceKey.create(Emote.REGISTRY_KEY, EpicFightMod.identifier("hopak"));
	ResourceKey<Emote> LAUGH = ResourceKey.create(Emote.REGISTRY_KEY, EpicFightMod.identifier("laugh"));
	ResourceKey<Emote> SALUTE = ResourceKey.create(Emote.REGISTRY_KEY, EpicFightMod.identifier("salute"));
	ResourceKey<Emote> SLIT_THROAT = ResourceKey.create(Emote.REGISTRY_KEY, EpicFightMod.identifier("slit_throat"));
	ResourceKey<Emote> WAVE_HAND = ResourceKey.create(Emote.REGISTRY_KEY, EpicFightMod.identifier("wave_hand"));
}
