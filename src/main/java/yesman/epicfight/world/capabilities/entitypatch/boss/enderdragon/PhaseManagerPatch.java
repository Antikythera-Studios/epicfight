package yesman.epicfight.world.capabilities.entitypatch.boss.enderdragon;

import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhaseManager;
import yesman.epicfight.mixin.common.EnderDragonAccessor;

public class PhaseManagerPatch extends EnderDragonPhaseManager {
    private final boolean initialized;

    private PhaseManagerPatch(EnderDragon dragon) {
        super(dragon);
        this.initialized = true;
    }

    public static void install(EnderDragon dragon) {
        var previous = dragon.getPhaseManager();
        if (previous instanceof PhaseManagerPatch) {
            return;
        }

        var current = previous.getCurrentPhase().getPhase();
        var start = PatchedPhases.contains(current) || current == EnderDragonPhase.DYING ? current : PatchedPhases.FLYING;
        var manager = new PhaseManagerPatch(dragon);
        ((EnderDragonAccessor)dragon).epicfight$setPhaseManager(manager);
        manager.setPhase(start);
    }

    @Override
    public void setPhase(EnderDragonPhase<?> phase) {
        // Vanilla calls this from its constructor to create its initial hovering state.
        if (!this.initialized || PatchedPhases.contains(phase) || phase == EnderDragonPhase.DYING) {
            super.setPhase(phase);
        }
    }
}
