package yesman.epicfight.skill.weaponinnate;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.common.collect.Maps;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.ItemStack;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.utils.ParseUtil;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.api.utils.side.ClientOnly;
import yesman.epicfight.main.EpicFightMod;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.damagesource.StunType;

/// A weapon innate skill defined by a JSON file in a datapack. The same instance is kept when the datapack is reloaded.
public class DatapackInnateSkill extends WeaponInnateSkill {
	public static final String DIRECTORY = "weapon_innate_skills";
	public static final float DEFAULT_CONSUMPTION = 30.0F;
	
	private static final List<AttackPhaseProperty<?>> TOOLTIP_PROPERTIES = List.of(
		AttackPhaseProperty.DAMAGE_MODIFIER,
		AttackPhaseProperty.ARMOR_NEGATION_MODIFIER,
		AttackPhaseProperty.IMPACT_MODIFIER,
		AttackPhaseProperty.MAX_STRIKES_MODIFIER,
		AttackPhaseProperty.STUN_TYPE,
		AttackPhaseProperty.EXTRA_DAMAGE
	);
	
	private ResourceLocation animation;
	private ResourceLocation icon;
	private String name = "";
	private String description = "";
	private Map<AttackPhaseProperty<?>, Object> phaseProperties = Map.of();
	
	public DatapackInnateSkill(ResourceLocation registryName) {
		super(SimpleWeaponInnateSkill.createSimpleWeaponInnateBuilder().setRegistryName(registryName));
		this.setHolder(Holder.direct(this));
	}
	
	@Override
	public void loadDatapackParameters(CompoundTag parameters) {
		super.loadDatapackParameters(parameters);
		
		if (!parameters.contains("consumption", Tag.TAG_ANY_NUMERIC)) {
			this.consumption = DEFAULT_CONSUMPTION;
		}
		
		this.animation = readLocation(parameters, "animation");
		this.icon = readLocation(parameters, "icon");
		this.name = parameters.getString("name");
		this.description = parameters.getString("description");
		
		Map<AttackPhaseProperty<?>, Object> phaseProperties = Maps.newHashMap();
		
		if (parameters.contains("damage_multiplier", Tag.TAG_ANY_NUMERIC)) {
			phaseProperties.put(AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(parameters.getFloat("damage_multiplier")));
		}
		
		if (parameters.contains("impact_multiplier", Tag.TAG_ANY_NUMERIC)) {
			phaseProperties.put(AttackPhaseProperty.IMPACT_MODIFIER, ValueModifier.multiplier(parameters.getFloat("impact_multiplier")));
		}
		
		if (parameters.contains("armor_negation", Tag.TAG_ANY_NUMERIC)) {
			phaseProperties.put(AttackPhaseProperty.ARMOR_NEGATION_MODIFIER, ValueModifier.adder(parameters.getFloat("armor_negation")));
		}
		
		if (parameters.contains("max_strikes", Tag.TAG_ANY_NUMERIC)) {
			phaseProperties.put(AttackPhaseProperty.MAX_STRIKES_MODIFIER, ValueModifier.setter(parameters.getInt("max_strikes")));
		}
		
		if (!StringUtil.isNullOrEmpty(parameters.getString("stun_type"))) {
			try {
				phaseProperties.put(AttackPhaseProperty.STUN_TYPE, StunType.valueOf(parameters.getString("stun_type").toUpperCase(Locale.ROOT)));
			} catch (IllegalArgumentException e) {
				EpicFightMod.LOGGER.warn("Unknown stun type " + parameters.getString("stun_type") + " in innate skill " + this);
			}
		}
		
		this.phaseProperties = phaseProperties;
	}
	
	@Nullable
	private static ResourceLocation readLocation(CompoundTag parameters, String key) {
		String location = parameters.getString(key);
		return StringUtil.isNullOrEmpty(location) ? null : ResourceLocation.tryParse(ParseUtil.toValidLocation(location));
	}
	
	@Nullable
	public AnimationAccessor<? extends StaticAnimation> getAnimation() {
		return this.animation == null ? null : AnimationManager.byKey(this.animation);
	}
	
	@Override
	public boolean checkExecuteCondition(SkillContainer container) {
		return this.getAnimation() != null;
	}
	
	@Override
	public void executeOnServer(SkillContainer container, CompoundTag args) {
		AnimationAccessor<? extends StaticAnimation> animation = this.getAnimation();
		
		container.getExecutor().playAnimationSynchronized(animation, 0);
		container.getExecutor().getAnimator().getVariables().put(AttackAnimation.PHASE_PROPERTIES, animation, this.phaseProperties);
		super.executeOnServer(container, args);
	}
	
	@Override
	public Component getDisplayName() {
		return Component.translatableWithFallback(this.getTranslationKey(), StringUtil.isNullOrEmpty(this.name) ? ParseUtil.snakeToSpacedCamel(this.registryName.getPath()) : this.name);
	}
	
	@Override
	public Component getTranslatedTooltip(ItemStack itemstack, CapabilityItem cap, PlayerPatch<?> playerpatch) {
		return Component.translatableWithFallback(this.getTranslationKey() + ".tooltip", this.description);
	}
	
	@Override
	public List<Component> getSimplyTooltips(ItemStack itemstack, CapabilityItem cap, PlayerPatch<?> playerpatch) {
		List<Component> list = super.getSimplyTooltips(itemstack, cap, playerpatch);
		list.set(0, this.getDisplayName().copy().withStyle(ChatFormatting.WHITE));
		return list;
	}
	
	@Override
	public List<Component> getTooltipOnItem(ItemStack itemstack, CapabilityItem cap, PlayerPatch<?> playerpatch) {
		List<Component> list = super.getTooltipOnItem(itemstack, cap, playerpatch);
		list.set(0, this.getDisplayName().copy().withStyle(ChatFormatting.WHITE).append(Component.literal(String.format("[%.0f]", this.consumption)).withStyle(ChatFormatting.AQUA)));
		list.set(1, this.getTranslatedTooltip(itemstack, cap, playerpatch).copy().withStyle(ChatFormatting.DARK_GRAY));
		
		if (list.get(1).getString().isEmpty()) {
			list.remove(1);
		}
		
		if (this.getAnimation() != null && this.getAnimation().get() instanceof AttackAnimation attackAnimation) {
			Map<AttackPhaseProperty<?>, Object> properties = Maps.newHashMap(this.phaseProperties);
			TOOLTIP_PROPERTIES.forEach((property) -> attackAnimation.phases[0].getProperty(property).ifPresent((value) -> properties.putIfAbsent(property, value)));
			this.generateTooltipforPhase(list, itemstack, cap, playerpatch, properties, "Each Strike:");
		}
		
		return list;
	}
	
	@Override
	@ClientOnly
	public ResourceLocation getSkillTexture() {
		return this.icon == null ? super.getSkillTexture() : this.icon;
	}
}
