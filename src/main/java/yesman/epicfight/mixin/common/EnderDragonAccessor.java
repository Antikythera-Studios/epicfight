package yesman.epicfight.mixin.common;

import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhaseManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EnderDragon.class)
public interface EnderDragonAccessor {
    @Mutable
    @Accessor("phaseManager")
    void epicfight$setPhaseManager(EnderDragonPhaseManager manager);

    @Accessor("growlTime")
    void epicfight$setGrowlTime(int ticks);
}
