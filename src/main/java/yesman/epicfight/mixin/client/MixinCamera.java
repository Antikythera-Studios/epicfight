package yesman.epicfight.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import yesman.epicfight.api.client.camera.EpicFightCameraAPI;

@Mixin(Camera.class)
public abstract class MixinCamera {
    @Shadow private boolean detached;

    @WrapOperation(method = "update", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/Camera;alignWithEntity(F)V"))
    private void epicfight$alignWithEntity(Camera camera, float partialTick, Operation<Void> vanilla) {
        var client = Minecraft.getInstance();
        if (camera.entity() != client.player || client.player == null || camera.isPanoramicMode()) {
            vanilla.call(camera, partialTick);
            return;
        }

        // Vanilla computes this inside alignWithEntity, which can be replaced for this frame.
        this.detached = !client.options.getCameraType().isFirstPerson();
        var cameraApi = EpicFightCameraAPI.getInstance();
        var event = cameraApi.setupCamera(camera, partialTick);
        if (event.isCanceled() || !event.isVanillaCameraSetupCanceled()) {
            vanilla.call(camera, partialTick);
            cameraApi.computeCameraAngles(camera, partialTick);
        }

        if (!event.isCanceled()) {
            cameraApi.fireCameraBuildPost(camera, partialTick);
        }
    }
}
