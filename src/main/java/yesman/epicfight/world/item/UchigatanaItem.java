package yesman.epicfight.world.item;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Blocks;
import yesman.epicfight.generated.LangKeys;

public class UchigatanaItem extends WeaponItem {
    public static ItemAttributeModifiers createUchigatanaAttributes() {
        return TieredWeaponItem.createAttributes(6.0F, -2.0F);
    }

    public UchigatanaItem(Item.Properties properties) {
        super(properties.enchantable(22).repairable(Items.IRON_BARS)
            .delayedComponent(DataComponents.TOOL, UchigatanaItem::createToolProperties));
    }

    public static Tool createToolProperties(net.minecraft.core.HolderLookup.Provider blocks) {
        return new Tool(List.of(
            Tool.Rule.minesAndDrops(HolderSet.direct(Blocks.COBWEB.builtInRegistryHolder()), 15.0F),
            Tool.Rule.overrideSpeed(blocks.getOrThrow(BlockTags.SWORD_EFFICIENT), 1.5F)), 1.0F, 2, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.empty());
        tooltip.accept(Component.translatable(LangKeys.ITEM_UCHIGATANA_TOOLTIP));
    }
}
