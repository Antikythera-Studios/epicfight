package yesman.epicfight.mixin.common;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.world.capabilities.entitypatch.boss.enderdragon.DragonCrystalLinkPhase;
import yesman.epicfight.world.capabilities.entitypatch.boss.enderdragon.DragonCrystalProtection;

@Mixin(EndCrystal.class)
public abstract class MixinEndCrystal implements DragonCrystalProtection {
    @Unique
    private EnderDragon epicfight$linkedDragon;

    @Override
    public boolean epicfight$isLinked() {
        return this.epicfight$linkedDragon != null && this.epicfight$linkedDragon.isAlive()
            && this.epicfight$linkedDragon.getPhaseManager().getCurrentPhase() instanceof DragonCrystalLinkPhase phase
            && phase.isLinkedTo((EndCrystal)(Object)this);
    }

    @Override
    public void epicfight$link(EnderDragon dragon) {
        this.epicfight$linkedDragon = dragon;
    }

    @Override
    public void epicfight$unlink(EnderDragon dragon) {
        if (this.epicfight$linkedDragon == dragon) {
            this.epicfight$linkedDragon = null;
        }
    }

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void epicfight$protectLinkedCrystal(ServerLevel level, DamageSource source, float damage,
                                               CallbackInfoReturnable<Boolean> result) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && this.epicfight$isLinked()) {
            result.setReturnValue(false);
        }
    }
}
