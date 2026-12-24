package yesman.epicfight.skill;

import yesman.epicfight.EpicFight;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.function.Predicate;

/// Marks a method of a skill as listener of an event, with the event and a [SkillContainer] as parameters.
/// Kept so addons made for older versions still work, new ones register their events in [Skill#onInitiate].
@Deprecated
@Retention(value = RetentionPolicy.RUNTIME)
@Target(value = ElementType.METHOD)
public @interface SkillEvent {
	/// "epicfight" for the events of Epic Fight, the mod id of the addon for its own events
	String caller() default EpicFight.MODID;
	
	Side side();
	
	/// Higher values are called first
	int priority() default -1;
	
	/// Whether skills that extend this one listen to the event too
	boolean extendable() default true;
	
	/// Whether the method replaces the listener of the skill it extends
	boolean override() default false;
	
	enum Side {
		CLIENT(PlayerPatch::isLogicalClient), SERVER(playerpatch -> !playerpatch.isLogicalClient()), BOTH(playerpatch -> true);
		
		public final Predicate<PlayerPatch<?>> predicate;
		
		Side(Predicate<PlayerPatch<?>> predicate) {
			this.predicate = predicate;
		}
	}
}
