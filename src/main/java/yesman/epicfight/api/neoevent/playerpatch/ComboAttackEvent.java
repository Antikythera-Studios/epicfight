package yesman.epicfight.api.neoevent.playerpatch;

import net.neoforged.bus.api.ICancellableEvent;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/// Kept so addons made for older versions still work, new ones use [EpicFightEventHooks.Player#COMBO_ATTACK].
@Deprecated
public class ComboAttackEvent extends PlayerPatchEvent<ServerPlayerPatch> implements ICancellableEvent {
	public ComboAttackEvent(ServerPlayerPatch playerpatch) {
		super(playerpatch);
	}
}
