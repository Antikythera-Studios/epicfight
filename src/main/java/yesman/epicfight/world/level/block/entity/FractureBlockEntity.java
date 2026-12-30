package yesman.epicfight.world.level.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import yesman.epicfight.api.utils.side.ClientOnly;
import yesman.epicfight.registry.entries.EpicFightBlockEntities;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.world.level.block.FractureBlock;

public class FractureBlockEntity extends BlockEntity {
    private final Vector3f translation = new Vector3f();
    private final Quaternionf rotation = new Quaternionf();
    private BlockState originalBlockState;
    private double bounce;
    private int maxLifeTime;
    private int lifeTime;

    public FractureBlockEntity(BlockPos pos, BlockState state) {
        super(EpicFightBlockEntities.FRACTURE.get(), pos, state);
    }

    public void initialize(BlockState original, Vector3fc translation, Quaternionfc rotation, double bounce, int maxLifeTime) {
        this.originalBlockState = original;
        this.translation.set(translation);
        this.rotation.set(rotation);
        this.bounce = bounce;
        this.maxLifeTime = maxLifeTime;
        this.lifeTime = 0;
    }

    public BlockState getOriginalBlockState() {
        return this.originalBlockState;
    }

    public Vector3fc getTranslate() {
        return this.translation;
    }

    public Quaternionfc getRotation() {
        return this.rotation;
    }

    public double getBouncing() {
        return this.bounce;
    }

    public int getMaxLifeTime() {
        return this.maxLifeTime;
    }

    public int getLifeTime() {
        return this.lifeTime;
    }

    @ClientOnly
    public static void lifeTimeTick(Level level, BlockPos pos, BlockState state, FractureBlockEntity fragment) {
        BlockState original = fragment.originalBlockState;
        if (!level.isClientSide() || original == null || fragment.isRemoved() || level.getBlockEntity(pos) != fragment) {
            return;
        }
        if (original.shouldSpawnTerrainParticles() && fragment.maxLifeTime - fragment.lifeTime < 10) {
            level.addParticle(new BlockParticleOption(EpicFightParticles.GROUND_FRACTURE.get(), original),
                pos.getX(), pos.getY(), pos.getZ(), 0, 0, 0);
        }
        if (++fragment.lifeTime > fragment.maxLifeTime && level.getBlockState(pos) == state) {
            level.setBlock(pos, original, FractureBlock.UPDATE_FLAGS);
        }
    }
}
