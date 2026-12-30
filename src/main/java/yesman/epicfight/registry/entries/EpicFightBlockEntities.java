package yesman.epicfight.registry.entries;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import yesman.epicfight.EpicFight;
import yesman.epicfight.registry.deferred_shim.DeferredHolderShim;
import yesman.epicfight.registry.deferred_shim.DeferredRegisterShim;
import yesman.epicfight.world.level.block.entity.FractureBlockEntity;

public final class EpicFightBlockEntities {
    private EpicFightBlockEntities() {}

    public static final DeferredRegisterShim<BlockEntityType<?>> REGISTRY =
        new DeferredRegisterShim<>(Registries.BLOCK_ENTITY_TYPE, EpicFight.MODID);

    public static final DeferredHolderShim<BlockEntityType<?>, BlockEntityType<FractureBlockEntity>> FRACTURE =
        REGISTRY.register("fracture_block", () ->
            FabricBlockEntityTypeBuilder.create(FractureBlockEntity::new, EpicFightBlocks.FRACTURE.get()).build());
}
