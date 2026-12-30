package yesman.epicfight.world.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.jetbrains.annotations.Nullable;

/// Reads gear properties from the same components and item tags that Minecraft uses.
public final class GearTraits {
    private static final ToolMaterial[] MATERIALS = {
        ToolMaterial.WOOD, ToolMaterial.GOLD, ToolMaterial.STONE, ToolMaterial.COPPER,
        ToolMaterial.IRON, ToolMaterial.DIAMOND, ToolMaterial.NETHERITE
    };

    private GearTraits() {}

    public static @Nullable ToolMaterial toolMaterial(Item item) {
        if (!isTieredTool(item)) {
            return null;
        }
        var repair = item.components().get(DataComponents.REPAIRABLE);
        if (repair == null) {
            return null;
        }
        var key = repair.items().unwrapKey().orElse(null);
        for (ToolMaterial material : MATERIALS) {
            if (material.repairItems().equals(key)) {
                return material;
            }
        }
        return null;
    }

    public static int tierLevel(Item item) {
        ToolMaterial material = toolMaterial(item);
        if (material != null) {
            return tierLevel(material);
        }
        if (!isTieredTool(item)) {
            return 0;
        }
        return customTier(item.components().getOrDefault(DataComponents.MAX_DAMAGE, 0));
    }

    public static boolean isTieredTool(Item item) {
        return item.components().has(DataComponents.TOOL)
            && (!(item instanceof WeaponItem) || item instanceof TieredWeaponItem);
    }

    public static int tierLevel(ToolMaterial material) {
        if (material == ToolMaterial.WOOD || material == ToolMaterial.GOLD) {
            return 0;
        }
        if (material == ToolMaterial.STONE || material == ToolMaterial.COPPER) {
            return 1;
        }
        if (material == ToolMaterial.IRON) {
            return 2;
        }
        if (material == ToolMaterial.DIAMOND) {
            return 3;
        }
        if (material == ToolMaterial.NETHERITE) {
            return 4;
        }
        return customTier(material.durability());
    }

    private static int customTier(int durability) {
        double root = Math.sqrt(durability);
        return root < 10.0 ? 0 : (int) Math.round(root / 10.0);
    }

    public static boolean isSwordOrTool(ItemStack stack) {
        return stack.getItem() instanceof TieredWeaponItem || stack.is(ItemTags.SWORDS)
            || stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.AXES)
            || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES);
    }

    public static @Nullable EquipmentSlot armorSlot(Item item) {
        var equippable = item.components().get(DataComponents.EQUIPPABLE);
        return equippable != null && equippable.slot().isArmor() ? equippable.slot() : null;
    }

    public static boolean hasArmorDefense(Item item, EquipmentSlot slot) {
        return item.components().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
            .modifiers().stream().anyMatch(entry -> entry.attribute().equals(Attributes.ARMOR) && entry.slot().test(slot));
    }

    public static double armorDefense(Item item, EquipmentSlot slot) {
        var modifiers = item.components().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        return modifiers.compute(Attributes.ARMOR, 0, slot);
    }
}
