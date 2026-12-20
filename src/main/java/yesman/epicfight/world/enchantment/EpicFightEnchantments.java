package yesman.epicfight.world.enchantment;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import yesman.epicfight.main.EpicFightMod;
import yesman.epicfight.world.entity.ai.attribute.EpicFightAttributes;

public final class EpicFightEnchantments {
	public static final DeferredRegister<Enchantment> ENCHANTMENTS = DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, EpicFightMod.MODID);
	
	private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final EquipmentSlot[] WEAPON_SLOTS = {EquipmentSlot.MAINHAND};
	
	public static final RegistryObject<Enchantment> LIGHTWEIGHT = ENCHANTMENTS.register("lightweight", () -> new LeveledEnchantment(Rarity.COMMON, EnchantmentCategory.ARMOR, ARMOR_SLOTS, 5, 8));
	public static final RegistryObject<Enchantment> UNSHAKABLE = ENCHANTMENTS.register("unshakable", () -> new LeveledEnchantment(Rarity.UNCOMMON, EnchantmentCategory.ARMOR, ARMOR_SLOTS, 3, 10));
	public static final RegistryObject<Enchantment> IMPACTFUL = ENCHANTMENTS.register("impactful", () -> new LeveledEnchantment(Rarity.COMMON, EnchantmentCategory.WEAPON, WEAPON_SLOTS, 4, 10));
	public static final RegistryObject<Enchantment> ARMOR_PIERCING = ENCHANTMENTS.register("armor_piercing", () -> new LeveledEnchantment(Rarity.COMMON, EnchantmentCategory.WEAPON, WEAPON_SLOTS, 4, 10));
	
	/// Scales the weight and stun armor of an armor piece by its enchantments
	public static AttributeModifier modifyArmorAttribute(ItemStack itemstack, Attribute attribute, AttributeModifier modifier) {
		double scale = 1.0D;
		
		if (attribute == EpicFightAttributes.WEIGHT.get()) {
			scale -= itemstack.getEnchantmentLevel(LIGHTWEIGHT.get()) * 0.1D;
		} else if (attribute == EpicFightAttributes.STUN_ARMOR.get()) {
			scale += itemstack.getEnchantmentLevel(UNSHAKABLE.get()) * 0.07D;
		}
		
		return scale == 1.0D ? modifier : new AttributeModifier(modifier.getId(), modifier.getName(), modifier.getAmount() * Math.max(scale, 0.0D), modifier.getOperation());
	}
	
	public static float getImpactScale(ItemStack itemstack) {
		return 1.0F + itemstack.getEnchantmentLevel(IMPACTFUL.get()) * 0.07F;
	}
	
	public static float getArmorNegationScale(ItemStack itemstack) {
		return 1.0F + itemstack.getEnchantmentLevel(ARMOR_PIERCING.get()) * 0.05F;
	}
	
	private EpicFightEnchantments() {
	}
	
	private static class LeveledEnchantment extends Enchantment {
		private final int maxLevel;
		private final int costPerLevel;
		
		LeveledEnchantment(Rarity rarity, EnchantmentCategory category, EquipmentSlot[] slots, int maxLevel, int costPerLevel) {
			super(rarity, category, slots);
			
			this.maxLevel = maxLevel;
			this.costPerLevel = costPerLevel;
		}
		
		@Override
		public int getMinCost(int level) {
			return 2 + (level - 1) * this.costPerLevel;
		}
		
		@Override
		public int getMaxCost(int level) {
			return this.getMinCost(level) + 20;
		}
		
		@Override
		public int getMaxLevel() {
			return this.maxLevel;
		}
	}
}
