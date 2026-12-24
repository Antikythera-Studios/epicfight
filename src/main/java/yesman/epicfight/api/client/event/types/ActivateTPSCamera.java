package yesman.epicfight.api.client.event.types;

import yesman.epicfight.api.client.camera.EpicFightCameraAPI;
import yesman.epicfight.api.event.CancelableEvent;

/// Kept so addons made for older versions still work, new ones use [yesman.epicfight.api.client.event.types.camera.ActivateTPSCamera].
@Deprecated
public class ActivateTPSCamera extends CameraAPIEvent implements CancelableEvent {
    public ActivateTPSCamera(EpicFightCameraAPI cameraApi) {
        super(cameraApi);
    }
}
