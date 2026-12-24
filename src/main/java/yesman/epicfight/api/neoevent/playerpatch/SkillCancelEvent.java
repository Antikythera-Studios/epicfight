package yesman.epicfight.api.neoevent.playerpatch;

import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/// Kept so addons made for older versions still work, new ones use [EpicFightEventHooks.Player#CANCEL_SKILL].
@Deprecated
public class SkillCancelEvent extends PlayerPatchEvent<PlayerPatch<?>> {
	private final SkillContainer skillContainer;
	
	public SkillCancelEvent(PlayerPatch<?> playerpatch, SkillContainer skillContainer) {
		super(playerpatch);
		
		this.skillContainer = skillContainer;
	}
	
	public SkillContainer getSkillContainer() {
		return this.skillContainer;
	}
}
