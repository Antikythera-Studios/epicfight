package yesman.epicfight.platform.fabric.client;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import org.jetbrains.annotations.NotNull;
import yesman.epicfight.platform.client.KeyMappingRegistrar;

public final class FabricKeyMappingRegistrar implements KeyMappingRegistrar {
    @Override
    public void registerKeyMapping(@NotNull final KeyMapping keyMapping) {
        KeyMappingHelper.registerKeyMapping(keyMapping);
    }
}
