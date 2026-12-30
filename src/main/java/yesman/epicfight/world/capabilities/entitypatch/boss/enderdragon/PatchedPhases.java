package yesman.epicfight.world.capabilities.entitypatch.boss.enderdragon;

import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import yesman.epicfight.mixin.common.EnderDragonPhaseInvoker;

public final class PatchedPhases {
    private PatchedPhases() {}

    // Append in this order so existing save and network phase IDs keep their meaning.
    public static final EnderDragonPhase<DragonFlyingPhase> FLYING =
        EnderDragonPhaseInvoker.epicfight$register(DragonFlyingPhase.class, "Flying");
    public static final EnderDragonPhase<DragonGroundBattlePhase> GROUND_BATTLE =
        EnderDragonPhaseInvoker.epicfight$register(DragonGroundBattlePhase.class, "Ground Battle");
    public static final EnderDragonPhase<DragonLandingPhase> LANDING =
        EnderDragonPhaseInvoker.epicfight$register(DragonLandingPhase.class, "Landing");
    public static final EnderDragonPhase<DragonAirstrikePhase> AIRSTRIKE =
        EnderDragonPhaseInvoker.epicfight$register(DragonAirstrikePhase.class, "Airstrike");
    public static final EnderDragonPhase<DragonCrystalLinkPhase> CRYSTAL_LINK =
        EnderDragonPhaseInvoker.epicfight$register(DragonCrystalLinkPhase.class, "Crystal Link");
    public static final EnderDragonPhase<DragonNeutralizedPhase> NEUTRALIZED =
        EnderDragonPhaseInvoker.epicfight$register(DragonNeutralizedPhase.class, "Neutralized");

    public static void bootstrap() {
        // Initialize phase IDs before vanilla sizes its per-dragon cache.
    }

    static boolean contains(EnderDragonPhase<?> phase) {
        return phase == FLYING || phase == GROUND_BATTLE || phase == LANDING || phase == AIRSTRIKE
            || phase == CRYSTAL_LINK || phase == NEUTRALIZED;
    }
}
