package yesman.epicfight.mixin.legacy;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import yesman.epicfight.api.event.Event;
import yesman.epicfight.api.event.EventHook;
import yesman.epicfight.api.event.subscription.DefaultEventSubscription;

/// Brings back the methods that take the old subscription type. They are added here because overloads in [EventHook]
/// would be picked by every addon that compiles against it.
@Mixin(value = EventHook.class, remap = false)
public abstract class MixinEventHook<T extends Event> {
	@Shadow
	public abstract void registerEvent(DefaultEventSubscription<T> subscription, String name, int priority);
	
	public void registerEvent(yesman.epicfight.api.event.subscriptions.DefaultEventSubscription<T> subscription) {
		this.registerEvent((DefaultEventSubscription<T>)subscription, subscription.getClass().getName(), 0);
	}
	
	public void registerEvent(yesman.epicfight.api.event.subscriptions.DefaultEventSubscription<T> subscription, int priority) {
		this.registerEvent((DefaultEventSubscription<T>)subscription, subscription.getClass().getName(), priority);
	}
	
	public void registerEvent(yesman.epicfight.api.event.subscriptions.DefaultEventSubscription<T> subscription, String name) {
		this.registerEvent((DefaultEventSubscription<T>)subscription, name, 0);
	}
	
	public void registerEvent(yesman.epicfight.api.event.subscriptions.DefaultEventSubscription<T> subscription, String name, int priority) {
		this.registerEvent((DefaultEventSubscription<T>)subscription, name, priority);
	}
}
