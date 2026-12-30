package yesman.epicfight.world.capabilities.item;

import net.minecraft.world.item.ItemStack;
import yesman.epicfight.world.item.GearTraits;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public class GloveCapability extends WeaponCapability {

	public GloveCapability(WeaponCapability.Builder builder) {
		super(builder);
	}
	
	@Override
	public boolean checkOffhandValid(LivingEntityPatch<?> entitypatch) {
		ItemStack offhandItem = entitypatch.getOriginal().getOffhandItem();
		CapabilityItem itemCap = EpicFightCapabilities.getItemStackCapability(offhandItem);
		boolean isFist = itemCap.getWeaponCategory() == WeaponCategories.FIST;
		return isFist || !GearTraits.isSwordOrTool(offhandItem);
	}
	
	@Override
	public boolean canHoldInOffhandAlone() {
		return true;
	}
}
