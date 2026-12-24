package yesman.epicfight.api.neoevent;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.ModLoader;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.ApiStatus;
import yesman.epicfight.EpicFight;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.neoevent.playerpatch.*;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/// Forwards the events of [EpicFightEventHooks] to the NeoForge events they replaced, so addons made for them still work.
@ApiStatus.Internal
@SuppressWarnings({"deprecation", "unchecked"})
public final class LegacyEvents {
	/// The NeoForge event being handled right now, which some of the old events hand out.
	private static final ThreadLocal<Event> CURRENT = new ThreadLocal<> ();
	
	/// Runs the task while the old events can find the given NeoForge event.
	public static void during(Event event, Runnable task) {
		Event outer = CURRENT.get();
		CURRENT.set(event);
		
		try {
			task.run();
		} finally {
			CURRENT.set(outer);
		}
	}
	
	public static void register() {
		registerAnimationEvents();
		registerDamageEvents();
		registerEntityEvents();
		registerPlayerEvents();
		registerRegistryEvents();
		registerVanillaEvents();
	}
	
	private static void registerAnimationEvents() {
		EpicFightEventHooks.Animation.BEGIN.registerEvent(event -> {
			if (event.getEntityPatch() instanceof PlayerPatch<?> playerpatch) {
				PlayerPatchEvent.postAndFireSkillListeners(new AnimationBeginEvent(playerpatch, event.getAnimation().get()));
			}
		});
		
		EpicFightEventHooks.Animation.END.registerEvent(event -> {
			if (event.getEntityPatch() instanceof PlayerPatch<?> playerpatch) {
				PlayerPatchEvent.postAndFireSkillListeners(new AnimationEndEvent(playerpatch, event.getAnimation().get(), event.isEnd()));
				
				if (event.isEnd() && playerpatch instanceof ServerPlayerPatch serverplayerpatch && event.getAnimation().get() instanceof AttackAnimation attackAnimation) {
					PlayerPatchEvent.postAndFireSkillListeners(new AttackEndEvent(serverplayerpatch, (AnimationAccessor<? extends AttackAnimation>)attackAnimation.<AttackAnimation>getAccessor()));
				}
			}
		});
		
		EpicFightEventHooks.Animation.ATTACK_PHASE_END.registerEvent(event -> {
			if (event.getEntityPatch() instanceof ServerPlayerPatch playerpatch) {
				PlayerPatchEvent.postAndFireSkillListeners(new AttackPhaseEndEvent(playerpatch, event.getAnimation(), event.getPhase(), event.getPhaseOrder()));
			}
		});
		
		EpicFightEventHooks.Animation.INIT_ANIMATOR.registerEvent(event -> NeoForge.EVENT_BUS.post(new InitAnimatorEvent(event.getEntityPatch(), event.getAnimator())));
		
		EpicFightEventHooks.Animation.START_ACTION.registerEvent(event -> {
			if (event.getEntityPatch() instanceof PlayerPatch<?> playerpatch) {
				StartActionEvent legacy = new StartActionEvent(playerpatch, event.getAnimation());
				legacy.resetActionTick(event.shouldResetActionTick());
				PlayerPatchEvent.postAndFireSkillListeners(legacy);
				event.resetActionTick(legacy.shouldResetActionTick());
			}
		});
	}
	
