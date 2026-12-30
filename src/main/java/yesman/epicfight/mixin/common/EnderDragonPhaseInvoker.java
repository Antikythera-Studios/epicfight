package yesman.epicfight.mixin.common;

import net.minecraft.world.entity.boss.enderdragon.phases.DragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(EnderDragonPhase.class)
public interface EnderDragonPhaseInvoker {
    @Invoker("create")
    static <T extends DragonPhaseInstance> EnderDragonPhase<T> epicfight$register(Class<T> implementation, String name) {
        throw new AssertionError("Mixin did not expose the dragon phase registry");
    }
}
