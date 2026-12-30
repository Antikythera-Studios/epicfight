package yesman.epicfight.mixin.common;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.commands.Commands;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.core.Registry;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.flag.FeatureFlagSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.api.data.reloader.ItemCapabilityReloadListener;

@Mixin(ReloadableServerResources.class)
public abstract class MixinReloadableServerResources {
    @Unique
    private static final Map<ReloadableServerResources, Runnable> EPICFIGHT_PENDING_ITEMS =
        Collections.synchronizedMap(new WeakHashMap<>());

    @Inject(method = "loadResources", at = @At("RETURN"), cancellable = true)
    private static void epicfight$associateItemData(ResourceManager manager, LayeredRegistryAccess<RegistryLayer> layers,
            List<Registry.PendingTags<?>> tags, FeatureFlagSet flags, Commands.CommandSelection commands,
            PermissionSet permissions, Executor preparation, Executor apply,
            CallbackInfoReturnable<CompletableFuture<ReloadableServerResources>> result) {
        result.setReturnValue(result.getReturnValue().thenApply(resources -> {
            var install = ItemCapabilityReloadListener.capturePending(manager);
            if (install != null) {
                EPICFIGHT_PENDING_ITEMS.put(resources, install);
            }
            return resources;
        }));
    }

    @Inject(method = "updateComponentsAndStaticRegistryTags", at = @At("RETURN"))
    private void epicfight$installItemData(CallbackInfo info) {
        var install = EPICFIGHT_PENDING_ITEMS.remove((ReloadableServerResources)(Object)this);
        if (install != null) install.run();
    }
}
