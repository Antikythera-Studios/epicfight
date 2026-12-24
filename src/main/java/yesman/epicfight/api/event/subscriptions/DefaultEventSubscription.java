package yesman.epicfight.api.event.subscriptions;

import yesman.epicfight.api.event.Event;

/// Kept so addons made for older versions still work, new ones use [yesman.epicfight.api.event.subscription.DefaultEventSubscription].
@Deprecated
@FunctionalInterface
public interface DefaultEventSubscription<T extends Event> extends yesman.epicfight.api.event.subscription.DefaultEventSubscription<T> {
}
