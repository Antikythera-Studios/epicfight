package yesman.epicfight.world.capabilities.entitypatch.player;

import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import org.jetbrains.annotations.ApiStatus;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.Saddleable;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.Animator;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.forgeevent.BattleModeSustainableEvent;
import yesman.epicfight.api.forgeevent.ChangePlayerModeEvent;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.gameasset.EpicFightSkills;
import yesman.epicfight.skill.BasicAttack;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlot;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.skill.modules.ChargeableSkill;
import yesman.epicfight.skill.modules.HoldableSkill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.Faction;
import yesman.epicfight.world.capabilities.entitypatch.Factions;
import yesman.epicfight.world.capabilities.emote.PlayerEmoteSlots;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.WeaponCapability;
import yesman.epicfight.world.capabilities.skill.CapabilitySkill;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;
import yesman.epicfight.world.damagesource.EpicFightDamageSources;
import yesman.epicfight.world.damagesource.StunType;
import yesman.epicfight.world.entity.ai.attribute.EpicFightAttributes;
import yesman.epicfight.world.entity.eventlistener.FallEvent;
import yesman.epicfight.world.entity.eventlistener.ModifyAttackSpeedEvent;
import yesman.epicfight.world.entity.eventlistener.ModifyBaseDamageEvent;
import yesman.epicfight.world.entity.eventlistener.PlayerEventListener;
import yesman.epicfight.world.entity.eventlistener.PlayerEventListener.EventType;
import yesman.epicfight.world.entity.eventlistener.SkillConsumeEvent;
import yesman.epicfight.world.gamerule.EpicFightGameRules;

public abstract class PlayerPatch<T extends Player> extends LivingEntityPatch<T> {
	public static EntityDataAccessor<Float> STAMINA;
	
	public static void initPlayerDataAccessor() {
		STAMINA = SynchedEntityData.defineId(Player.class, EntityDataSerializers.FLOAT);
	}
	
	public static void createSyncedEntityData(LivingEntity livingentity) {
		livingentity.getEntityData().define(STAMINA, 0.0F);
	}
	
	protected static final UUID PLAYER_EVENT_UUID = UUID.fromString("e6beeac4-77d2-11eb-9439-0242ac130002");
	protected static final float PLAYER_SCALE = 0.9375F;
	protected PlayerEventListener eventListeners;
	protected PlayerMode playerMode = PlayerMode.VANILLA;
	protected boolean battleModeRestricted;
	
	protected float modelYRotO;
	protected float modelYRot;
	protected boolean useModelYRot;
	protected int tickSinceLastAction;
	protected int sprintTickCount;
	private final PlayerEmoteSlots emoteSlots = new PlayerEmoteSlots();
	protected int staminaRegenAwaitTicks;
	protected int lastChargingTick;
	protected int chargingAmount;
	protected HoldableSkill holdingSkill;
	
	// Manage the previous position here because playerpatch#tick called before entity#travel method.
	protected double xo;
	protected double yo;
	protected double zo;
	
	// Manage the player's horizontal delta movement here instead of directly modifying entity#xxa, entity#zza (it causes potential issues in terms of mod compatibility)
	public double dx;
	public double dz;
	
	private static final int HAND_SWAP_TICKS = 2;
	
	private boolean mirrorMode;
	private boolean mirrorModeDelayed;
	private boolean mirrorModeInitialized;
	private boolean evaluatingMirrorMode;
	private boolean handItemsSwapped;
	private ItemStack checkedMainHandItem = ItemStack.EMPTY;
	private ItemStack checkedOffHandItem = ItemStack.EMPTY;
	private ItemStack previousMainHandItem = ItemStack.EMPTY;
	private ItemStack previousOffHandItem = ItemStack.EMPTY;
	private int handItemsChangedTick;
	
	public PlayerPatch() {
		this.eventListeners = new PlayerEventListener(this);
	}
	
	@Override
	public void onJoinWorld(T entity, EntityJoinLevelEvent event) {
		super.onJoinWorld(entity, event);
		
		CapabilitySkill skillCapability = this.getSkillCapability();
		skillCapability.getSkillContainerFor(SkillSlots.BASIC_ATTACK).setSkill(EpicFightSkills.BASIC_ATTACK);
		skillCapability.getSkillContainerFor(SkillSlots.KNOCKDOWN_WAKEUP).setSkill(EpicFightSkills.KNOCKDOWN_WAKEUP);
		
		this.tickSinceLastAction = 0;
		this.staminaRegenAwaitTicks = 30;
	}
	
