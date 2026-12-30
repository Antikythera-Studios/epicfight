package yesman.epicfight.skill.dodge;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.client.camera.EpicFightCameraAPI;
import yesman.epicfight.api.client.input.InputManager;
import yesman.epicfight.api.client.input.MovementDirection;
import yesman.epicfight.api.combat.DodgeEvents;
import yesman.epicfight.api.event.types.player.SkillCastEvent;
import yesman.epicfight.client.events.engine.ControlEngine;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.registry.entries.EpicFightMovesetData;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillBuilder;
import yesman.epicfight.skill.SkillCategories;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.WeaponCapability;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

public class DodgeSkill extends Skill {
	public static class Builder<B extends DodgeSkill.Builder<B>> extends SkillBuilder<B> {
		protected AnimationAccessor<? extends StaticAnimation>[] animations;
		
		public Builder(Function<B, ? extends DodgeSkill> constructor) {
			super(constructor);
		}
		
		@SuppressWarnings("unchecked")
		@SafeVarargs
		public final B setAnimations(AnimationAccessor<? extends StaticAnimation>... animations) {
			this.animations = animations;
			return (B)this;
		}
	}
	
	public static <B extends DodgeSkill.Builder<B>> B createDodgeBuilder(Function<B, ? extends DodgeSkill> constructor) {
		return (B)new DodgeSkill.Builder<> (constructor).setCategory(SkillCategories.DODGE).setActivateType(ActivateType.ONE_SHOT).setResource(Resource.STAMINA);
	}
	
	protected final AnimationAccessor<? extends StaticAnimation>[] animations;
	
	public DodgeSkill(DodgeSkill.Builder<?> builder) {
		super(builder);
		
		this.animations = builder.animations;
	}
	
	@Override
	public void gatherArguments(SkillContainer container, ControlEngine controlEngine, CompoundTag arguments) {
		LocalPlayerPatch executor = container.getClientExecutor();
		LocalPlayer localPlayer = executor.getOriginal();
		
        final MovementDirection movementDirection = MovementDirection.fromInputState(InputManager.getInputState(localPlayer.input));
        float yRot = EpicFightCameraAPI.getInstance().getForwardYRot();
        this.setDirectionArguments(arguments, movementDirection.vertical(), movementDirection.horizontal(), yRot);
	}

    protected void setDirectionArguments(CompoundTag arguments, int vertical, int horizontal, float yaw) {
        float directionYaw = Mth.wrapDegrees(yaw - 90 * horizontal * (1 - Math.abs(vertical)) - 45 * vertical * horizontal);
        arguments.putInt("direction", vertical >= 0 ? 0 : 1);
        arguments.putFloat("yRot", directionYaw);
    }
	
	public List<Object> getTooltipArgsOfScreen(List<Object> list) {
		list.add(ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(this.consumption));
		return list;
	}
	
    @Override
    public boolean acceptsCastArguments(CompoundTag args) {
        if (args == null) return false;
        int direction = args.getIntOr("direction", -1);
        return direction >= 0 && direction < this.animations.length
            && Float.isFinite(args.getFloatOr("yRot", Float.NaN));
    }

    @Override
    public boolean resourcePredicate(PlayerPatch<?> executor, SkillCastEvent event) {
        if (event.getSkillContainer().getSlot() == SkillSlots.DODGE && DodgeEvents.managesRecovery()) {
            return executor.consumeForSkill(this, Resource.NONE, 0.0F, false, event.getArguments());
        }
        return super.resourcePredicate(executor, event);
    }

    @Override
    public void executeOnServer(SkillContainer skillContainer, CompoundTag args) {
        if (!this.acceptsCastArguments(args)) return;
        int direction = args.getIntOr("direction", -1);
        float yaw = args.getFloatOr("yRot", 0);

		super.executeOnServer(skillContainer, args);
		
		ServerPlayerPatch executor = skillContainer.getServerExecutor();
		AnimationAccessor<? extends StaticAnimation> animation = this.animations[direction];
		CapabilityItem item = executor.getHoldingItemCapability(InteractionHand.MAIN_HAND);
		if (item instanceof WeaponCapability weaponCapability) {
			var moveset = weaponCapability.getCurrentSet(executor);
			if (moveset != null) {
				BiFunction<SkillContainer, CompoundTag, AnimationAccessor<? extends StaticAnimation>> override =
					moveset.getCustomData(EpicFightMovesetData.DODGE_ANIMATION);
				if (override != null) {
					var replacement = override.apply(skillContainer, args);
					if (replacement != null) animation = replacement;
				}
			}
		}

		executor.playAnimationSynchronized(animation, 0);
		executor.setModelYRot(Mth.wrapDegrees(yaw), true);
        if (skillContainer.getSlot() == SkillSlots.DODGE) DodgeEvents.dodgeStarted(executor.getOriginal());
	}
	
	@Override
	public boolean isExecutableState(PlayerPatch<?> executor) {
        if (!executor.isEpicFightMode()) return false;
        if (executor.getOriginal() instanceof ServerPlayer player && !DodgeEvents.canDodge(player)) return false;

		EntityState playerState = executor.getEntityState();
		// Strictly require onGround() rather than the laxer isInAir() check; isInAir() is true only for
		// elytra-flying or the FALL motion, so a player mid-jump (JUMP motion) would otherwise slip
		// through and dodge in the air. The skill running off a ledge into a fall is still allowed
		// because we only check at cast time.
		return executor.getOriginal().onGround()
			&& playerState.canUseSkill()
			&& !executor.getOriginal().isInWater()
			&& !executor.getOriginal().onClimbable()
			&& executor.getOriginal().getVehicle() == null;
	}
}
