package yesman.epicfight.world.enchantment;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import yesman.epicfight.EpicFight;
import yesman.epicfight.registry.entries.EpicFightAttributes;

/// The enchantments are defined in `data/epicfight/enchantment`, their effects are applied here.
public final class EpicFightEnchantments {
	public static final ResourceKey<Enchantment> LIGHTWEIGHT = key("lightweight");
	public static final ResourceKey<Enchantment> UNSHAKABLE = key("unshakable");
	public static final ResourceKey<Enchantment> IMPACTFUL = key("impactful");
	public static final ResourceKey<Enchantment> ARMOR_PIERCING = key("armor_piercing");
	
	private static ResourceKey<Enchantment> key(String name) {
		return ResourceKey.create(Registries.ENCHANTMENT, EpicFight.identifier(name));
	}
	
	public static int getLevel(ItemStack itemstack, ResourceKey<Enchantment> enchantment) {
		for (Object2IntMap.Entry<Holder<Enchantment>> entry : itemstack.getTagEnchantments().entrySet()) {
			if (entry.getKey().is(enchantment)) {
				return entry.getIntValue();
			}
		}
		
		return 0;
	}
	
	/// Scales the weight and stun armor of an armor piece by its enchantments, or returns null when they don't change
	public static Multimap<Holder<Attribute>, AttributeModifier> scaleArmorModifiers(ItemStack itemstack, Multimap<Holder<Attribute>, AttributeModifier> modifiers) {
		double weightScale = 1.0D - getLevel(itemstack, LIGHTWEIGHT) * 0.1D;
		double stunArmorScale = 1.0D + getLevel(itemstack, UNSHAKABLE) * 0.07D;
		
		if (weightScale == 1.0D && stunArmorScale == 1.0D) {
			return null;
		}
		
		Multimap<Holder<Attribute>, AttributeModifier> scaled = HashMultimap.create();
		
		modifiers.forEach((attribute, modifier) -> {
			double scale = attribute.is(EpicFightAttributes.WEIGHT.getKey()) ? weightScale : attribute.is(EpicFightAttributes.STUN_ARMOR.getKey()) ? stunArmorScale : 1.0D;
			scaled.put(attribute, scale == 1.0D ? modifier : new AttributeModifier(modifier.id(), modifier.amount() * Math.max(scale, 0.0D), modifier.operation()));
		});
		
		return scaled;
	}
	
	public static float getImpactScale(ItemStack itemstack) {
		return 1.0F + getLevel(itemstack, IMPACTFUL) * 0.07F;
	}
	
	public static float getArmorNegationScale(ItemStack itemstack) {
		return 1.0F + getLevel(itemstack, ARMOR_PIERCING) * 0.05F;
	}
	
	private EpicFightEnchantments() {
	}
}
