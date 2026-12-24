package yesman.epicfight.api.neoevent.playerpatch;

import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/// Kept so addons made for older versions still work, new ones use [EpicFightEventHooks.Animation#BEGIN].
@Deprecated
public class AnimationBeginEvent extends PlayerPatchEvent<PlayerPatch<?>> {
	private StaticAnimation animation;
	
	public AnimationBeginEvent(PlayerPatch<?> playerpatch, StaticAnimation animation) {
		super(playerpatch);
		
		this.animation = animation;
	}

	public StaticAnimation getAnimation() {
		return this.animation;
	}
}
