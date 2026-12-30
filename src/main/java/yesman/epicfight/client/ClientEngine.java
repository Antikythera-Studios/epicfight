package yesman.epicfight.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;

import yesman.epicfight.platform.neoforged.common.ModConfigSpec;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.main.AuthenticationHelper;
import yesman.epicfight.network.server.SPPlayUISound;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

import javax.annotation.Nullable;

public class ClientEngine {
    private static ClientEngine instance = new ClientEngine();

    public static ClientEngine getInstance() {
        return instance;
    }

    public Minecraft minecraft;

    private boolean vanillaModelDebuggingMode = false;
    private AuthenticationHelper authenticationHelper = new AuthenticationHelper() {
        @Override
        public void initialize(
            ModConfigSpec.ConfigValue<String> accessToken,
            ModConfigSpec.ConfigValue<String> refreshToken,
            ModConfigSpec.EnumValue<AuthenticationProvider> provider
        ) {
        }

        @Override
        public boolean valid() {
            return false;
        }

        @Override
        public Status status() {
            return Status.OFFLINE_MODE;
        }

        @Override
        public void loadPlayerSkin() {
        }
    };

    public ClientEngine() {
        instance = this;
        this.minecraft = Minecraft.getInstance();
    }

    public boolean switchVanillaModelDebuggingMode() {
        this.vanillaModelDebuggingMode = !this.vanillaModelDebuggingMode;
        return this.vanillaModelDebuggingMode;
    }

    public boolean isVanillaModelDebuggingMode() {
        return this.vanillaModelDebuggingMode;
    }

    public void initAuthHelper(AuthenticationHelper authHelper) {
        this.authenticationHelper = authHelper;
    }

    public AuthenticationHelper getAuthHelper() {
        return this.authenticationHelper;
    }

    public void playUISound(SPPlayUISound msg) {
        SoundInstance soundinstance = SimpleSoundInstance.forUI(msg.sound(), msg.pitch(), msg.volume());

        // Playing a sound twice corrects volume issue...
        Minecraft.getInstance().getSoundManager().play(soundinstance);
        Minecraft.getInstance().getSoundManager().play(soundinstance);
    }

    public boolean isEpicFightMode() {
        LocalPlayerPatch localPlayerPatch = EpicFightCapabilities.getEntityPatch(this.minecraft.player, LocalPlayerPatch.class);

        if (localPlayerPatch == null) {
            return false;
        }

        return localPlayerPatch.isEpicFightMode();
    }
}
