package yesman.epicfight.api.neoevent.playerpatch;

import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/// Kept so addons made for older versions still work, new ones use [EpicFightEventHooks.Entity#MODIFY_ATTACK_DAMAGE].
@Deprecated
public class ModifyBaseDamageEvent extends PlayerPatchEvent<PlayerPatch<?>> {
	private ValueModifier.ResultCalculator modifiedDamageCalculator;
	private final float baseDamage;
	
	public ModifyBaseDamageEvent(PlayerPatch<?> playerpatch, float damage, ValueModifier.ResultCalculator modifiedDamageCalculator) {
		super(playerpatch);
		
		this.baseDamage = damage;
		this.modifiedDamageCalculator = modifiedDamageCalculator;
	}
	
	public float getBaseDamage() {
		return this.baseDamage;
	}
	
	public void attachValueModifier(ValueModifier modifier) {
		this.modifiedDamageCalculator.attach(modifier);
	}
	
	public float calculateModifiedDamage() {
		return this.modifiedDamageCalculator.getResult(this.baseDamage);
	}
}
