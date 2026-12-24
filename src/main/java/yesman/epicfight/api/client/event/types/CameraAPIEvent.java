package yesman.epicfight.api.client.event.types;

import yesman.epicfight.api.client.camera.EpicFightCameraAPI;
import yesman.epicfight.api.event.Event;

/// Kept so addons made for older versions still work, new ones use [yesman.epicfight.api.client.event.types.camera.CameraAPIEvent].
@Deprecated
public abstract class CameraAPIEvent extends Event {
    private final EpicFightCameraAPI cameraApi;

    public CameraAPIEvent(EpicFightCameraAPI cameraApi) {
        this.cameraApi = cameraApi;
    }

    public final EpicFightCameraAPI getCameraApi() {
        return this.cameraApi;
    }
}
