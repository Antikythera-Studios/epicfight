package yesman.epicfight.registry.entries;

import java.util.function.Function;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorType;
import yesman.epicfight.EpicFight;
import yesman.epicfight.registry.deferred_shim.DeferredHolderShim;
import yesman.epicfight.registry.deferred_shim.DeferredRegisterShim;
import yesman.epicfight.world.item.DaggerItem;
import yesman.epicfight.world.item.GloveItem;
import yesman.epicfight.world.item.GreatswordItem;
import yesman.epicfight.world.item.LongswordItem;
import yesman.epicfight.world.item.SkillBookItem;
import yesman.epicfight.world.item.SpearItem;
import yesman.epicfight.world.item.TachiItem;
import yesman.epicfight.world.item.TieredWeaponItem;
import yesman.epicfight.world.item.UchigatanaItem;

public final class EpicFightItems {
    private EpicFightItems() {}

    public static final DeferredRegisterShim<Item> REGISTRY = new DeferredRegisterShim<>(Registries.ITEM, EpicFight.MODID);

    public static final DeferredHolderShim<Item, UchigatanaItem> UCHIGATANA = REGISTRY.register("uchigatana",
        id -> new UchigatanaItem(properties(id).rarity(Rarity.RARE).durability(1625)
            .attributes(UchigatanaItem.createUchigatanaAttributes())));
    public static final DeferredHolderShim<Item, Item> UCHIGATANA_SHEATH = REGISTRY.register("uchigatana_sheath",
        id -> new Item(properties(id).rarity(Rarity.EPIC)));

    public static final DeferredHolderShim<Item, GreatswordItem> WOODEN_GREATSWORD =
        registerWeapon("wooden_greatsword", ToolMaterial.WOOD, GreatswordItem::new, GreatswordItem::createGreatswordAttributes);

    public static final DeferredHolderShim<Item, GreatswordItem> STONE_GREATSWORD =
        registerWeapon("stone_greatsword", ToolMaterial.STONE, GreatswordItem::new, GreatswordItem::createGreatswordAttributes);

    public static final DeferredHolderShim<Item, GreatswordItem> IRON_GREATSWORD =
        registerWeapon("iron_greatsword", ToolMaterial.IRON, GreatswordItem::new, GreatswordItem::createGreatswordAttributes);

    public static final DeferredHolderShim<Item, GreatswordItem> GOLDEN_GREATSWORD =
        registerWeapon("golden_greatsword", ToolMaterial.GOLD, GreatswordItem::new, GreatswordItem::createGreatswordAttributes);

    public static final DeferredHolderShim<Item, GreatswordItem> DIAMOND_GREATSWORD =
        registerWeapon("diamond_greatsword", ToolMaterial.DIAMOND, GreatswordItem::new, GreatswordItem::createGreatswordAttributes);

    public static final DeferredHolderShim<Item, GreatswordItem> NETHERITE_GREATSWORD =
        registerWeapon("netherite_greatsword", ToolMaterial.NETHERITE, GreatswordItem::new, GreatswordItem::createGreatswordAttributes);

    public static final DeferredHolderShim<Item, SpearItem> WOODEN_SPEAR =
        registerWeapon("wooden_spear", ToolMaterial.WOOD, SpearItem::new, SpearItem::createSpearAttributes);

    public static final DeferredHolderShim<Item, SpearItem> STONE_SPEAR =
        registerWeapon("stone_spear", ToolMaterial.STONE, SpearItem::new, SpearItem::createSpearAttributes);

    public static final DeferredHolderShim<Item, SpearItem> IRON_SPEAR =
        registerWeapon("iron_spear", ToolMaterial.IRON, SpearItem::new, SpearItem::createSpearAttributes);

    public static final DeferredHolderShim<Item, SpearItem> GOLDEN_SPEAR =
        registerWeapon("golden_spear", ToolMaterial.GOLD, SpearItem::new, SpearItem::createSpearAttributes);

    public static final DeferredHolderShim<Item, SpearItem> DIAMOND_SPEAR =
        registerWeapon("diamond_spear", ToolMaterial.DIAMOND, SpearItem::new, SpearItem::createSpearAttributes);

    public static final DeferredHolderShim<Item, SpearItem> NETHERITE_SPEAR =
        registerWeapon("netherite_spear", ToolMaterial.NETHERITE, SpearItem::new, SpearItem::createSpearAttributes);

    public static final DeferredHolderShim<Item, TachiItem> WOODEN_TACHI =
        registerWeapon("wooden_tachi", ToolMaterial.WOOD, TachiItem::new, TachiItem::createTachiAttributes);

    public static final DeferredHolderShim<Item, TachiItem> STONE_TACHI =
        registerWeapon("stone_tachi", ToolMaterial.STONE, TachiItem::new, TachiItem::createTachiAttributes);

    public static final DeferredHolderShim<Item, TachiItem> IRON_TACHI =
        registerWeapon("iron_tachi", ToolMaterial.IRON, TachiItem::new, TachiItem::createTachiAttributes);

    public static final DeferredHolderShim<Item, TachiItem> GOLDEN_TACHI =
        registerWeapon("golden_tachi", ToolMaterial.GOLD, TachiItem::new, TachiItem::createTachiAttributes);