	@Override
	public void initAnimator(Animator animator) {
		super.initAnimator(animator);
		
		/* Living Animations */
		animator.addLivingAnimation(LivingMotions.IDLE, Animations.BIPED_IDLE);
		animator.addLivingAnimation(LivingMotions.WALK, Animations.BIPED_WALK);
		animator.addLivingAnimation(LivingMotions.RUN, Animations.BIPED_RUN);
		animator.addLivingAnimation(LivingMotions.SNEAK, Animations.BIPED_SNEAK);
		animator.addLivingAnimation(LivingMotions.SWIM, Animations.BIPED_SWIM);
		animator.addLivingAnimation(LivingMotions.FLOAT, Animations.BIPED_FLOAT);
		animator.addLivingAnimation(LivingMotions.KNEEL, Animations.BIPED_KNEEL);
		animator.addLivingAnimation(LivingMotions.FALL, Animations.BIPED_FALL);
		animator.addLivingAnimation(LivingMotions.MOUNT, Animations.BIPED_MOUNT);
		animator.addLivingAnimation(LivingMotions.SIT, Animations.BIPED_SIT);
		animator.addLivingAnimation(LivingMotions.FLY, Animations.BIPED_FLYING);
		animator.addLivingAnimation(LivingMotions.DEATH, Animations.BIPED_DEATH);
		animator.addLivingAnimation(LivingMotions.JUMP, Animations.BIPED_JUMP);
		animator.addLivingAnimation(LivingMotions.CLIMB, Animations.BIPED_CLIMBING);
		animator.addLivingAnimation(LivingMotions.SLEEP, Animations.BIPED_SLEEPING);
		animator.addLivingAnimation(LivingMotions.CREATIVE_FLY, Animations.BIPED_CREATIVE_FLYING);
		animator.addLivingAnimation(LivingMotions.CREATIVE_IDLE, Animations.BIPED_CREATIVE_IDLE);
		
		/* Mix Animations */
		animator.addLivingAnimation(LivingMotions.DIGGING, Animations.BIPED_DIG);
		animator.addLivingAnimation(LivingMotions.AIM, Animations.BIPED_BOW_AIM);
		animator.addLivingAnimation(LivingMotions.SHOT, Animations.BIPED_BOW_SHOT);
		animator.addLivingAnimation(LivingMotions.DRINK, Animations.BIPED_DRINK);
		animator.addLivingAnimation(LivingMotions.EAT, Animations.BIPED_EAT);
		animator.addLivingAnimation(LivingMotions.SPECTATE, Animations.BIPED_SPYGLASS_USE);
	}
	
	public void copySkillsFrom(PlayerPatch<?> old, boolean isDeath) {
		this.getSkillCapability().copyFrom(old.getSkillCapability(), isDeath);
		this.emoteSlots.copyFrom(old.emoteSlots);
		
		if (!isDeath) {
			old.getSkillCapability().listSkillContainers().forEach(skillContainer -> {
				skillContainer.transferDataTo(this.getSkillCapability().getSkillContainerFor(skillContainer.getSlot()));
			});
		}
	}
	
	public void setModelYRot(float rotDeg, boolean sendPacket) {
		this.useModelYRot = true;
		this.modelYRot = rotDeg;
	}
	
	public void disableModelYRot(boolean sendPacket) {
		this.useModelYRot = false;
	}
	
	@Override
	public OpenMatrix4f getModelMatrix(float partialTicks) {
		float oYRot;
		float yRot;
		float scale = (this.original.isBaby() ? 0.5F : 1.0F) * PLAYER_SCALE;
		
		if (this.original.getVehicle() instanceof LivingEntity ridingEntity) {
			oYRot = ridingEntity.yBodyRotO;
			yRot = ridingEntity.yBodyRot;
		} else {
			oYRot = this.modelYRotO;
			yRot = this.modelYRot;
		}
		
		return MathUtils.getModelMatrixIntegral(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, oYRot, yRot, partialTicks, scale, scale, scale);
	}
	
	@Override
	public boolean isMirrorMode() {
		// The item used to attack is in the main hand while damaging the target
		if (this.handItemsSwapped) {
			return false;
		}
		
		if (this.mirrorModeInitialized && this.areHandItemsChanged()) {
			this.updateMirrorMode();
		}
		
		return this.mirrorMode;
	}
	
	private boolean areHandItemsChanged() {
		return this.checkedMainHandItem != this.original.getMainHandItem() || this.checkedOffHandItem != this.original.getOffhandItem();
	}
	
