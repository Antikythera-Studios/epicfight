package yesman.epicfight.compat.battlearts.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import yesman.epicfight.compat.battlearts.BattleArtsMixinPlugin;

/// Empty, the class is changed by [BattleArtsMixinPlugin#preApply].
@Pseudo
@Mixin(targets = "net.forixaim.battle_arts.initialization.registry.BattleArtsMovesets$Mercenary", remap = false)
public abstract class MixinMercenaryMoveset {
}
