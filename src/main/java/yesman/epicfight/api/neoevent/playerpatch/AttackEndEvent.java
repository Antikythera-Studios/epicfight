package yesman.epicfight.api.neoevent.playerpatch;

import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/// Kept so addons made for older versions still work, new ones use [EpicFightEventHooks.Animation#ATTACK_PHASE_END].
@Deprecated
public class AttackEndEvent extends PlayerPatchEvent<ServerPlayerPatch> {
	private AnimationAccessor<? extends AttackAnimation> animation;
	
	public AttackEndEvent(ServerPlayerPatch playerpatch, AnimationAccessor<? extends AttackAnimation> animation) {
		super(playerpatch);
		this.animation = animation;
	}

	public AnimationAccessor<? extends AttackAnimation> getAnimation() {
		return this.animation;
	}
}