	private void updateMirrorMode() {
		if (this.evaluatingMirrorMode) {
			return;
		}
		
		// The client may receive the items of both hands one after another
		if (this.areHandItemsChanged() && this.original.tickCount - this.handItemsChangedTick > HAND_SWAP_TICKS) {
			this.previousMainHandItem = this.checkedMainHandItem;
			this.previousOffHandItem = this.checkedOffHandItem;
			this.handItemsChangedTick = this.original.tickCount;
		}
		
		this.checkedMainHandItem = this.original.getMainHandItem();
		this.checkedOffHandItem = this.original.getOffhandItem();
		
		this.evaluatingMirrorMode = true;
		boolean previous = this.mirrorMode;
		boolean mirrored = this.canOffhandLead();
		this.mirrorMode = previous;
		this.evaluatingMirrorMode = false;
		
		if (mirrored == previous) {
			this.mirrorModeDelayed = false;
			return;
		}
		
		// An action keeps the side it has started with
		if (this.mirrorModeInitialized && this.state.inaction()) {
			this.mirrorModeDelayed = true;
			return;
		}
		
		if (this.mirrorModeInitialized) {
			ItemStack weapon = mirrored ? this.checkedOffHandItem : this.checkedMainHandItem;
			ItemStack previousInSameHand = mirrored ? this.previousOffHandItem : this.previousMainHandItem;
			ItemStack previousInOtherHand = mirrored ? this.previousMainHandItem : this.previousOffHandItem;
			this.beforeMirrorModeChange(!weapon.isEmpty() && ItemStack.isSameItem(weapon, previousInOtherHand) && !ItemStack.isSameItem(weapon, previousInSameHand));
		}
		
		this.mirrorMode = mirrored;
		
		if (this.mirrorModeDelayed) {
			this.mirrorModeDelayed = false;
			this.onDelayedMirrorModeChange();
		}
	}
	
	private boolean canOffhandLead() {
		CapabilityItem offhandCap = EpicFightCapabilities.getItemStackCapability(this.checkedOffHandItem);
		
		if (!offhandCap.canLeadFromOffhand() || !EpicFightCapabilities.getItemStackCapability(this.checkedMainHandItem).yieldsToOffhand(this.checkedMainHandItem)) {
			return false;
		}
		
		if (isBareHand(this.checkedMainHandItem)) {
			return true;
		}
		
		// Weapons decide their style by the items of both hands, so they have to see the result
		this.mirrorMode = true;
		return offhandCap.canUseOffhand(this);
	}
	
	private static boolean isBareHand(ItemStack itemstack) {
		return itemstack.isEmpty() || EpicFightCapabilities.getItemStackCapability(itemstack) instanceof WeaponCapability weaponCapability && weaponCapability.isGlove();
	}
	
	/// @param passItem Whether the leading weapon was moved from one hand to the other
	protected void beforeMirrorModeChange(boolean passItem) {
	}
	
	/// Called when the hands were changed during an action, and the side of the body changes after it ends
	protected void onDelayedMirrorModeChange() {
	}
	
	/// Whether the item can be moved to the offhand slot from the inventory
	public boolean canPlaceInOffhand(ItemStack itemstack) {
		if (itemstack == this.original.getMainHandItem()) {
			return this.canSwapHandItems();
		}
		
		CapabilityItem itemCap = EpicFightCapabilities.getItemStackCapability(itemstack);
		return itemCap.canBePlacedOffhand() || itemCap.canLeadFromOffhand() && isBareHand(this.original.getMainHandItem());
	}
	
	public boolean canSwapHandItems() {
		ItemStack offHandItem = this.original.getOffhandItem();
		CapabilityItem mainHandCap = EpicFightCapabilities.getItemStackCapability(this.original.getMainHandItem());
		CapabilityItem offHandCap = EpicFightCapabilities.getItemStackCapability(offHandItem);
		
		if (mainHandCap.canBePlacedOffhand() || !offHandCap.canBePlacedOffhand()) {
			return true;
		}
		
		return mainHandCap.canLeadFromOffhand() && (isBareHand(offHandItem) || offHandCap.yieldsToOffhand(offHandItem) && mainHandCap.canUseOffhand(this));
	}
	
