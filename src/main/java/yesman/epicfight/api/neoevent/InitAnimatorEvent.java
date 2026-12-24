package yesman.epicfight.api.neoevent;

import net.neoforged.bus.api.Event;
import yesman.epicfight.api.animation.Animator;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/// Kept so addons made for older versions still work, new ones use [EpicFightEventHooks.Animation#INIT_ANIMATOR].
@Deprecated
public class InitAnimatorEvent extends Event {
	private final LivingEntityPatch<?> entitypatch;
	private final Animator animator;
	
	public InitAnimatorEvent(LivingEntityPatch<?> entitypatch, Animator animator) {
		this.entitypatch = entitypatch;
		this.animator = animator;
	}
	
	public LivingEntityPatch<?> getEntityPatch() {
		return this.entitypatch;
	}
	
	public Animator getAnimator() {
		return this.animator;
	}
}
