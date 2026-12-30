package yesman.epicfight.world.capabilities.entitypatch.boss.enderdragon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.mixin.common.EnderDragonAccessor;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.registry.entries.EpicFightSounds;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

public class DragonCrystalLinkPhase extends PatchedDragonPhase {
    public static final float STUN_SHIELD_AMOUNT = 20.0F;
    public static final int CHARGING_TICK = 158;
    private int absorbCount;
    private EndCrystal absorbingCrystal;

    public DragonCrystalLinkPhase(EnderDragon dragon) {
        super(dragon);
    }

    @Override
    protected void onStart() {
        this.absorbCount = CHARGING_TICK;
        this.absorbingCrystal = this.findCrystal();

        if (this.dragon.level() instanceof ServerLevel) {
            if (this.absorbingCrystal == null) {
                this.dragon.getPhaseManager().setPhase(PatchedPhases.GROUND_BATTLE);
                return;
            }
            ((DragonCrystalProtection)this.absorbingCrystal).epicfight$link(this.dragon);
            int additionalPlayers = Math.max(0, this.getPlayersNearbyWithin(100).size() - 1);
            float shield = STUN_SHIELD_AMOUNT + 15.0F * additionalPlayers;
            this.dragonpatch.setMaxStunShield(shield);
            this.dragonpatch.setStunShield(shield);
        } else {
            this.dragon.level().playLocalSound(this.dragon.getX(), this.dragon.getY(), this.dragon.getZ(),
                EpicFightSounds.ENDER_DRAGON_CRYSTAL_LINK.get(), this.dragon.getSoundSource(), 10.0F, 1.0F, false);
            this.spawnForceField();
        }
        this.dragonpatch.setGroundPhase();
        this.dragonpatch.getAnimator().playAnimation(Animations.DRAGON_CRYSTAL_LINK, 0.0F);
    }

    private EndCrystal findCrystal() {
        var podium = EnderDragonFight.getPodiumLocation(this.dragon.getFightOrigin());
        EndCrystal nearest = null;
        double distance = Double.POSITIVE_INFINITY;
        for (EndCrystal crystal : this.dragon.level().getEntitiesOfClass(EndCrystal.class, new AABB(podium).inflate(500))) {
            if (crystal.isRemoved() || crystal.isPermanentlyInvulnerable()
                    || ((DragonCrystalProtection)crystal).epicfight$isLinked()) {
                continue;
            }
            double candidateDistance = crystal.distanceToSqr(this.dragon);
            if (candidateDistance < distance) {
                distance = candidateDistance;
                nearest = crystal;
            }
        }
        return nearest;
    }

    private void spawnForceField() {
        Vec3 correction = this.dragon.getLookAngle().multiply(2.0D, 0, 2.0D).subtract(0, 2.0D, 0);
        Vec3 spawn = this.dragon.position().subtract(correction);
        double owner = Double.longBitsToDouble(this.dragon.getId());
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 2; z++) {
                this.dragon.level().addAlwaysVisibleParticle(EpicFightParticles.FORCE_FIELD.get(), spawn.x, spawn.y, spawn.z,
                    -45.0D + 90.0D * x, owner, 90.0D * z);
            }
        }
    }

    @Override
    protected void onStop() {
        EndCrystal crystal = this.absorbingCrystal;
        this.absorbingCrystal = null;
        this.dragon.nearestCrystal = null;
        this.absorbCount = 0;
        if (this.dragon.level() instanceof ServerLevel level) {
            if (crystal != null) {
                ((DragonCrystalProtection)crystal).epicfight$unlink(this.dragon);
                if (!crystal.isRemoved()) {
                    var pos = crystal.blockPosition();
                    level.explode(null, pos.getX(), pos.getY(), pos.getZ(), 6.0F, Level.ExplosionInteraction.BLOCK);
                }
            }
            this.dragonpatch.setStunShield(0.0F);
        }
    }

    @Override
    public float onHurt(DamageSource source, float amount) {
        if (this.dragonpatch != null && source instanceof EpicFightDamageSource epicSource) {
            this.dragonpatch.setStunShield(this.dragonpatch.getStunShield() - epicSource.calculateImpact());
        }
        return amount;
    }

    @Override
    protected void tickClient() {
        ((EnderDragonAccessor)this.dragon).epicfight$setGrowlTime(200);
        this.absorbCount--;
        if (this.absorbingCrystal == null && this.absorbCount > 0 && this.absorbCount % 10 == 0) {
            this.absorbingCrystal = this.findCrystal();
        }
        this.dragon.nearestCrystal = this.absorbingCrystal;
    }

    @Override
    protected void tickServer(ServerLevel level) {
        if (this.absorbingCrystal == null || this.absorbingCrystal.isRemoved()) {
            this.dragon.getPhaseManager().setPhase(PatchedPhases.GROUND_BATTLE);
            return;
        }

        this.dragon.ambientSoundTime = 0;
        if (--this.absorbCount > 0) {
            this.dragon.heal(.5F);
        } else {
            this.dragon.getPhaseManager().setPhase(PatchedPhases.GROUND_BATTLE);
        }
    }

    public boolean isLinkedTo(EndCrystal crystal) {
        return this.absorbingCrystal == crystal;
    }

    public int getChargingCount() {
        return this.absorbCount;
    }

    @Override
    public boolean isSitting() {
        return true;
    }

    @Override
    public EnderDragonPhase<DragonCrystalLinkPhase> getPhase() {
        return PatchedPhases.CRYSTAL_LINK;
    }
}