	/// Living mounts that can be steered by the player, vehicles like boats and minecarts are excluded
	public boolean isOnDriveableMount() {
		Entity vehicle = this.original.getVehicle();
		
		if (vehicle instanceof PlayerRideableJumping rideable && rideable.canJump()) {
			return true;
		}
		
		return vehicle instanceof LivingEntity mount && (mount.getControllingPassenger() == this.original || mount instanceof Saddleable saddleable && saddleable.isSaddled());
	}
	
	@Override
	public void serverTick(LivingEvent.LivingTickEvent event) {
		super.serverTick(event);
		
		if (this.state.canBasicAttack()) {
			this.tickSinceLastAction++;
		}
		
		this.sprintTickCount = this.original.isSprinting() ? this.sprintTickCount + 1 : 0;
		
		if (!this.state.inaction()) {
			if (this.staminaRegenAwaitTicks > 0) this.staminaRegenAwaitTicks--;
		}
		
		float stamina = this.getStamina();
		float maxStamina = this.getMaxStamina();
		float staminaRegen = (float)this.original.getAttributeValue(EpicFightAttributes.STAMINA_REGEN.get());
		
		if (staminaRegen > 0.0F) {
			int regenWhenLessThan = 30 - (900 / (int)(30 * staminaRegen));
			
			if (stamina < maxStamina && this.staminaRegenAwaitTicks <= regenWhenLessThan) {
				float staminaFactor = 1.0F + (float)Math.pow((stamina / (maxStamina - stamina * 0.5F)), 2);
				this.setStamina(stamina + maxStamina * 0.01F * staminaFactor * staminaRegen);
			}
		}
		
		if (maxStamina < stamina) {
			this.setStamina(maxStamina);
		}
	}
	
	@Override
	public void tick(LivingEvent.LivingTickEvent event) {
		this.updateMirrorMode();
		this.mirrorModeInitialized = true;
		
		if (this.playerMode == PlayerMode.EPICFIGHT || this.battleModeRestricted) {
			BattleModeSustainableEvent battleModeSustainableEvent = new BattleModeSustainableEvent(this);
			MinecraftForge.EVENT_BUS.post(battleModeSustainableEvent);
			
			if (battleModeSustainableEvent.isCanceled()) {
				if (this.playerMode == PlayerMode.EPICFIGHT) {
					this.toVanillaMode(false);
					this.battleModeRestricted = true;
				}
			} else {
				if (this.battleModeRestricted) {
					this.battleModeRestricted = false;
					this.toEpicFightMode(false);
				}
			}
		}
		
		if (!this.isLogicalClient() || this.original.isLocalPlayer()) {
			this.getSkillCapability().listSkillContainers().forEach(SkillContainer::update);
		}
		
		this.modelYRotO = this.modelYRot;
		
		super.tick(event);
		
		// Cancel using item depending on player state
		if (!this.state.canUseItem()) {
			this.cancelItemUse();
		}
		
		// When turning is locked, stop synching the entity patch's y rotation to the original entity
		if (this.getEntityState().turningLocked()) {
			if (!this.useModelYRot) {
				this.setModelYRot(this.original.getYRot(), false);
			}
		} else {
			if (this.useModelYRot) {
				this.disableModelYRot(false);
			}
		}
		
		if (this.getEntityState().inaction() && this.original.getControlledVehicle() == null) {
			this.original.yBodyRot = this.original.getYRot();
			this.original.yHeadRot = this.original.getYRot();
		}
		
		if (!this.useModelYRot) {
			float originalYRot = this.isLogicalClient() ? this.original.yBodyRot : this.original.getYRot();
			this.modelYRot += Mth.clamp(Mth.wrapDegrees(originalYRot - this.modelYRot), -45.0F, 45.0F);
		}
		
		this.xo = this.original.getX();
		this.yo = this.original.getY();
		this.zo = this.original.getZ();
	}
	
	/**
	 * Use {@link PlayerPatch#getSkillContainerFor} instead to check null
	 **/
	public SkillContainer getSkill(Skill skill) {
		if (skill == null) {
			return null;
		}
		
		return this.getSkillCapability().getSkillContainer(skill);
	}
	
	public Optional<SkillContainer> getSkillContainerFor(Skill skill) {
		if (skill == null) {
			return Optional.empty();
		}
		
		return Optional.ofNullable(this.getSkillCapability().getSkillContainer(skill));
	}
	
	public SkillContainer getSkill(SkillSlot slot) {
		return this.getSkill(slot.universalOrdinal());
	}
	
	public SkillContainer getSkill(int slotIndex) {
		return this.getSkillCapability().getSkillContainerFor(slotIndex);
	}
	
