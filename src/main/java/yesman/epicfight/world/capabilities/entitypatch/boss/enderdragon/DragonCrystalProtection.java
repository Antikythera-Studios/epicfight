package yesman.epicfight.world.capabilities.entitypatch.boss.enderdragon;

import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

public interface DragonCrystalProtection {
    boolean epicfight$isLinked();
    void epicfight$link(EnderDragon dragon);
    void epicfight$unlink(EnderDragon dragon);
}
