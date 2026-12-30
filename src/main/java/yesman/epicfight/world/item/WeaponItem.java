package yesman.epicfight.world.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class WeaponItem extends Item {
    public WeaponItem(Item.Properties properties) {
        super(properties.component(DataComponents.WEAPON, new Weapon(1)));
    }

    @Override
    public boolean canDestroyBlock(ItemStack stack, BlockState state, Level level, BlockPos pos, LivingEntity entity) {
        return !(entity instanceof Player player && player.isCreative())
            && super.canDestroyBlock(stack, state, level, pos, entity);
    }

    public boolean canPerformAction(ItemStack stack, yesman.epicfight.platform.neoforged.common.ItemAbility ability) {
        return yesman.epicfight.platform.neoforged.common.ItemAbilities.DEFAULT_SWORD_ACTIONS.contains(ability);
    }
}
