package yesman.epicfight.api.client.event;

import yesman.epicfight.api.client.event.types.*;
import yesman.epicfight.api.event.CancelableEventHook;
import yesman.epicfight.api.event.EventHook;

/// Kept so addons made for older versions still work, new ones use [EpicFightClientEventHooks.Camera].
@Deprecated
public final class EpicFightClientHooks {

    public static final class Camera {
        public static final CancelableEventHook<BuildCameraTransform.Pre> BUILD_TRANSFORM_PRE = CancelableEventHook.createCancelableEventHook();
        public static final EventHook<BuildCameraTransform.Post> BUILD_TRANSFORM_POST = EventHook.createEventHook();
        public static final EventHook<ItemUsedInDecoupledCamera> ITEM_USED_WHEN_DECOUPLED = EventHook.createEventHook();
        public static final EventHook<CoupleTPSCamera> COUPLE_CAMERA = EventHook.createEventHook();
        public static final EventHook<LockOnEvent.Start> LOCK_ON_START = CancelableEventHook.createCancelableEventHook();
        public static final EventHook<LockOnEvent.Tick> LOCK_ON_TICK = EventHook.createEventHook();
        public static final EventHook<LockOnEvent.Release> LOCK_ON_RELEASED = CancelableEventHook.createCancelableEventHook();
        public static final EventHook<ActivateTPSCamera> ACTIVATE_TPS_CAMERA = CancelableEventHook.createCancelableEventHook();
    }

    private EpicFightClientHooks() {
    }
}