	private static void registerDamageEvents() {
		EpicFightEventHooks.Entity.DELIVER_DAMAGE_INCOME.registerEvent(event -> {
			if (event.getEntityPatch() instanceof ServerPlayerPatch playerpatch && CURRENT.get() instanceof LivingIncomingDamageEvent source) {
				if (PlayerPatchEvent.postAndFireSkillListeners(new DealDamageEvent.Income(playerpatch, event.getTarget(), event.getDamageSource(), source)).isCanceled()) {
					event.cancel();
				}
			}
		});
		
		EpicFightEventHooks.Entity.DELIVER_DAMAGE_PRE.registerEvent(event -> {
			if (event.getEntityPatch() instanceof ServerPlayerPatch playerpatch && CURRENT.get() instanceof LivingDamageEvent.Pre source) {
				source.setNewDamage(event.getModifiedDamage());
				PlayerPatchEvent.postAndFireSkillListeners(new DealDamageEvent.Pre(playerpatch, event.getTarget(), event.getDamageSource(), source));
				event.setModifiedDamage(source.getNewDamage());
			}
		});
		
		EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST.registerEvent(event -> {
			if (event.getEntityPatch() instanceof ServerPlayerPatch playerpatch && CURRENT.get() instanceof LivingDamageEvent.Post source) {
				PlayerPatchEvent.postAndFireSkillListeners(new DealDamageEvent.Post(playerpatch, event.getTarget(), event.getDamageSource(), source));
			}
		});
		
		EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME.registerEvent(event -> {
			if (event.getEntityPatch() instanceof ServerPlayerPatch playerpatch) {
				TakeDamageEvent.Income legacy = new TakeDamageEvent.Income(playerpatch, event.getDamageSource(), event.getDamage());
				legacy.setResult(event.getResult());
				legacy.setParried(event.isParried());
				PlayerPatchEvent.postAndFireSkillListeners(legacy);
				event.setResult(legacy.getResult());
				event.setParried(legacy.isParried());
				
				if (legacy.isCanceled()) {
					event.cancel();
				}
			}
		});
		
		EpicFightEventHooks.Entity.TAKE_DAMAGE_PRE.registerEvent(event -> {
			if (event.getEntityPatch() instanceof ServerPlayerPatch playerpatch) {
				ValueModifier.ResultCalculator calculator = ValueModifier.calculator();
				PlayerPatchEvent.postAndFireSkillListeners(new TakeDamageEvent.Pre(playerpatch, event.getDamageSource(), calculator, event.getDamage()));
				event.attachValueModifier(calculator);
			}
		});
		
		EpicFightEventHooks.Entity.TAKE_DAMAGE_POST.registerEvent(event -> {
			if (event.getEntityPatch() instanceof ServerPlayerPatch playerpatch) {
				PlayerPatchEvent.postAndFireSkillListeners(new TakeDamageEvent.Post(playerpatch, event.getDamageSource(), event.getDamage()));
			}
		});
		
		EpicFightEventHooks.Entity.MODIFY_ATTACK_DAMAGE.registerEvent(event -> {
			if (event.getEntityPatch() instanceof PlayerPatch<?> playerpatch) {
				ValueModifier.ResultCalculator calculator = ValueModifier.calculator();
				PlayerPatchEvent.postAndFireSkillListeners(new ModifyBaseDamageEvent(playerpatch, event.getBaseDamage(), calculator));
				event.attachValueModifier(calculator);
			}
		});
		
		EpicFightEventHooks.Entity.MODIFY_ATTACK_SPEED.registerEvent(event -> {
			if (event.getEntityPatch() instanceof PlayerPatch<?> playerpatch) {
				event.setAttackSpeed(PlayerPatchEvent.postAndFireSkillListeners(new ModifyAttackSpeedEvent(playerpatch, event.getItemCapability(), event.getAttackSpeed())).getAttackSpeed());
			}
		});
	}
	
	private static void registerEntityEvents() {
		EpicFightEventHooks.Entity.ON_DODGE.registerEvent(event -> {
			if (event.getEntityPatch() instanceof ServerPlayerPatch playerpatch) {
				PlayerPatchEvent.postAndFireSkillListeners(new DodgeSuccessEvent(playerpatch, event.getDamageSource(), event.getLocation()));
			}
		});
		
		EpicFightEventHooks.Entity.HIT_BY_PROJECTILE.registerEvent(event -> {
			if (event.getEntityPatch() instanceof PlayerPatch<?> playerpatch && CURRENT.get() instanceof ProjectileImpactEvent source) {
				if (PlayerPatchEvent.postAndFireSkillListeners(new PatchedProjectileHitEvent(playerpatch, source)).isCanceled()) {
					event.cancel();
				}
			}
		});
		
		EpicFightEventHooks.Entity.KILL_ENTITY.registerEvent(event -> {
			if (event.getEntityPatch() instanceof ServerPlayerPatch playerpatch) {
				PlayerPatchEvent.postAndFireSkillListeners(new PlayerKilledEvent(playerpatch, event.getKilledEntity(), event.getDamageSource()));
			}
		});
		
		EpicFightEventHooks.Entity.ON_STUNNED.registerEvent(event -> {
			if (NeoForge.EVENT_BUS.post(new EntityStunEvent(event.getDamageSource(), event.getEntityPatch(), event.getStunType())).isCanceled()) {
				event.cancel();
			}
		});
		
		EpicFightEventHooks.Entity.ON_REMOVED.registerEvent(event -> NeoForge.EVENT_BUS.post(new EntityRemoveEvent(event.getRemovalReason(), event.getEntityPatch().getOriginal())));
		EpicFightEventHooks.Entity.NBT_LOAD.registerEvent(event -> NeoForge.EVENT_BUS.post(new HandleEntityDataEvent.Load(event.getEntityPatch(), event.getCompound())));
		EpicFightEventHooks.Entity.NBT_SAVE.registerEvent(event -> NeoForge.EVENT_BUS.post(new HandleEntityDataEvent.Save(event.getEntityPatch(), event.getCompound())));
	}
	
