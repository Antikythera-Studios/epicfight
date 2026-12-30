package yesman.epicfight.world.capabilities.entitypatch.boss.enderdragon;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

public abstract class PatchedDragonPhase extends AbstractDragonPhaseInstance {
    protected EnderDragonPatch dragonpatch;

    protected PatchedDragonPhase(EnderDragon dragon) {
        super(dragon);
    }

    private boolean activate() {
        // A saved phase can be loaded by vanilla before the entity patch has joined the level.
        if (!(this.dragon.getPhaseManager() instanceof PhaseManagerPatch)) {
            return false;
        }
        if (this.dragonpatch == null) {
            this.dragonpatch = EpicFightCapabilities.getEntityPatch(this.dragon, EnderDragonPatch.class);
            if (this.dragonpatch == null) {
                return false;
            }
            this.onStart();
        }
        return this.dragon.getPhaseManager().getCurrentPhase() == this;
    }

    @Override
    public final void begin() {
        this.activate();
    }

    @Override
    public final void end() {
        if (this.dragonpatch != null) {
            this.onStop();
            this.dragonpatch = null;
        }
    }

    @Override
    public final void doServerTick(ServerLevel level) {
        if (this.activate()) {
            this.tickServer(level);
        }
    }

    @Override
    public final void doClientTick() {
        if (this.activate()) {
            this.dragon.oFlapTime = .5F;
            this.dragon.flapTime = .5F;
            this.tickClient();
        }
    }

    protected void onStart() {}
    protected void onStop() {}
    protected void tickServer(ServerLevel level) {}
    protected void tickClient() {}

    protected static boolean isValidTarget(LivingEntity entity) {
        return entity.canBeSeenAsEnemy();
    }

    protected boolean isInEndSpikes(LivingEntity entity) {
        var podium = EnderDragonFight.getPodiumLocation(this.dragon.getFightOrigin());
        double dx = entity.getX() - podium.getX();
        double dz = entity.getZ() - podium.getZ();
        return dx * dx + dz * dz < 2000.0D;
    }

    protected List<Player> getPlayersNearbyWithin(double within) {
        if (this.dragon.level() instanceof ServerLevel level) {
            return level.getNearbyPlayers(EnderDragonPatch.DRAGON_TARGETING, this.dragon,
                this.dragon.getBoundingBox().inflate(within));
        }
        return List.of();
    }
}