    public static final DeferredHolderShim<Item, TachiItem> DIAMOND_TACHI =
        registerWeapon("diamond_tachi", ToolMaterial.DIAMOND, TachiItem::new, TachiItem::createTachiAttributes);

    public static final DeferredHolderShim<Item, TachiItem> NETHERITE_TACHI =
        registerWeapon("netherite_tachi", ToolMaterial.NETHERITE, TachiItem::new, TachiItem::createTachiAttributes);

    public static final DeferredHolderShim<Item, LongswordItem> WOODEN_LONGSWORD =
        registerWeapon("wooden_longsword", ToolMaterial.WOOD, LongswordItem::new, LongswordItem::createLongswordAttributes);

    public static final DeferredHolderShim<Item, LongswordItem> STONE_LONGSWORD =
        registerWeapon("stone_longsword", ToolMaterial.STONE, LongswordItem::new, LongswordItem::createLongswordAttributes);

    public static final DeferredHolderShim<Item, LongswordItem> IRON_LONGSWORD =
        registerWeapon("iron_longsword", ToolMaterial.IRON, LongswordItem::new, LongswordItem::createLongswordAttributes);

    public static final DeferredHolderShim<Item, LongswordItem> GOLDEN_LONGSWORD =
        registerWeapon("golden_longsword", ToolMaterial.GOLD, LongswordItem::new, LongswordItem::createLongswordAttributes);

    public static final DeferredHolderShim<Item, LongswordItem> DIAMOND_LONGSWORD =
        registerWeapon("diamond_longsword", ToolMaterial.DIAMOND, LongswordItem::new, LongswordItem::createLongswordAttributes);

    public static final DeferredHolderShim<Item, LongswordItem> NETHERITE_LONGSWORD =
        registerWeapon("netherite_longsword", ToolMaterial.NETHERITE, LongswordItem::new, LongswordItem::createLongswordAttributes);

    public static final DeferredHolderShim<Item, DaggerItem> WOODEN_DAGGER =
        registerWeapon("wooden_dagger", ToolMaterial.WOOD, DaggerItem::new, DaggerItem::createDaggerAttributes);

    public static final DeferredHolderShim<Item, DaggerItem> STONE_DAGGER =
        registerWeapon("stone_dagger", ToolMaterial.STONE, DaggerItem::new, DaggerItem::createDaggerAttributes);

    public static final DeferredHolderShim<Item, DaggerItem> IRON_DAGGER =
        registerWeapon("iron_dagger", ToolMaterial.IRON, DaggerItem::new, DaggerItem::createDaggerAttributes);

    public static final DeferredHolderShim<Item, DaggerItem> GOLDEN_DAGGER =
        registerWeapon("golden_dagger", ToolMaterial.GOLD, DaggerItem::new, DaggerItem::createDaggerAttributes);

    public static final DeferredHolderShim<Item, DaggerItem> DIAMOND_DAGGER =
        registerWeapon("diamond_dagger", ToolMaterial.DIAMOND, DaggerItem::new, DaggerItem::createDaggerAttributes);

    public static final DeferredHolderShim<Item, DaggerItem> NETHERITE_DAGGER =
        registerWeapon("netherite_dagger", ToolMaterial.NETHERITE, DaggerItem::new, DaggerItem::createDaggerAttributes);

    public static final DeferredHolderShim<Item, GloveItem> GLOVE = REGISTRY.register("glove",
        id -> new GloveItem(properties(id).durability(1625).attributes(TieredWeaponItem.createAttributes(2.0F, 0.0F))));
    public static final DeferredHolderShim<Item, Item> BOKKEN = REGISTRY.register("bokken",
        id -> new Item(properties(id).sword(ToolMaterial.WOOD, 3, -2.4F)));

    public static final DeferredHolderShim<Item, Item> STRAY_HAT = registerArmor("stray_hat", ArmorType.HELMET);
    public static final DeferredHolderShim<Item, Item> STRAY_ROBE = registerArmor("stray_robe", ArmorType.CHESTPLATE);
    public static final DeferredHolderShim<Item, Item> STRAY_PANTS = registerArmor("stray_pants", ArmorType.LEGGINGS);

    public static final DeferredHolderShim<Item, SkillBookItem> SKILLBOOK = REGISTRY.register("skillbook",
        id -> new SkillBookItem(properties(id).rarity(Rarity.RARE).stacksTo(1)));

    private static <T extends TieredWeaponItem> DeferredHolderShim<Item, T> registerWeapon(
            String name, ToolMaterial material, Function<Item.Properties, T> factory,
            Function<ToolMaterial, ItemAttributeModifiers> attributes) {
        return REGISTRY.register(name, id -> {
            var settings = properties(id).sword(material, 0, 0).attributes(attributes.apply(material));
            if (material == ToolMaterial.NETHERITE) {
                settings.fireResistant();
            }
            return factory.apply(settings);
        });
    }

    private static DeferredHolderShim<Item, Item> registerArmor(String name, ArmorType type) {
        return REGISTRY.register(name, id -> new Item(properties(id).humanoidArmor(EpicFightArmorMaterials.STRAY_CLOTH, type)));
    }

    private static Item.Properties properties(Identifier id) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id));
    }
}