	private static void registerPlayerEvents() {
		EpicFightEventHooks.Player.CHANGE_INNATE_SKILL.registerEvent(event -> NeoForge.EVENT_BUS.post(new InnateSkillChangeEvent(event.getPlayerPatch(), event.getFrom(), event.getFromItemCapability(), event.getTo(), event.getToItemCapability(), event.getHand())));
		
		EpicFightEventHooks.Player.COMBO_ATTACK.registerEvent(event -> {
			if (PlayerPatchEvent.postAndFireSkillListeners(new ComboAttackEvent(event.getPlayerPatch())).isCanceled()) {
				event.cancel();
			}
		});
		
		EpicFightEventHooks.Player.MODIFY_COMBO_COUNTER.registerEvent(event -> {
			ComboCounterHandleEvent legacy = new ComboCounterHandleEvent(ComboCounterHandleEvent.Causal.valueOf(event.getCausal().name()), event.getPlayerPatch(), event.getAnimation(), event.getPrevValue(), event.getNextValue());
			PlayerPatchEvent.postAndFireSkillListeners(legacy);
			event.setNextValue(legacy.getNextValue());
			
			if (legacy.isCanceled()) {
				event.cancel();
			}
		});
		
		EpicFightEventHooks.Player.SET_TARGET.registerEvent(event -> {
			if (PlayerPatchEvent.postAndFireSkillListeners(new SetTargetEvent(event.getPlayerPatch(), event.getTarget())).isCanceled()) {
				event.cancel();
			}
		});
		
		EpicFightEventHooks.Player.CANCEL_SKILL.registerEvent(event -> PlayerPatchEvent.postAndFireSkillListeners(new SkillCancelEvent(event.getPlayerPatch(), event.getSkillContainer())));
		
		EpicFightEventHooks.Player.CAST_SKILL.registerEvent(event -> {
			SkillCastEvent legacy = PlayerPatchEvent.postAndFireSkillListeners(SkillCastEvent.of(event));
			event.setSkillExecutable(legacy.isSkillExecutable());
			event.setStateExecutable(legacy.isStateExecutable());
			
			if (legacy.isCanceled()) {
				event.cancel();
			}
		});
		
		EpicFightEventHooks.Player.CONSUME_SKILL.registerEvent(event -> {
			SkillConsumeEvent legacy = PlayerPatchEvent.postAndFireSkillListeners(new SkillConsumeEvent((PlayerPatch<?>)event.getEntityPatch(), event.getSkill(), event.getResourceType(), event.getAmount(), event.getArguments()));
			event.setResourceType(legacy.getResourceType());
			event.setAmount(legacy.getAmount());
			
			if (legacy.isCanceled()) {
				event.cancel();
			}
		});
		
		EpicFightEventHooks.Player.TICK_EPICFIGHT_MODE.registerEvent(event -> {
			if (NeoForge.EVENT_BUS.post(new BattleModeSustainableEvent(event.getPlayerPatch())).isCanceled()) {
				event.cancel();
			}
		});
		
		EpicFightEventHooks.Player.TOGGLE_MODE.registerEvent(event -> {
			if (NeoForge.EVENT_BUS.post(new ChangePlayerModeEvent(event.getPlayerPatch(), event.getPlayerMode())).isCanceled()) {
				event.cancel();
			}
		});
	}
	
	private static void registerRegistryEvents() {
		EpicFightEventHooks.Registry.ENTITY_PATCH.registerEvent(event -> ModLoader.postEvent(new EntityPatchRegistryEvent(event.getTypeEntry())));
		EpicFightEventHooks.Registry.MODIFY_SKILL_BUILDER.registerEvent(event -> ModLoader.postEvent(new BuilderModificationEvent(event.getRegistryName(), event.getSkillBuilder())));
		EpicFightEventHooks.Registry.WEAPON_CAPABILITY_PRESET.registerEvent(event -> ModLoader.postEvent(new WeaponCapabilityPresetRegistryEvent(event.getTypeEntry())));
		EpicFightEventHooks.Registry.SKILLBOOK_LOOT_TABLE.registerEvent(event -> NeoForge.EVENT_BUS.post(new SkillLootTableRegistryEvent(event)));
	}
	
	/// Skills could listen to these NeoForge events with [yesman.epicfight.skill.SkillEvent].
	private static void registerVanillaEvents() {
		NeoForge.EVENT_BUS.addListener(LivingFallEvent.class, event -> fireSkillEvents(event.getEntity(), event));
		NeoForge.EVENT_BUS.addListener(LivingEntityUseItemEvent.Stop.class, event -> fireSkillEvents(event.getEntity(), event));
		NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.RightClickItem.class, event -> fireSkillEvents(event.getEntity(), event));
	}
	
	private static void fireSkillEvents(LivingEntity entity, Event event) {
		if (entity instanceof Player) {
			EpicFightCapabilities.getUnparameterizedEntityPatch(entity, PlayerPatch.class).ifPresent(playerpatch -> playerpatch.getPlayerSkills().fireSkillEvents(EpicFight.MODID, event));
		}
	}
	
	private LegacyEvents() {}
}