	public CapabilitySkill getSkillCapability() {
		return this.original.getCapability(EpicFightCapabilities.CAPABILITY_SKILL).orElse(CapabilitySkill.EMPTY);
	}
	
	public PlayerEventListener getEventListener() {
		return this.eventListeners;
	}
	
	@Override
	public float getModifiedBaseDamage(float baseDamage) {
		ModifyBaseDamageEvent<PlayerPatch<?>> event = new ModifyBaseDamageEvent<> (this, baseDamage, ValueModifier.calculator());
		this.getEventListener().triggerEvents(EventType.MODIFY_DAMAGE_EVENT, event);
		
		return event.calculateModifiedDamage();
	}
	
	public float getAttackSpeed(InteractionHand hand) {
		float baseSpeed = (float) this.getHandAttributeValue(hand, Attributes.ATTACK_SPEED, EpicFightAttributes.OFFHAND_ATTACK_SPEED.get());
		return this.getModifiedAttackSpeed(this.getAdvancedHoldingItemCapability(hand), baseSpeed);
	}
	
	public float getModifiedAttackSpeed(CapabilityItem itemCapability, float baseSpeed) {
		ModifyAttackSpeedEvent event = new ModifyAttackSpeedEvent(this, itemCapability, baseSpeed);
		this.eventListeners.triggerEvents(EventType.MODIFY_ATTACK_SPEED_EVENT, event);
		float weight = this.getWeight();
		
		if (weight > 40.0F) {
			float attenuation = Mth.clamp(EpicFightGameRules.WEIGHT_PENALTY.getRuleValue(this.getOriginal().level()), 0, 100) / 100.0F;
			return event.getAttackSpeed() + (-0.1F * (weight / 40.0F) * Math.max(event.getAttackSpeed() - 0.8F, 0.0F) * attenuation);
		} else {
			return event.getAttackSpeed();
		}
	}
	
	public double getWeaponAttribute(Attribute attribute, ItemStack itemstack) {
		AttributeInstance attrInstance = new AttributeInstance(attribute, (ai)->{});
		
		Set<AttributeModifier> itemModifiers = Set.copyOf(CapabilityItem.getAttributeModifiers(attribute, EquipmentSlot.MAINHAND, itemstack, this));
		Set<AttributeModifier> mainhandModifiers = Set.copyOf(CapabilityItem.getAttributeModifiers(attribute, EquipmentSlot.MAINHAND, this.original.getMainHandItem(), this));
		
		double baseValue = this.original.getAttribute(attribute) == null ? attribute.getDefaultValue() : Objects.requireNonNull(this.original.getAttribute(attribute)).getBaseValue();
		attrInstance.setBaseValue(baseValue);
		
		for (AttributeModifier modifier : Objects.requireNonNull(this.original.getAttribute(attribute)).getModifiers()) {
			if (!itemModifiers.contains(modifier) && !mainhandModifiers.contains(modifier)) {
				attrInstance.addTransientModifier(modifier);
			}
		}
		
		for (AttributeModifier modifier : itemModifiers) {
			if (!attrInstance.hasModifier(modifier)) {
				attrInstance.addTransientModifier(modifier);
			}
		}
		
		CapabilityItem itemCapability = EpicFightCapabilities.getItemStackCapabilityOr(itemstack, null);
		
		if (itemCapability != null) {
			for (AttributeModifier modifier : itemCapability.getAttributeModifiers(EquipmentSlot.MAINHAND, this).get(attribute)) {
				if (!attrInstance.hasModifier(modifier)) {
					attrInstance.addTransientModifier(modifier);
				}
			}
		}
		
		return attrInstance.getValue();
	}
	
