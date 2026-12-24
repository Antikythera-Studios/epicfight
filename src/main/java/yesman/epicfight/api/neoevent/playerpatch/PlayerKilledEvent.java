package yesman.epicfight.api.neoevent.playerpatch;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/// Kept so addons made for older versions still work, new ones use [EpicFightEventHooks.Entity#KILL_ENTITY].
@Deprecated
public class PlayerKilledEvent extends PlayerPatchEvent<ServerPlayerPatch> {
	private final LivingEntity killedEntity;
	private final DamageSource damagesource;
	
	public PlayerKilledEvent(ServerPlayerPatch playerpatch, LivingEntity killedEntity, DamageSource damagesource) {
		super(playerpatch);
		
		this.killedEntity = killedEntity;
		this.damagesource = damagesource;
	}
	
	public LivingEntity getKilledEntity() {
		return this.killedEntity;
	}
	
	public DamageSource getDamageSource() {
		return this.damagesource;
	}
}
