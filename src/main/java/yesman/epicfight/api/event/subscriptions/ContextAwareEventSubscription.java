package yesman.epicfight.api.event.subscriptions;

import yesman.epicfight.api.event.CancelableEvent;
import yesman.epicfight.api.event.Event;

/// Kept so addons made for older versions still work, new ones use [yesman.epicfight.api.event.subscription.ContextAwareEventSubscription].
@Deprecated
@FunctionalInterface
public interface ContextAwareEventSubscription<T extends Event & CancelableEvent> extends yesman.epicfight.api.event.subscription.ContextAwareEventSubscription<T> {
}
