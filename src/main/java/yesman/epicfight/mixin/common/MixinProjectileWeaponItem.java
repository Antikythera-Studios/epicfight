package yesman.epicfight.mixin.common;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.api.event.impl.VanillaPlayerEventHooks;

@Mixin(ProjectileWeaponItem.class)
public abstract class MixinProjectileWeaponItem {
    @Inject(method = "shoot", at = @At("RETURN"))
    private void epicfight$onShot(ServerLevel level, LivingEntity shooter, InteractionHand hand, ItemStack stack,
                                  List<ItemStack> projectiles, float velocity, float inaccuracy, boolean critical,
                                  LivingEntity target, CallbackInfo info) {
        if (shooter instanceof ServerPlayer player && projectiles.stream().anyMatch(projectile -> !projectile.isEmpty())) {
            VanillaPlayerEventHooks.onLooseArrow(player);
        }
    }
}
