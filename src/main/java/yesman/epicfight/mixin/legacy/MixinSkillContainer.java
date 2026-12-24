package yesman.epicfight.mixin.legacy;

import org.spongepowered.asm.mixin.Mixin;
import yesman.epicfight.api.neoevent.playerpatch.SkillCastEvent;
import yesman.epicfight.client.events.engine.ControlEngine;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.skill.SkillContainer;

/// Brings back the method that returned the old event, as Java can't have two methods that only differ in what they return.
@Mixin(value = SkillContainer.class, remap = false)
@SuppressWarnings("deprecation")
public abstract class MixinSkillContainer {
	public SkillCastEvent sendCastRequest(LocalPlayerPatch executor, ControlEngine controlEngine) {
		return SkillCastEvent.of(((SkillContainer)(Object)this).sendCastRequest(executor, controlEngine));
	}
}
