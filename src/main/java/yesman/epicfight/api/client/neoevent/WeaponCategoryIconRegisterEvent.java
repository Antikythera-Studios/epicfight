package yesman.epicfight.api.client.neoevent;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import yesman.epicfight.api.client.event.types.registry.RegisterWeaponCategoryIconEvent;
import net.neoforged.fml.event.IModBusEvent;
import yesman.epicfight.world.capabilities.item.WeaponCategory;

/// Kept so addons made for older versions still work, new ones use [EpicFightClientEventHooks.Registry#WEAPON_CATEGORY_ICON].
@Deprecated
public class WeaponCategoryIconRegisterEvent extends Event implements IModBusEvent {
	private final RegisterWeaponCategoryIconEvent event;
	
	public WeaponCategoryIconRegisterEvent(RegisterWeaponCategoryIconEvent event) {
		this.event = event;
	}
	
	public void registerCategory(WeaponCategory weaponCategory, Item item) {
		this.event.registerCategory(weaponCategory, item);
	}
	
	public void registerCategory(WeaponCategory weaponCategory, ItemStack itemstack) {
		this.event.registerCategory(weaponCategory, itemstack);
	}
}
