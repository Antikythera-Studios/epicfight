package yesman.epicfight.world.capabilities.item;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.gson.JsonElement;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.datafixers.util.Pair;
import io.netty.util.internal.StringUtil;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.EpicFight;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.LivingMotion;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.registry.WeaponCapabilityPresetRegistryEvent;
import yesman.epicfight.api.ex_cap.managers.ItemPresetManager;
import yesman.epicfight.api.ex_cap.modules.core.events.ExCapBuilderCreationEvent;
import yesman.epicfight.data.conditions.Condition.EntityPatchCondition;
import yesman.epicfight.gameasset.ColliderPreset;
import yesman.epicfight.network.server.SPDatapackSync;
import yesman.epicfight.particle.HitParticleType;
import yesman.epicfight.registry.EpicFightRegistries;
import yesman.epicfight.registry.entries.EpicFightConditions;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.provider.ExtraEntryProvider;

import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

public class WeaponTypeReloadListener extends SimpleJsonResourceReloadListener<JsonElement> {
    public static void registerDefaultWeaponTypes() {
        // Ensure ItemPresetManager.BUILDERS is populated from the registry before exporting.
        // This is safe to call multiple times — acceptEvent() clears and rebuilds.
        if (ItemPresetManager.getEntries().isEmpty()) {
            ExCapBuilderCreationEvent builderEvent = EpicFightEventHooks.Registry.EX_CAP_BUILDER_CREATION.post(new ExCapBuilderCreationEvent());
            ItemPresetManager.acceptEvent(builderEvent);
        }

        Map<Identifier, Function<Item, ? extends CapabilityItem.Builder<?>>> typeEntry = Maps.newHashMap();

        WeaponCapabilityPresetRegistryEvent weaponCapabilityPresetRegistryEvent = new WeaponCapabilityPresetRegistryEvent(typeEntry);
        EpicFightEventHooks.Registry.WEAPON_CAPABILITY_PRESET.post(weaponCapabilityPresetRegistryEvent);
        PRESETS.putAll(weaponCapabilityPresetRegistryEvent.getTypeEntry());
        ItemPresetManager.export(PRESETS);
    }

    public static final String DIRECTORY = "capabilities/weapons/types";

    private static final Map<Identifier, Function<Item, ? extends CapabilityItem.Builder<?>>> PRESETS = Maps.newHashMap();
    private static final Map<Identifier, CompoundTag> CAPABILITY_COMPOUNDS = Maps.newHashMap();

    public WeaponTypeReloadListener() {
        super(ExtraCodecs.JSON, FileToIdConverter.json(DIRECTORY));
    }

    @Override
    protected void apply(Map<Identifier, JsonElement> packEntry, ResourceManager resourceManager, ProfilerFiller profilerFiller) {
        clear();
        CAPABILITY_COMPOUNDS.clear();
        packEntry.forEach((key, value) -> {
            try {
                CompoundTag tag = TagParser.parseCompoundFully(value.toString());
                CAPABILITY_COMPOUNDS.put(key, tag);
                PRESETS.put(key, item -> deserializeWeaponCapabilityBuilder(key, tag));
            } catch (CommandSyntaxException exception) {
                EpicFight.LOGGER.warn("Invalid weapon type datapack {}: {}", key, exception.getMessage());
            }
        });
    }

    public static Function<Item, ? extends CapabilityItem.Builder<?>> getOrThrow(String typeName) {
        Identifier rl = Identifier.parse(typeName);

        if (!PRESETS.containsKey(rl)) {
            throw new IllegalArgumentException("Can't find weapon type: " + rl);
        }

        return PRESETS.get(rl);
    }

    public static Function<Item, ? extends CapabilityItem.Builder<?>> get(String typeName) {
        return get(Identifier.parse(typeName));
    }

    public static Function<Item, ? extends CapabilityItem.Builder<?>> get(Identifier typeName) {
        return PRESETS.get(typeName);
    }

    public static <T extends CapabilityItem.Builder<?>> void register(Identifier rl, T builder) {
        PRESETS.put(rl, (item) -> builder);
    }

    public static WeaponCapability.Builder deserializeWeaponCapabilityBuilder(Identifier rl, CompoundTag tag) {
        return deserializeWeaponCapabilityBuilder(rl, tag, null);
    }

