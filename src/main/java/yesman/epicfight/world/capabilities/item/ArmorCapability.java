package yesman.epicfight.world.capabilities.item;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.EquipmentSlot;
import yesman.epicfight.world.item.GearTraits;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import yesman.epicfight.registry.entries.EpicFightAttributes;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import java.util.List;

public class ArmorCapability extends CapabilityItem {
	protected final double weight;
	protected final double stunArmor;
	protected final EquipmentSlot armorSlot;
	
	protected ArmorCapability(ArmorCapability.Builder builder) {
		super(builder);
		
		this.armorSlot = builder.armorSlot;
		this.weight = builder.weight;
		this.stunArmor = builder.stunArmor;
	}
	
	@Override
	public void modifyItemTooltip(ItemStack itemstack, List<Component> itemTooltip, LivingEntityPatch<?> entitypatch) {
        int index = 0;
        boolean modifyIn = false;

        for (int i = 0; i < itemTooltip.size(); i++) {
            Component textComp = itemTooltip.get(i);
            index = i;

            if (this.findComponentArgument(textComp, Attributes.ARMOR.value().getDescriptionId()) != null) {
                modifyIn = true;
            }
            // Keep searching if Armor Toughness attribute is on tooltip
            else if (this.findComponentArgument(textComp, Attributes.ARMOR_TOUGHNESS.value().getDescriptionId()) != null) {
                modifyIn = true;
            }
            // Keep searching if Knockback Resistence attribute is on tooltip
            else if (this.findComponentArgument(textComp, Attributes.KNOCKBACK_RESISTANCE.value().getDescriptionId()) != null) {
                modifyIn = true;
                break;
            }
        }

        index++;

        if (!modifyIn) {
            itemTooltip.add(index, Component.literal(""));
            index++;
            itemTooltip.add(index, Component.translatable("epicfight.gui.attribute").withStyle(ChatFormatting.GRAY));
            index++;
        }

        Holder<Attribute> stunArmor = EpicFightAttributes.STUN_ARMOR.asHolder();
        Holder<Attribute> weight = EpicFightAttributes.WEIGHT.asHolder();

        if (this.stunArmor != 0.0D && validateAttribute(entitypatch, stunArmor)) {
            itemTooltip.add(index, Component.literal("+").append(Component.translatable(stunArmor.value().getDescriptionId() + ".value", ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(this.stunArmor))).withStyle(ChatFormatting.BLUE));
        }

        if (this.weight != 0.0D && validateAttribute(entitypatch, weight)) {
            itemTooltip.add(index, Component.literal("+").append(Component.translatable(weight.value().getDescriptionId() + ".value", ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(this.weight))).withStyle(ChatFormatting.BLUE));
        }
	}
	
	public Multimap<Holder<Attribute>, AttributeModifier> getAttributeModifiersForArmor() {
		Multimap<Holder<Attribute>, AttributeModifier> map = HashMultimap.create();
		
		String part = switch (this.armorSlot) {
            case FEET -> "boots";
            case LEGS -> "leggings";
            case CHEST -> "chestplate";
            case HEAD -> "helmet";
            default -> this.armorSlot.getName();
        };
        Identifier modifierId = Identifier.withDefaultNamespace("armor." + part);
		map.put(EpicFightAttributes.WEIGHT.asHolder(), new AttributeModifier(modifierId, this.weight, Operation.ADD_VALUE));
		map.put(EpicFightAttributes.STUN_ARMOR.asHolder(), new AttributeModifier(modifierId, this.stunArmor, Operation.ADD_VALUE));
		
        return map;
    }

	@Override
	public void modifySimplyTooltip(ItemStack itemStack, List<Component> itemTooltip, LivingEntityPatch<?> entitypatch) {
		Holder<Attribute> stunArmor = EpicFightAttributes.STUN_ARMOR.asHolder();
		Holder<Attribute> weight = EpicFightAttributes.WEIGHT.asHolder();

		if (this.stunArmor != 0.0D && validateAttribute(entitypatch, stunArmor)) {
			itemTooltip.add(Component.literal("+").append(Component.translatable(stunArmor.value().getDescriptionId() + ".value", ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(this.stunArmor))).withStyle(ChatFormatting.BLUE));
		}

		if (this.weight != 0.0D && validateAttribute(entitypatch, weight)) {
			itemTooltip.add(Component.literal("+").append(Component.translatable(weight.value().getDescriptionId() + ".value", ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(this.weight))).withStyle(ChatFormatting.BLUE));
		}
	}

	public static ArmorCapability.Builder builder() {
		return new ArmorCapability.Builder();
	}
	
	public static class Builder extends CapabilityItem.Builder<Builder> {
		private EquipmentSlot armorSlot;
		private double weight;
		private double stunArmor;
		
		protected Builder() {
			this.constructor = ArmorCapability::new;
			this.weight = -1.0D;
			this.stunArmor = -1.0D;
		}
		
		public Builder byItem(Item item) {
			this.armorSlot = GearTraits.armorSlot(item);
            if (this.armorSlot == null) {
                throw new IllegalArgumentException("Item has no armor slot: " + item);
            }
            double defense = GearTraits.armorDefense(item, this.armorSlot);
            if (this.weight < 0) {
                this.weight = defense * 2.5;
            }
            if (this.stunArmor < 0) {
                this.stunArmor = defense * 0.375;
            }
            return this;
		}
		
		public Builder weight(double weight) {
			this.weight = weight;
			return this;
		}
		
		public Builder stunArmor(double stunArmor) {
			this.stunArmor = stunArmor;
			return this;
		}
	}
}
