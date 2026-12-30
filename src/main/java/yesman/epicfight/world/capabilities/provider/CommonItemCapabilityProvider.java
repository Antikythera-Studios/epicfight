package yesman.epicfight.world.capabilities.provider;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TridentItem;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.world.capabilities.item.ItemKeywordReloadListener;
import yesman.epicfight.world.capabilities.item.WeaponTypeReloadListener;
import yesman.epicfight.registry.deferred.holders.DeferredPreset;
import yesman.epicfight.registry.entries.EpicFightItemCapabilityPresets;
import yesman.epicfight.registry.entries.EpicFightItems;
import yesman.epicfight.world.capabilities.item.ArmorCapability;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.RuntimeCapability;
import yesman.epicfight.world.capabilities.item.WeaponCapability;
import yesman.epicfight.world.capabilities.item.WeaponCapabilityPresets;
import yesman.epicfight.world.item.DaggerItem;
import yesman.epicfight.world.item.GearTraits;
import yesman.epicfight.world.item.GloveItem;
import yesman.epicfight.world.item.GreatswordItem;
import yesman.epicfight.world.item.LongswordItem;
import yesman.epicfight.world.item.SpearItem;
import yesman.epicfight.world.item.TachiItem;
import yesman.epicfight.world.item.UchigatanaItem;

public final class CommonItemCapabilityProvider {
    public static final CommonItemCapabilityProvider INSTANCE = new CommonItemCapabilityProvider();
    private volatile Map<Item, CapabilityItem> capabilities = Map.of();

    private CommonItemCapabilityProvider() {}

    public void put(Item item, CapabilityItem capability) {
        var updated = new HashMap<>(this.capabilities);
        updated.put(item, capability);
        this.capabilities = Map.copyOf(updated);
    }

    public @Nullable CapabilityItem get(Item item) {
        return get(this.capabilities, item);
    }

    private static @Nullable CapabilityItem get(Map<Item, CapabilityItem> profiles, Item item) {
        CapabilityItem capability = profiles.get(item);
        return capability == null ? defaultCapability(item) : capability;
    }

    /// Stable lookup for removing modifiers applied with the previous datapack.
    public Function<ItemStack, CapabilityItem> snapshot() {
        var profiles = this.capabilities;
        return stack -> {
            CapabilityItem capability = resolve(get(profiles, stack.getItem()), stack);
            return capability == null ? CapabilityItem.EMPTY : capability;
        };
    }

    private static @Nullable CapabilityItem defaultCapability(Item item) {
        var preset = getPreset(item);
        if (preset == null || !preset.isPresent()) {
            return null;
        }
        var template = preset.value();
        if (template instanceof WeaponCapability.Builder) {
            return WeaponCapabilityPresets.registerPreset(template, item).build();
        }
        if (template instanceof ArmorCapability.Builder) {
            return ArmorCapability.builder().identifier(preset.getId()).byItem(item).build();
        }
        return template.build();
    }

    private static @Nullable DeferredPreset<? extends CapabilityItem.Builder<?>> getPreset(Item item) {
        var preset = switch (item) {
            case UchigatanaItem unused -> EpicFightItemCapabilityPresets.UCHIGATANA;
            case GreatswordItem unused -> EpicFightItemCapabilityPresets.GREATSWORD;
            case LongswordItem unused -> EpicFightItemCapabilityPresets.LONGSWORD;
            case TachiItem unused -> EpicFightItemCapabilityPresets.TACHI;
            case SpearItem unused -> EpicFightItemCapabilityPresets.SPEAR;
            case DaggerItem unused -> EpicFightItemCapabilityPresets.DAGGER;
            case GloveItem unused -> EpicFightItemCapabilityPresets.FIST;
            case ShieldItem unused -> EpicFightItemCapabilityPresets.SHIELD;
            case BowItem unused -> EpicFightItemCapabilityPresets.BOW;
            case CrossbowItem unused -> EpicFightItemCapabilityPresets.CROSSBOW;
            case TridentItem unused -> EpicFightItemCapabilityPresets.TRIDENT;
            case MapItem unused -> EpicFightItemCapabilityPresets.MAP;
            default -> null;
        };
        if (preset != null) {
            return preset;
        }

        var holder = item.builtInRegistryHolder();
        if (holder.is(ItemTags.SWORDS) || (EpicFightItems.BOKKEN.isPresent() && item == EpicFightItems.BOKKEN.get())) {
            return EpicFightItemCapabilityPresets.BOKKEN;
        }
        if (holder.is(ItemTags.PICKAXES)) {
            return EpicFightItemCapabilityPresets.PICKAXE;
        }
        if (holder.is(ItemTags.AXES)) {
            return EpicFightItemCapabilityPresets.AXE;
        }
        if (holder.is(ItemTags.SHOVELS)) {
            return EpicFightItemCapabilityPresets.SHOVEL;
        }
        if (holder.is(ItemTags.HOES)) {
            return EpicFightItemCapabilityPresets.HOE;
        }
        var slot = GearTraits.armorSlot(item);
        return slot != null && GearTraits.hasArmorDefense(item, slot) ? EpicFightItemCapabilityPresets.ARMOR : null;
    }

    public void clear() {
        this.capabilities = Map.of();
    }

    public void addDefaultItems() {
        this.replaceDatapackItems(this.capabilities);
    }

    public void replaceDatapackItems(Map<Item, CapabilityItem> profiles) {
        var complete = new HashMap<>(profiles);
        var keywords = ItemKeywordReloadListener.getRegexes();
        BuiltInRegistries.ITEM.entrySet().forEach(entry -> {
            Item item = entry.getValue();
            if (!(item instanceof BlockItem) && !complete.containsKey(item)) {
                var configured = keywordCapability(entry.getKey().identifier(), item, keywords);
                var capability = configured == null ? defaultCapability(item) : configured;
                if (capability != null) {
                    complete.put(item, capability);
                }
            }
        });
        this.capabilities = Map.copyOf(complete);
    }

    private static @Nullable CapabilityItem keywordCapability(Identifier itemId, Item item, Map<Identifier, ItemKeywordReloadListener.ItemRegex> keywords) {
        for (var entry : keywords.entrySet()) {
            if (entry.getValue().matchesAny(itemId.toString())) {
                var builder = WeaponTypeReloadListener.get(entry.getKey());
                if (builder != null) {
                    return builder.apply(item).build();
                }
            }
        }
        return null;
    }

    public @Nullable CapabilityItem getCapability(ItemStack stack, Void context) {
        return resolve(this.get(stack.getItem()), stack);
    }

    private static @Nullable CapabilityItem resolve(@Nullable CapabilityItem capability, ItemStack stack) {
        return capability instanceof RuntimeCapability ? capability.findRecursive(stack) : capability;
    }
}
