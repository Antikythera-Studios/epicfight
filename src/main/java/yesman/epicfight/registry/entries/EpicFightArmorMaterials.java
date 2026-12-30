package yesman.epicfight.registry.entries;

import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import yesman.epicfight.EpicFight;

public final class EpicFightArmorMaterials {
    private EpicFightArmorMaterials() {}

    public static final TagKey<Item> REPAIRS_STRAY_CLOTH =
        TagKey.create(Registries.ITEM, EpicFight.identifier("repairs_stray_cloth"));

    public static final ArmorMaterial STRAY_CLOTH = new ArmorMaterial(
        15,
        Map.of(ArmorType.BOOTS, 1, ArmorType.LEGGINGS, 2, ArmorType.CHESTPLATE, 3, ArmorType.HELMET, 1, ArmorType.BODY, 2),
        15, SoundEvents.ARMOR_EQUIP_LEATHER, 0, 0, REPAIRS_STRAY_CLOTH,
        ResourceKey.create(EquipmentAssets.ROOT_ID, EpicFight.identifier("stray_cloth"))
    );
}
