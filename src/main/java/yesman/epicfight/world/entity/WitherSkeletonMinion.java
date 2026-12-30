package yesman.epicfight.world.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import yesman.epicfight.registry.entries.EpicFightEntityTypes;

public class WitherSkeletonMinion extends WitherSkeleton {
    private static final String SUMMONER_TAG = "EpicFightSummoner";
    private EntityReference<WitherBoss> summoner;

    public WitherSkeletonMinion(EntityType<? extends WitherSkeletonMinion> type, Level level) {
        super(type, level);
    }

    public WitherSkeletonMinion(Level level, WitherBoss summoner, double x, double y, double z) {
        this(EpicFightEntityTypes.WITHER_SKELETON_MINION.get(), level);
        this.setPos(x, y, z);
        if (summoner != null) {
            this.summoner = EntityReference.of(summoner);
            if (summoner.isAlive() && level.getEntity(summoner.getAlternativeTarget(0)) instanceof LivingEntity target) {
                this.setTarget(target);
            }
        }
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false,
            (target, level) -> !target.getType().builtInRegistryHolder().is(EntityTypeTags.UNDEAD) && target.attackable()));
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (this.summoner != null && source.getEntity() instanceof WitherBoss attacker && this.summoner.matches(attacker)) {
            return false;
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel server) {
            if (this.tickCount > 200 && this.tickCount % 30 == 0) {
                this.hurtServer(server, server.damageSources().wither(), 1.0F);
            }
            WitherBoss owner = EntityReference.get(this.summoner, server, WitherBoss.class);
            if (owner != null && !owner.isAlive()) {
                this.setHealth(0.0F);
            }
        } else {
            this.level().addParticle(ParticleTypes.SMOKE, this.getX() + this.random.nextGaussian() * .3,
                this.getEyeY() + this.random.nextGaussian() * .3, this.getZ() + this.random.nextGaussian() * .3, 0, 0, 0);
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.summoner = EntityReference.read(input, SUMMONER_TAG);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        EntityReference.store(this.summoner, output, SUMMONER_TAG);
    }
}
