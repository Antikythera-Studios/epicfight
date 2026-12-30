package yesman.epicfight.mixin.client;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.api.client.camera.EpicFightCameraAPI;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.network.EpicFightNetworkManager;
import yesman.epicfight.network.client.CPUpdatePlayerInput;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

@Mixin(value = LocalPlayer.class)
public abstract class MixinLocalPlayer extends AbstractClientPlayer {
    // Dummy constructor
    public MixinLocalPlayer(ClientLevel arg1, GameProfile arg2) {
        super(arg1, arg2);
    }

	@Inject(at = @At(value = "FIELD", target = "Lnet/minecraft/client/player/LocalPlayer;lastSentInput:Lnet/minecraft/world/entity/player/Input;", ordinal = 0), method = "sendChanges()V")
	private void epicfight$tick(CallbackInfo callbackInfo) {
		LocalPlayer epicfight$entity = (LocalPlayer)(Object)this;
		LocalPlayerPatch localPlayerPatch = EpicFightCapabilities.getEntityPatch(epicfight$entity, LocalPlayerPatch.class);
		
		if (localPlayerPatch == null) {
			return;
		}

		localPlayerPatch.dx = epicfight$entity.xxa;
		localPlayerPatch.dz = epicfight$entity.zza;
		
		EpicFightNetworkManager.sendToServer(new CPUpdatePlayerInput(epicfight$entity.getId(), epicfight$entity.xxa, epicfight$entity.zza));
	}

    @Override
    public void moveRelative(float amount, Vec3 relative) {
        Vec3 vec3 = EpicFightCameraAPI.getInstance().getRelativeMove(relative, amount);
        this.setDeltaMovement(this.getDeltaMovement().add(vec3));
    }
}