	@Override
	public AttackResult attack(EpicFightDamageSource damageSource, Entity target, InteractionHand hand) {
		float fallDist = this.original.fallDistance;
		boolean onGround = this.original.onGround;
		InteractionHand usedHand = this.mirrorHand(hand);
		boolean offhandValid = this.isMirrorMode() || this.isOffhandItemValid();
		
		ItemStack mainHandItem = this.getOriginal().getMainHandItem();
		ItemStack offHandItem = this.getOriginal().getOffhandItem();
		Collection<AttributeModifier> mainHandAttributes = CapabilityItem.getAttributeModifiers(Attributes.ATTACK_DAMAGE, EquipmentSlot.MAINHAND, this.original.getMainHandItem(), this);
		Collection<AttributeModifier> offHandAttributes = offhandValid ? CapabilityItem.getAttributeModifiers(Attributes.ATTACK_DAMAGE, EquipmentSlot.MAINHAND, this.original.getOffhandItem(), this) : Set.of();
		
		this.epicFightDamageSource = damageSource;
		// Prevents crit and sweeping edge effect
		this.original.attackStrengthTicker = Integer.MAX_VALUE;
		this.original.fallDistance = 0.0F;
		this.original.onGround = false;
		this.handItemsSwapped = usedHand == InteractionHand.OFF_HAND;
		this.setOffhandDamage(usedHand, mainHandItem, offHandItem, offhandValid, mainHandAttributes, offHandAttributes);
		this.original.attack(target);
		this.recoverMainhandDamage(usedHand, mainHandItem, offHandItem, mainHandAttributes, offHandAttributes);
		this.handItemsSwapped = false;
		this.epicFightDamageSource = null;
		this.original.fallDistance = fallDist;
		this.original.onGround = onGround;
		
		return super.attack(damageSource, target, hand);
	}
	
	@Override
	public EpicFightDamageSource getDamageSource(AnimationAccessor<? extends StaticAnimation> animation, InteractionHand hand) {
		EpicFightDamageSource damagesource =
			EpicFightDamageSources
				.playerAttack(this.original)
				.setAnimation(animation)
				.setBaseArmorNegation(this.getArmorNegation(hand))
				.setBaseImpact(this.getImpact(hand))
				.setUsedItem(this.getHoldingItemStack(hand));
		
		boolean isBasicAttack = animation.get().isBasicAttackAnimation() || this.getAnimator().getVariables().get(BasicAttack.COMBO, animation).orElse(false);
		boolean isSkill = this.getAnimator().getVariables().get(AttackAnimation.PHASE_PROPERTIES, animation).isPresent();
		damagesource.setBasicAttack(isBasicAttack && !isSkill);
		
		return damagesource;
	}
	
	@Override
	public void cancelItemUse() {
		super.cancelItemUse();
		this.resetHolding();
	}
	
	public float getMaxStamina() {
		AttributeInstance maxStamina = this.original.getAttribute(EpicFightAttributes.MAX_STAMINA.get());
		return (float)(maxStamina == null ? 0 : maxStamina.getValue());
	}
	
	public float getStamina() {
		return this.getMaxStamina() > 0.0F && this.hasStaminaData() ? this.original.getEntityData().get(STAMINA) : 0.0F;
	}
	
	/// Mods can wrap the player's synced data without forwarding {@link SynchedEntityData#hasItem}, so only vanilla's answer is trusted
	private boolean hasStaminaData() {
		SynchedEntityData entityData = this.original.getEntityData();
		return entityData.getClass() != SynchedEntityData.class || entityData.hasItem(STAMINA);
	}
	
	public float getModifiedStaminaConsume(float amount) {
		float attenuation = Mth.clamp(EpicFightGameRules.WEIGHT_PENALTY.getRuleValue(this.getOriginal().level()), 0, 100) / 100.0F;
		float weight = this.getWeight();

		return ((weight / 40.0F - 1.0F) * attenuation + 1.0F) * amount;
	}
	
	public boolean hasStamina(float amount) {
		return this.getStamina() >= amount;
	}
	
	public void setStamina(float value) {
		if (this.hasStaminaData()) {
			float f1 = Mth.clamp(value, 0.0F, this.getMaxStamina());
			this.original.getEntityData().set(STAMINA, f1);
		}
	}
	
	public void clampMaxAttributes() {
		float currentHealth = this.original.getHealth();
		float maxHealth = this.original.getMaxHealth();
		
		if (currentHealth > maxHealth) {
			this.original.setHealth(maxHealth);
		}
		
		float currentStamina = this.getStamina();
		float maxStamina = this.getMaxStamina();
		
		if (currentStamina > maxStamina) {
			this.setStamina(maxStamina);
		}
	}
	
	/**
	 * Consume resource by default amount
	 */
	public boolean consumeForSkill(Skill skill, Skill.Resource consumeResource) {
		return this.consumeForSkill(skill, consumeResource, skill.getDefaultConsumptionAmount(this));
	}
	
	/**
	 * Consume resource with custom amount
	 */
	public boolean consumeForSkill(Skill skill, Skill.Resource consumeResource, float amount) {
		return this.consumeForSkill(skill, consumeResource, amount, false, null);
	}
	
