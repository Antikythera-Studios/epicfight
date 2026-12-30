package yesman.epicfight.registry.entries;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import yesman.epicfight.EpicFight;
import yesman.epicfight.data.loot.function.SetSkillFunction;
import yesman.epicfight.registry.deferred_shim.DeferredHolderShim;
import yesman.epicfight.registry.deferred_shim.DeferredRegisterShim;

public final class EpicFightLootItemFunctions {
    private EpicFightLootItemFunctions() {}

    public static final DeferredRegisterShim<MapCodec<? extends LootItemFunction>> REGISTRY =
        new DeferredRegisterShim<>(Registries.LOOT_FUNCTION_TYPE, EpicFight.MODID);

    public static final DeferredHolderShim<MapCodec<? extends LootItemFunction>, MapCodec<SetSkillFunction>> SKILLS =
        REGISTRY.register("skillbook_loot_table_modifier", () -> SetSkillFunction.CODEC);
}