    /// @deprecated Use Non-datapack sensitive version. [#deserializeWeaponCapabilityBuilder(Identifier, CompoundTag)]
    /// @param extraEntryProvider Returns extra-entry created in runtime. (Datapack editor) Exists to access animations
    @Deprecated
    @SuppressWarnings("unchecked")
    public static WeaponCapability.Builder deserializeWeaponCapabilityBuilder(Identifier rl, CompoundTag tag, @Nullable ExtraEntryProvider extraEntryProvider) {
        WeaponCapability.Builder builder = WeaponCapability.builder();

        if (!tag.contains("category") || StringUtil.isNullOrEmpty(tag.getStringOr("category", ""))) {
            throw new IllegalArgumentException("Define weapon category.");
        }

        builder.category(WeaponCategory.ENUM_MANAGER.getOrThrow(tag.getStringOr("category", "")));
        builder.collider(ColliderPreset.deserializeSimpleCollider(tag.getCompoundOrEmpty("collider")));
        builder.canBePlacedOffhand(!tag.contains("usable_in_offhand") || tag.getBooleanOr("usable_in_offhand", false));

        if (tag.contains("hit_particle")) {
            Optional<Holder.Reference<ParticleType<?>>> particleType = BuiltInRegistries.PARTICLE_TYPE.get(Identifier.parse(tag.getStringOr("hit_particle", "")));
            particleType.ifPresent( particleHolder -> {
                if (!(particleHolder.value() instanceof HitParticleType)) {
                    EpicFight.LOGGER.warn("{} is not a hit particle type in {}", tag.getStringOr("hit_particle", ""), rl);
                } else {
                    builder.hitParticle(particleHolder);
                }
            });

        }

        if (tag.contains("swing_sound")) {
            Holder<SoundEvent> sound = BuiltInRegistries.SOUND_EVENT.get(Identifier.parse(tag.getStringOr("swing_sound", ""))).get();

            builder.swingSound(sound);
        }

        if (tag.contains("hit_sound")) {
            Holder<SoundEvent> sound = BuiltInRegistries.SOUND_EVENT.get(Identifier.parse(tag.getStringOr("hit_sound", ""))).get();

            builder.hitSound(sound);
        }

        CompoundTag combosTag = tag.getCompoundOrEmpty("combos");

        for (String key : combosTag.keySet()) {
            Style style = Style.ENUM_MANAGER.getOrThrow(key);
            ListTag comboAnimations = combosTag.getListOrEmpty(key);
            List<AnimationAccessor<? extends AttackAnimation>> anims = new ArrayList<>();

            for (int i = 0; i < comboAnimations.size(); i++) {
                String animId = comboAnimations.getStringOr(i, "");
                AnimationAccessor<? extends AttackAnimation> animation = extraEntryProvider == null ? AnimationManager.byKey(animId) : extraEntryProvider.getExtraOrBuiltInAnimation(animId);

                if (animation == null) {
                    EpicFight.LOGGER.warn("Can't find an animation named {} in {}", comboAnimations.getStringOr(i, ""), rl);
                } else {
                    anims.add(animation);
                }
            }

            builder.newStyleCombo(style, anims.toArray(new AnimationAccessor[0]));
        }

        CompoundTag innateSkillsTag = tag.getCompoundOrEmpty("innate_skills");

        for (String key : innateSkillsTag.keySet()) {
            Style style = Style.ENUM_MANAGER.getOrThrow(key);
            Skill skill = EpicFightRegistries.SKILL.getValue(Identifier.parse(innateSkillsTag.getStringOr(key, "")));

            builder.innateSkill(style, itemstack -> skill);
        }

        CompoundTag livingmotionModifierTag = tag.getCompoundOrEmpty("livingmotion_modifier");

        for (String sStyle : livingmotionModifierTag.keySet()) {
            Style style = Style.ENUM_MANAGER.getOrThrow(sStyle);
            CompoundTag styleAnimationTag = livingmotionModifierTag.getCompoundOrEmpty(sStyle);

            for (String sLivingmotion : styleAnimationTag.keySet()) {
                LivingMotion livingmotion = LivingMotion.ENUM_MANAGER.getOrThrow(sLivingmotion);

                String animId = styleAnimationTag.getStringOr(sLivingmotion, "");
                // Older weapon packs named the forward clips. The registered animations expose all aim angles.
                String registeredId = switch (animId) {
                    case "epicfight:biped/combat/javelin_aim_mid" -> "epicfight:biped/combat/javelin_aim";
                    case "epicfight:biped/combat/javelin_throw_mid" -> "epicfight:biped/combat/javelin_throw";
                    default -> animId;
                };
                AnimationAccessor<? extends AttackAnimation> animation = extraEntryProvider == null ? AnimationManager.byKey(registeredId) : extraEntryProvider.getExtraOrBuiltInAnimation(registeredId);

                if (animation == null) {
                    EpicFight.LOGGER.warn("No animation named {} for {} in weapon type {}", animId, sLivingmotion, rl);
                } else {
                    builder.livingMotionModifier(style, livingmotion, animation);
                }
            }
        }

        CompoundTag stylesTag = tag.getCompoundOrEmpty("styles");
        final List<Pair<Predicate<LivingEntityPatch<?>>, Style>> conditions = Lists.newArrayList();
        final Style defaultStyle = Style.ENUM_MANAGER.getOrThrow(stylesTag.getStringOr("default", ""));

        for (Tag caseTag : stylesTag.getListOrEmpty("cases")) {
            CompoundTag caseCompTag = (CompoundTag)caseTag;
            List<EntityPatchCondition> conditionList = Lists.newArrayList();

            for (Tag offhandTag : caseCompTag.getListOrEmpty("conditions")) {
                CompoundTag offhandCompound = (CompoundTag)offhandTag;
                Supplier<EntityPatchCondition> conditionProvider = EpicFightConditions.getConditionOrThrow(Identifier.parse(offhandCompound.getStringOr("predicate", "")));
                EntityPatchCondition condition = conditionProvider.get();
                condition.read(offhandCompound);
                conditionList.add(condition);
            }

            conditions.add(Pair.of((entitypatch) -> {
                for (EntityPatchCondition condition : conditionList) {
                    if (!condition.predicate(entitypatch)) {
                        return false;
                    }
                }

                return true;
            }, Style.ENUM_MANAGER.getOrThrow(caseCompTag.getStringOr("style", ""))));
        }

        builder.styleProvider((entitypatch) -> {
            for (Pair<Predicate<LivingEntityPatch<?>>, Style> entry : conditions) {
                if (entry.getFirst().test(entitypatch)) {
                    return entry.getSecond();
                }
            }

            return defaultStyle;
        });

        if (tag.contains("offhand_item_compatible_predicate")) {
            ListTag offhandValidatorList = tag.getListOrEmpty("offhand_item_compatible_predicate");
            List<EntityPatchCondition> conditionList = Lists.newArrayList();

            for (Tag offhandTag : offhandValidatorList) {
                CompoundTag offhandCompound = (CompoundTag)offhandTag;
                Supplier<EntityPatchCondition> conditionProvider = EpicFightConditions.getConditionOrThrow(Identifier.parse(offhandCompound.getStringOr("predicate", "")));
                EntityPatchCondition condition = conditionProvider.get();
                condition.read(offhandCompound);
                conditionList.add(condition);
            }

            builder.weaponCombinationPredicator((entitypatch) -> {
                for (EntityPatchCondition condition : conditionList) {
                    if (!condition.predicate(entitypatch)) {
                        return false;
                    }
                }

                return true;
            });
        }

        if (tag.contains("custom_tags")) {
            for (Tag customTag : tag.getListOrEmpty("custom_tags")) {
                customTag.asString().map(Identifier::parse).ifPresent(builder::addTag);
            }
        }

        // Add data pack path as default tag
        builder.addTag(rl);

        return builder;
    }

    public static Stream<CompoundTag> getWeaponTypeDataStream() {
        Stream<CompoundTag> tagStream = CAPABILITY_COMPOUNDS.entrySet().stream().map((entry) -> {
            CompoundTag copy = entry.getValue().copy();
            copy.putString("registry_name", entry.getKey().toString());
            return copy;
        });
        return tagStream;
    }

    public static Set<Map.Entry<Identifier, Function<Item, ? extends CapabilityItem.Builder<?>>>> entries() {
        return PRESETS.entrySet();
    }

    public static void clear() {
        PRESETS.clear();
        WeaponTypeReloadListener.registerDefaultWeaponTypes();
    }

    public static void processServerPacket(SPDatapackSync packet) {
        if (packet.packetType() != SPDatapackSync.PacketType.WEAPON_TYPE) {
            return;
        }

        clear();
        for (CompoundTag tag : packet.tags()) {
            Identifier id = tag.getString("registry_name").map(Identifier::tryParse).orElse(null);
            if (id != null) {
                PRESETS.put(id, item -> deserializeWeaponCapabilityBuilder(id, tag));
            }
        }
    }
}