	/**
	 * Consume resource with arguments when requested by a client
	 */
	@ApiStatus.Internal
	public boolean consumeForSkill(Skill skill, Skill.Resource consumeResource, @Nullable FriendlyByteBuf args) {
		return this.consumeForSkill(skill, consumeResource, skill.getDefaultConsumptionAmount(this), false, args);
	}
	
	/**
	 * Client : Checks if a player has enough resource
	 * Server : Checks and consumes the resource if it meets the condition
	 * @param amount how much resource should it consume
	 * @return check result
	 */
	public boolean consumeForSkill(Skill skill, Skill.Resource consumeResource, float amount, boolean activateConsumeForce, @Nullable FriendlyByteBuf args) {
		Optional<SkillContainer> oContainer = this.getSkillContainerFor(skill);
		
		if (oContainer.isEmpty()) {
			return false;
		}
		
		SkillContainer skillContainer = oContainer.get();
		SkillConsumeEvent skillConsumeEvent = new SkillConsumeEvent(this, skill, consumeResource, amount, args);
		this.getEventListener().triggerEvents(EventType.SKILL_CONSUME_EVENT, skillConsumeEvent);
		
		if (skillConsumeEvent.isCanceled()) {
			return false;
		}
		
		float modifiedAmount = skillConsumeEvent.getAmount();
		
		if (args != null) {
			args.resetReaderIndex();
		}
		
		if (skillConsumeEvent.getResourceType().predicate.canExecute(skillContainer, this, modifiedAmount)) {
			if (!this.isLogicalClient()) {
				skillConsumeEvent.getResourceType().consumer.consume(skillContainer, (ServerPlayerPatch)this, modifiedAmount);
			}
			
			return true;
		} else if (activateConsumeForce) {
			if (!this.isLogicalClient()) {
				skillConsumeEvent.getResourceType().consumer.consume(skillContainer, (ServerPlayerPatch)this, modifiedAmount);
			}
		}
		
		return false;
	}
	
	public void resetActionTick() {
		this.tickSinceLastAction = 0;
		this.staminaRegenAwaitTicks = 30;
	}
	
	public int getTickSinceLastAction() {
		return this.tickSinceLastAction;
	}
	
	public PlayerEmoteSlots getEmoteSlots() {
		return this.emoteSlots;
	}
	
	/// Ticks since the player started sprinting, only counted on the server
	public int getSprintTickCount() {
		return this.sprintTickCount;
	}
	
	public void resetSprintTickCount() {
		this.sprintTickCount = 0;
	}
	
	public void setStaminaRegenAwaitTicks(int tick) {
		this.staminaRegenAwaitTicks = tick;
	}
	
	public int getStaminaRegenAwaitTicks() {
		return this.staminaRegenAwaitTicks;
	}

	public boolean startSkillHolding(HoldableSkill holdableSkill) {
		Optional<SkillContainer> containerOptional = this.getSkillContainerFor(holdableSkill.asSkill());
		
		if (containerOptional.isEmpty()) {
			return false;
		} else {
			holdableSkill.startHolding(containerOptional.get());
			this.lastChargingTick = this.original.tickCount;
			this.holdingSkill = holdableSkill;
			return true;
		}
	}
	
	public void resetHolding() {
		if (this.holdingSkill != null) {
			if (this.holdingSkill instanceof ChargeableSkill) {
				this.chargingAmount = 0;
			}
			
			this.holdingSkill.resetHolding(this.getSkill(this.holdingSkill.asSkill()));
			this.holdingSkill = null;
		}
	}

	public boolean isHoldingAny() {
		return this.holdingSkill != null;
	}

	public boolean isHoldingSkill(Skill holdingSkill) {
		return this.holdingSkill == holdingSkill;
	}
	
	public int getLastChargingTick() {
		return this.lastChargingTick;
	}
	
	public void setChargingAmount(int amount) {
		if (this.isHoldingAny() && this.getHoldingSkill() instanceof ChargeableSkill chargeableSkill) {
			this.chargingAmount = Math.min(amount, chargeableSkill.getMaxChargingTicks());
		} else {
			this.chargingAmount = 0;
		}
	}
	
	public int getChargingAmount() {
		return this.chargingAmount;
	}
	
	public float getSkillChargingTicks(float partialTicks) {
		return this.isHoldingAny() ? (this.original.tickCount - this.getLastChargingTick() - 1.0F) + partialTicks : 0;
	}
	
	public int getSkillChargingTicks() {
		return this.isHoldingAny() && this.holdingSkill instanceof ChargeableSkill chargingSkill ? Math.min(this.original.tickCount - this.getLastChargingTick(), chargingSkill.getMaxChargingTicks()) : 0;
	}
	
