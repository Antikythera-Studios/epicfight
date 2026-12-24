package yesman.epicfight.api.neoevent;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

/// Kept so addons made for older versions still work, new ones use [EpicFightEventHooks.Player#CHANGE_INNATE_SKILL].
@Deprecated
public class InnateSkillChangeEvent extends Event {
	private final ServerPlayerPatch playerpatch;
	private final ItemStack from;
	private final ItemStack to;
	private final CapabilityItem fromItemCapability;
	private final CapabilityItem toItemCapability;
	private final InteractionHand hand;
	
	public InnateSkillChangeEvent(ServerPlayerPatch playerpatch, ItemStack from, CapabilityItem fromItemCapability, ItemStack to, CapabilityItem toItemCapability, InteractionHand hand) {
		this.playerpatch = playerpatch;
		this.from = from;
		this.to = to;
		this.fromItemCapability = fromItemCapability;
		this.toItemCapability = toItemCapability;
		this.hand = hand;
	}
	
	public ServerPlayerPatch getPlayerPatch() {
		return this.playerpatch;
	}
	
	public ItemStack getFrom() {
		return this.from;
	}
	
	public ItemStack getTo() {
		return this.to;
	}
	
	public CapabilityItem getFromItemCapability() {
		return this.fromItemCapability;
	}
	
	public CapabilityItem getToItemCapability() {
		return this.toItemCapability;
	}
	
	public InteractionHand getHand() {
		return this.hand;
	}
}
