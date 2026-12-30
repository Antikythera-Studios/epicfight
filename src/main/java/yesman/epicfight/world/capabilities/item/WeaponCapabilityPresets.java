package yesman.epicfight.world.capabilities.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import yesman.epicfight.api.ex_cap.managers.ExCapManager;
import yesman.epicfight.registry.entries.EpicFightSounds;
import yesman.epicfight.world.item.GearTraits;

public abstract class WeaponCapabilityPresets {
    public static CapabilityItem.Builder<?> registerPreset(CapabilityItem.Builder<?> builder, Item item) {
        if (builder instanceof WeaponCapability.Builder weaponBuilder) {
            WeaponCapability.Builder copy = weaponBuilder.copy();
            if (GearTraits.isTieredTool(item)) {
                copy.modifyTierAttributes(GearTraits.tierLevel(item));
            }
            ToolMaterial material = GearTraits.toolMaterial(item);
            if (material == ToolMaterial.WOOD) {
                copy.hitSound(EpicFightSounds.BLUNT_HIT.asHolder());
            } else if (material == ToolMaterial.STONE) {
                copy.hitSound(EpicFightSounds.BLUNT_HIT_HARD.asHolder());
            }
            copy.handleOverrides(item);
            ExCapManager.retrieveExCapData(builder.identifier).forEach(data -> data.build().apply(copy));
            return copy;
        }
        return CapabilityItem.builder();
    }
}