	public int getAccumulatedChargeAmount() {
		return this.getHoldingSkill() instanceof ChargeableSkill ? getChargingAmount() : 0;
	}

	public HoldableSkill getHoldingSkill() {
		return this.holdingSkill;
	}

	public boolean isInAir() {
		return this.original.isFallFlying() || this.currentLivingMotion == LivingMotions.FALL;
	}
	
	@Override
	public boolean shouldMoveOnCurrentSide(ActionAnimation actionAnimation) {
		return this.isLogicalClient();
	}
	
	public void openSkillBook(ItemStack itemstack, InteractionHand hand) {
	}
	
	@Override
	public void onFall(LivingFallEvent event) {
		FallEvent fallEvent = new FallEvent(this, event);
		this.getEventListener().triggerEvents(EventType.FALL_EVENT, fallEvent);
		super.onFall(event);
		
		this.setAirborneState(false);
	}
	
	public void toggleMode() {
		switch (this.playerMode) {
		case VANILLA -> this.toEpicFightMode(true);
		case EPICFIGHT -> this.toVanillaMode(true);
		}
	}
	
	public void toMode(PlayerMode playerMode, boolean synchronize) {
		switch (playerMode) {
		case VANILLA -> this.toVanillaMode(synchronize);
		case EPICFIGHT -> this.toEpicFightMode(synchronize);
		}
	}
	
	public PlayerMode getPlayerMode() {
		return this.playerMode;
	}
	
	public void toVanillaMode(boolean synchronize) {
		if (this.playerMode == PlayerMode.VANILLA) {
			return;
		}
		
		if (this.battleModeRestricted) {
			this.battleModeRestricted = false;
		}
		
		ChangePlayerModeEvent prepareModelEvent = new ChangePlayerModeEvent(this, PlayerMode.VANILLA);
		
		if (!MinecraftForge.EVENT_BUS.post(prepareModelEvent)) {
			this.playerMode = prepareModelEvent.getPlayerMode();
		}
	}
	
	public void toEpicFightMode(boolean synchronize) {
		if (this.playerMode == PlayerMode.EPICFIGHT) {
			return;
		}
		
		ChangePlayerModeEvent prepareModelEvent = new ChangePlayerModeEvent(this, PlayerMode.EPICFIGHT);
		
		if (!MinecraftForge.EVENT_BUS.post(prepareModelEvent)) {
			this.playerMode = prepareModelEvent.getPlayerMode();
		}
	}
	
	public boolean isEpicFightMode() {
		return this.playerMode == PlayerMode.EPICFIGHT;
	}
	
	public boolean isVanillaMode() {
		return this.playerMode == PlayerMode.VANILLA;
	}
	
	@Override
	public double getXOld() {
		return this.xo;
	}
	
	@Override
	public double getYOld() {
		return this.yo;
	}
	
	@Override
	public double getZOld() {
		return this.zo;
	}
	
	@Override
	public float getYRot() {
		return this.modelYRot;
	}
	
	@Override
	public float getYRotO() {
		return this.modelYRotO;
	}
	
	@Override
	public void setYRotO(float yRot) {
		this.modelYRotO = yRot;
	}
	
	@Override
	public void setYRot(float yRot) {
		this.setModelYRot(yRot, true);
	}
	
	@Override
	public float getYRotLimit() {
		return 180.0F;
	}
	
	@Override
	public AnimationAccessor<? extends StaticAnimation> getHitAnimation(StunType stunType) {
		if (this.original.getVehicle() != null) {
			return Animations.BIPED_HIT_ON_MOUNT;
		} else {
			return switch (stunType) {
				case LONG -> Animations.BIPED_HIT_LONG;
				case SHORT, HOLD -> Animations.BIPED_HIT_SHORT;
				case KNOCKDOWN -> Animations.BIPED_KNOCKDOWN;
				case NEUTRALIZE -> Animations.BIPED_COMMON_NEUTRALIZED;
				case FALL -> Animations.BIPED_LANDING;
				case NONE -> null;
				default -> null;
			};
		}
	}
	
	public double checkXTurn(double xRot) {
		return xRot;
	}
	
	public double checkYTurn(double yRot) {
		return yRot;
	}
	
	@Override
	public Faction getFaction() {
		return Factions.NEUTRAL;
	}
	
	public enum PlayerMode {
		VANILLA, EPICFIGHT
	}
}