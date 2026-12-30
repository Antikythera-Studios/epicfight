package yesman.epicfight.world.level.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionfc;
import org.joml.Vector3fc;
import yesman.epicfight.registry.entries.EpicFightBlockEntities;
import yesman.epicfight.world.level.block.entity.FractureBlockEntity;

public class FractureBlock extends BaseEntityBlock {
    private static final IntegerProperty LIGHT = IntegerProperty.create("light", 0, 15);
    public static final int UPDATE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    public FractureBlock(Properties properties) {
        super(properties.dynamicShape().noOcclusion().noLootTable().noTerrainParticles()
            .lightLevel(state -> state.getValue(LIGHT)));
        this.registerDefaultState(this.stateDefinition.any().setValue(LIGHT, 0));
    }

    public boolean begin(Level level, BlockPos pos, BlockState original, Vector3fc translation,
                         Quaternionfc rotation, double bounce, int lifeTime) {
        if (!level.isClientSide() || !level.hasChunkAt(pos) || original.getBlock() instanceof FractureBlock
                || original.hasBlockEntity() || level.getBlockState(pos) != original) {
            return false;
        }
        BlockState fracture = this.defaultBlockState().setValue(LIGHT, original.getLightEmission());
        if (!level.setBlock(pos, fracture, UPDATE_FLAGS)) {
            return false;
        }
        if (level.getBlockEntity(pos) instanceof FractureBlockEntity fragment) {
            fragment.initialize(original, translation, rotation, bounce, lifeTime);
            return true;
        }
        if (level.getBlockState(pos) == fracture) {
            level.setBlock(pos, original, UPDATE_FLAGS);
        }
        return false;
    }

    public static BlockState originalState(BlockGetter level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof FractureBlock && level.getBlockEntity(pos) instanceof FractureBlockEntity fragment) {
            BlockState original = fragment.getOriginalBlockState();
            if (original != null) {
                return original;
            }
        }
        return state;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIGHT);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? createTickerHelper(type, EpicFightBlockEntities.FRACTURE.get(), FractureBlockEntity::lifeTimeTick) : null;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FractureBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        BlockState original = originalState(level, pos, state);
        return original == state ? Shapes.empty() : original.getCollisionShape(level, pos, context);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

}
