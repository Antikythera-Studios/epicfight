package yesman.epicfight.mixin.legacy;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import yesman.epicfight.api.event.Event;
import yesman.epicfight.api.event.CancelableEvent;
import yesman.epicfight.api.event.CancelableEventHook;
import yesman.epicfight.api.event.subscription.ContextAwareEventSubscription;

/// Brings back the methods that take the old subscription type. They are added here because overloads in [CancelableEventHook]
/// would be picked by every addon that compiles against it.
@Mixin(value = CancelableEventHook.class, remap = false)
public abstract class MixinCancelableEventHook<T extends Event & CancelableEvent> {
	@Shadow
	public abstract void registerContextAwareEvent(ContextAwareEventSubscription<T> subscription, String name, int priority);
	
	public void registerContextAwareEvent(yesman.epicfight.api.event.subscriptions.ContextAwareEventSubscription<T> subscription) {
		this.registerContextAwareEvent((ContextAwareEventSubscription<T>)subscription, subscription.getClass().getName(), 0);
	}
	
	public void registerContextAwareEvent(yesman.epicfight.api.event.subscriptions.ContextAwareEventSubscription<T> subscription, int priority) {
		this.registerContextAwareEvent((ContextAwareEventSubscription<T>)subscription, subscription.getClass().getName(), priority);
	}
	
	public void registerContextAwareEvent(yesman.epicfight.api.event.subscriptions.ContextAwareEventSubscription<T> subscription, String name) {
		this.registerContextAwareEvent((ContextAwareEventSubscription<T>)subscription, name, 0);
	}
	
	public void registerContextAwareEvent(yesman.epicfight.api.event.subscriptions.ContextAwareEventSubscription<T> subscription, String name, int priority) {
		this.registerContextAwareEvent((ContextAwareEventSubscription<T>)subscription, name, priority);
	}
}
