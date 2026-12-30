package yesman.epicfight.api.data.reloader;

import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.gson.JsonElement;
import com.mojang.datafixers.util.Pair;
import io.netty.util.internal.StringUtil;
import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import it.unimi.dsi.fastutil.objects.Object2DoubleOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.EpicFight;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.LivingMotion;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.ParseUtil;
import yesman.epicfight.client.events.engine.RenderEngine;
import yesman.epicfight.client.mesh.HumanoidMesh;
import yesman.epicfight.data.conditions.Condition;
import yesman.epicfight.data.conditions.entity.HasCustomTag;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.model.armature.HumanoidArmature;
import yesman.epicfight.main.EpicFightSharedConstants;
import yesman.epicfight.network.server.SPDatapackSync;
import yesman.epicfight.particle.HitParticleType;
import yesman.epicfight.registry.entries.EpicFightAttributes;
import yesman.epicfight.registry.entries.EpicFightConditions;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.registry.entries.EpicFightSounds;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.*;
import yesman.epicfight.world.capabilities.item.Style;
import yesman.epicfight.world.capabilities.item.WeaponCategory;
import yesman.epicfight.world.capabilities.provider.ExtraEntryProvider;
import yesman.epicfight.world.damagesource.StunType;
import yesman.epicfight.world.entity.ai.goal.CombatBehaviors;
import yesman.epicfight.world.entity.ai.goal.CombatBehaviors.Behavior;
import yesman.epicfight.world.entity.ai.goal.CombatBehaviors.BehaviorSeries;

import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;

public class MobPatchReloadListener extends SimpleJsonResourceReloadListener<JsonElement> {
	public static final String DIRECTORY = "epicfight_mobpatch";

	private static volatile Map<EntityType<?>, CompoundTag> TAGMAP = Map.of();
	
	public MobPatchReloadListener() {
		super(ExtraCodecs.JSON, FileToIdConverter.json(DIRECTORY));
	}
	

    @Override
    protected void apply(Map<Identifier, JsonElement> entries, ResourceManager resources, ProfilerFiller profiler) {
        Map<EntityType<?>, CompoundTag> clientData = new LinkedHashMap<>();
        Map<EntityType<?>, Function<Entity, EntityPatch<?>>> providers = new LinkedHashMap<>();
        entries.forEach((id, value) -> {
            EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
            if (entityType == null) {
                EpicFight.LOGGER.warn("Mob patch names an unknown entity type {}", id);
                return;
            }
            try {
                CompoundTag tag = TagParser.parseCompoundFully(value.toString());
                var payload = filterClientData(tag);
                var provider = deserialize(entityType, tag, false, resources);
                clientData.put(entityType, payload);
                providers.put(entityType, provider::get);
            } catch (Exception exception) {
                EpicFight.LOGGER.warn("Cannot load mob patch {}: {}", id, exception.getMessage());
            }
        });
        EpicFightCapabilities.ENTITY_PATCH_PROVIDER.replaceDatapackEntities(false, providers);
        TAGMAP = Map.copyOf(clientData);
    }

	public static abstract class AbstractMobPatchProvider {
		public abstract EntityPatch<?> get(Entity entity);
	}
	
	public static class NullPatchProvider extends AbstractMobPatchProvider {
		@Override
		public EntityPatch<?> get(Entity entity) {
			return null;
		}
	}
	
	public static class BranchProvider extends AbstractMobPatchProvider {
		protected List<Pair<HasCustomTag, AbstractMobPatchProvider>> providers = Lists.newArrayList();
		protected AbstractMobPatchProvider defaultProvider;
		
		@Override
		public EntityPatch<?> get(Entity entity) {
			for (Pair<HasCustomTag, AbstractMobPatchProvider> provider : this.providers) {
				if (provider.getFirst().predicate(entity)) {
					return provider.getSecond().get(entity);
				}
			}
			
			return this.defaultProvider.get(entity);
		}
	}
	
	public static class MobPatchPresetProvider extends AbstractMobPatchProvider {
		protected final Function<Entity, EntityPatch<?>> presetProvider;
		
		public MobPatchPresetProvider(Function<Entity, EntityPatch<?>> presetProvider) {
			this.presetProvider = presetProvider;
		}
		
		@Override
		public EntityPatch<?> get(Entity entity) {
			return this.presetProvider.apply(entity);
		}
	}
	
	public static class CustomHumanoidMobPatchProvider extends CustomMobPatchProvider {
		protected Map<WeaponCategory, Map<Style, CombatBehaviors.Builder<HumanoidMobPatch<?>>>> humanoidCombatBehaviors;
		protected Map<WeaponCategory, Map<Style, Set<Pair<LivingMotion, AnimationAccessor<? extends StaticAnimation>>>>> humanoidWeaponMotions;
		
		@Override
		public EntityPatch<?> get(Entity entity) {
			if (this.humanoidCombatBehaviors == null && !entity.level().isClientSide()) {
                EpicFight.LOGGER.warn("Custom humanoid mob capability undefined combat behaviors");
				return null;
			}
			
			if (this.humanoidWeaponMotions == null && !entity.level().isClientSide()) {
                EpicFight.LOGGER.warn("Custom humanoid mob capability undefined weapon motions");
				return null;
			}
			
			if (!(entity instanceof PathfinderMob pathfinderMob)) {
                EpicFight.LOGGER.warn(entity.getClass().getSimpleName() + " is not a subtype of Pathfinder Mob");
				return null;
			}
			
			return new CustomHumanoidMobPatch<> (pathfinderMob, this.faction, this);
		}
		
		public Map<WeaponCategory, Map<Style, Set<Pair<LivingMotion, AnimationAccessor<? extends StaticAnimation>>>>> getHumanoidWeaponMotions() {
			return this.humanoidWeaponMotions;
		}
		
		public Map<WeaponCategory, Map<Style, CombatBehaviors.Builder<HumanoidMobPatch<?>>>> getHumanoidCombatBehaviors() {
			return this.humanoidCombatBehaviors;
		}
	}
	
	public static class CustomMobPatchProvider extends AbstractMobPatchProvider {
		protected CombatBehaviors.Builder<?> combatBehaviorsBuilder;
		protected List<Pair<LivingMotion, AnimationAccessor<? extends StaticAnimation>>> defaultAnimations;
		protected Map<StunType, AnimationAccessor<? extends StaticAnimation>> stunAnimations;
		protected Object2DoubleMap<Holder<Attribute>> attributeValues;
		protected Faction faction;
		protected double chasingSpeed = 1.0D;
		protected float scale;
		protected SoundEvent swingSound = EpicFightSounds.WHOOSH.get();
		protected SoundEvent hitSound = EpicFightSounds.BLUNT_HIT.get();
		protected HitParticleType hitParticle = EpicFightParticles.HIT_BLUNT.get();
		
		@Override
		public EntityPatch<?> get(Entity entity) {
			if (this.combatBehaviorsBuilder == null && !entity.level().isClientSide()) {
                EpicFight.LOGGER.warn("Combat behavior undefined for mob capability of " + entity.getClass());
				return null;
			}
			
			if (!(entity instanceof PathfinderMob pathfinderMob)) {
                EpicFight.LOGGER.warn(entity.getClass().getSimpleName() + " is not a subtype of Pathfinder Mob");
				return null;
			}
			
			return new CustomMobPatch<> (pathfinderMob, this.faction, this);
		}

		public CombatBehaviors.Builder<?> getCombatBehaviorsBuilder() {
			return this.combatBehaviorsBuilder;
		}
		
		public List<Pair<LivingMotion, AnimationAccessor<? extends StaticAnimation>>> getDefaultAnimations() {
			return this.defaultAnimations;
		}

		public Map<StunType, AnimationAccessor<? extends StaticAnimation>> getStunAnimations() {
			return this.stunAnimations;
		}

		public Object2DoubleMap<Holder<Attribute>> getAttributeValues() {
			return this.attributeValues;
		}
		
		public double getChasingSpeed() {
			return this.chasingSpeed;
		}
		
		public float getScale() {
			return this.scale;
		}
		
		public SoundEvent getSwingSound() {
			return this.swingSound;
		}
		
		public SoundEvent getHitSound() {
			return this.hitSound;
		}
		
		public HitParticleType getHitParticle() {
			return this.hitParticle;
		}
	}
	
	public static AbstractMobPatchProvider deserialize(EntityType<?> entityType, CompoundTag tag, boolean clientSide, ResourceManager resourceManager) {
		AbstractMobPatchProvider provider = null;
		int i = 0;
		boolean hasBranch = tag.contains(String.format("branch_%d", i));
		
		if (hasBranch) {
			provider = new BranchProvider();
			((BranchProvider)provider).defaultProvider = deserializeMobPatchProvider(entityType, tag, clientSide, resourceManager);
		} else {
			provider = deserializeMobPatchProvider(entityType, tag, clientSide, resourceManager);
		}
		
		while (hasBranch) {
			CompoundTag branchTag = tag.getCompoundOrEmpty(String.format("branch_%d", i));
			((BranchProvider)provider).providers.add(Pair.of(deserializeBranchPredicate(branchTag.getCompoundOrEmpty("condition")), deserialize(entityType, branchTag, clientSide, resourceManager)));
			hasBranch = tag.contains(String.format("branch_%d", ++i));
		}
		
		return provider;
	}
	
	public static HasCustomTag deserializeBranchPredicate(CompoundTag tag) {
		String predicateType = tag.getStringOr("predicate", "");
		HasCustomTag predicate = null;
		
		if ("has_tags".equals(predicateType)) {
			if (tag.getList("tags").isEmpty()) {
                EpicFight.LOGGER.info("Mob capability deserializing exception: Can't find a proper argument for %s. [identifier: %s, type: %s]".formatted("has_tags", "tags", "string list"));
			}
			
			predicate = new HasCustomTag(ParseUtil.getTypedList(tag, "tags", Tag.TAG_STRING));
		}
		
		if (predicate == null) {
			throw new IllegalArgumentException("Mob capability deserializing exception: No predicate type: " + predicateType);
		}
		
		return predicate;
	}

    public static AbstractMobPatchProvider deserializeMobPatchProvider(EntityType<?> entityType, CompoundTag tag, boolean clientSide, ResourceManager resourceManager) {
        return deserializeMobPatchProvider(entityType, tag, clientSide, resourceManager, null);
    }

    /// @deprecated Use Non-datapack sensitive version. [#deserialize(EntityType, CompoundTag, boolean, ResourceManager)]
    /// @param extraEntryProvider Returns extra-entry created in runtime. (Datapack editor) Exists to access armatures and meshes
    public static AbstractMobPatchProvider deserializeMobPatchProvider(EntityType<?> entityType, CompoundTag tag, boolean clientSide, ResourceManager resourceManager, @Nullable ExtraEntryProvider extraEntryProvider) {
		boolean disabled = tag.contains("disabled") && tag.getBooleanOr("disabled", false);
		
		if (disabled) {
			return new NullPatchProvider();
		} else if (tag.contains("preset")) {
			String presetName = tag.getStringOr("preset", "");
			Function<Entity, EntityPatch<?>> preset = EpicFightCapabilities.ENTITY_PATCH_PROVIDER.get(presetName);
            if (extraEntryProvider == null) Armatures.registerEntityTypeArmatureByPreset(entityType, presetName); // Register armature when it's not loaded from datapack
            return new MobPatchPresetProvider(preset);
		} else {
			boolean humanoid = tag.getBooleanOr("isHumanoid", false);
			CustomMobPatchProvider provider = humanoid ? new CustomHumanoidMobPatchProvider() : new CustomMobPatchProvider();
			provider.attributeValues = deserializeAttributes(tag.getCompoundOrEmpty("attributes"));
			Identifier modelLocation = Identifier.parse(tag.getStringOr("model", ""));
			Identifier armatureId = Identifier.parse(tag.getStringOr("armature", ""));
			
			if (EpicFightSharedConstants.isPhysicalClient()) {
                if (extraEntryProvider == null) Meshes.getOrCreate(modelLocation, (jsonAssetLoader) -> jsonAssetLoader.loadSkinnedMesh(humanoid ? HumanoidMesh::new : SkinnedMesh::new)); // Register mesh when it's not loaded from datapack
			}

            if (extraEntryProvider == null) Armatures.registerEntityTypeArmature(entityType, Armatures.getOrCreate(armatureId, humanoid ? HumanoidArmature::new : Armature::new)); // Register armature when it's not loaded from datapack
			
			provider.defaultAnimations = deserializeDefaultAnimations(tag.getCompoundOrEmpty("default_livingmotions"));
			provider.faction = Faction.ENUM_MANAGER.getOrThrow(tag.getStringOr("faction", ""));
			
			provider.scale = (float)tag.getCompoundOrEmpty("attributes").getDoubleOr("scale", 1.0);

            if (tag.contains("swing_sound")) {
                SoundEvent soundEvent = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(tag.getStringOr("swing_sound", "")));

                if (soundEvent == null) {
                    EpicFight.LOGGER.warn("Can't find a swing sound {} for the next mot patch: {}", tag.getStringOr("swing_sound", ""), entityType.toString());
                } else {
                    provider.swingSound = soundEvent;
                }
            }

            if (tag.contains("hit_sound")) {
                SoundEvent soundEvent = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(tag.getStringOr("hit_sound", "")));

                if (soundEvent == null) {
                    EpicFight.LOGGER.warn("Can't find a hit sound {} for the next mot patch: {}", tag.getStringOr("hit_sound", ""), entityType.toString());
                } else {
                    provider.hitSound = soundEvent;
                }
            }

            if (tag.contains("hit_particle")) {
                HitParticleType hitParticle = (HitParticleType)BuiltInRegistries.PARTICLE_TYPE.getValue(Identifier.parse(tag.getStringOr("hit_particle", "")));

                if (hitParticle == null) {
                    EpicFight.LOGGER.warn("Can't find a hit particle type {} for the next mot patch: {}", tag.getStringOr("hit_particle", ""), entityType.toString());
                } else {
                    provider.hitParticle = hitParticle;
                }
            }
			
			if (!clientSide) {
				provider.stunAnimations = deserializeStunAnimations(tag.getCompoundOrEmpty("stun_animations"));
				
				if (tag.getCompoundOrEmpty("attributes").contains("chasing_speed")) {
					provider.chasingSpeed = tag.getCompoundOrEmpty("attributes").getDoubleOr("chasing_speed", 0.0);
				}
				
				if (humanoid) {
					CustomHumanoidMobPatchProvider humanoidProvider = (CustomHumanoidMobPatchProvider)provider;
					humanoidProvider.humanoidCombatBehaviors = deserializeHumanoidCombatBehaviors(ParseUtil.getTypedList(tag, "combat_behavior", Tag.TAG_COMPOUND));
					humanoidProvider.humanoidWeaponMotions = deserializeHumanoidWeaponMotions(ParseUtil.getTypedList(tag, "humanoid_weapon_motions", Tag.TAG_COMPOUND));
				} else {
					provider.combatBehaviorsBuilder = deserializeCombatBehaviorsBuilder(ParseUtil.getTypedList(tag, "combat_behavior", Tag.TAG_COMPOUND));
				}
			}
			
			return provider;
		}
	}
	
	public static Map<WeaponCategory, Map<Style, CombatBehaviors.Builder<HumanoidMobPatch<?>>>> deserializeHumanoidCombatBehaviors(ListTag tag) {
		Map<WeaponCategory, Map<Style, CombatBehaviors.Builder<HumanoidMobPatch<?>>>> combatBehaviorsMapBuilder = Maps.newHashMap();
		
		for (int i = 0; i < tag.size(); i++) {
			CompoundTag combatBehavior = tag.getCompoundOrEmpty(i);
			ListTag categories = ParseUtil.getTypedList(combatBehavior, "weapon_categories", 8);
			Style style = Style.ENUM_MANAGER.getOrThrow(combatBehavior.getStringOr("style", ""));
			CombatBehaviors.Builder<HumanoidMobPatch<?>> builder = deserializeCombatBehaviorsBuilder(ParseUtil.getTypedList(combatBehavior, "behavior_series", Tag.TAG_COMPOUND));
			
			for (int j = 0; j < categories.size(); j++) {
				WeaponCategory category = WeaponCategory.ENUM_MANAGER.getOrThrow(categories.getStringOr(j, ""));
				combatBehaviorsMapBuilder.computeIfAbsent(category, (key) -> Maps.newHashMap());
				combatBehaviorsMapBuilder.get(category).put(style, builder);
			}
		}
		
		return combatBehaviorsMapBuilder;
	}
	
	public static List<Pair<LivingMotion, AnimationAccessor<? extends StaticAnimation>>> deserializeDefaultAnimations(CompoundTag defaultLivingmotions) {
		List<Pair<LivingMotion, AnimationAccessor<? extends StaticAnimation>>> defaultAnimations = Lists.newArrayList();
		
		for (String key : defaultLivingmotions.keySet()) {
			String animation = defaultLivingmotions.getStringOr(key, "");
			defaultAnimations.add(Pair.of(LivingMotion.ENUM_MANAGER.getOrThrow(key), AnimationManager.byKey(animation)));
		}
		
		return defaultAnimations;
	}
	
	public static Map<StunType, AnimationAccessor<? extends StaticAnimation>> deserializeStunAnimations(CompoundTag tag) {
		Map<StunType, AnimationAccessor<? extends StaticAnimation>> stunAnimations = Maps.newHashMap();
		
		for (StunType stunType : StunType.values()) {
			String lowerCaseName = tag.getStringOr(stunType.name().toLowerCase(Locale.ROOT), "");
			
			if (!StringUtil.isNullOrEmpty(lowerCaseName)) {
				stunAnimations.put(stunType, AnimationManager.byKey(lowerCaseName));
			}
		}
		
		return stunAnimations;
	}
	
	public static Object2DoubleMap<Holder<Attribute>> deserializeAttributes(CompoundTag tag) {
		Object2DoubleMap<Holder<Attribute>> attributes = new Object2DoubleOpenHashMap<>();
		attributes.put(EpicFightAttributes.IMPACT.asHolder(), tag.getDoubleOr("impact", 0.5D));
		attributes.put(EpicFightAttributes.ARMOR_NEGATION.asHolder(), tag.getDoubleOr("armor_negation", 0.0D));
		attributes.put(EpicFightAttributes.MAX_STRIKES.asHolder(), (double)tag.getIntOr("max_strikes", 1));
		attributes.put(EpicFightAttributes.STUN_ARMOR.asHolder(), tag.getDoubleOr("stun_armor", 0.0D));
		
		tag.getDouble("attack_damage").ifPresent(damage -> attributes.put(Attributes.ATTACK_DAMAGE, damage.doubleValue()));
		
		return attributes;
	}
	
	public static Map<WeaponCategory, Map<Style, Set<Pair<LivingMotion, AnimationAccessor<? extends StaticAnimation>>>>> deserializeHumanoidWeaponMotions(ListTag tag) {
		Map<WeaponCategory, Map<Style, Set<Pair<LivingMotion, AnimationAccessor<? extends StaticAnimation>>>>> map = Maps.newHashMap();
		
		for (int i = 0; i < tag.size(); i++) {
			ImmutableSet.Builder<Pair<LivingMotion, AnimationAccessor<? extends StaticAnimation>>> motions = ImmutableSet.builder();
			CompoundTag weaponMotionTag = tag.getCompoundOrEmpty(i);
			Style style = Style.ENUM_MANAGER.getOrThrow(weaponMotionTag.getStringOr("style", ""));
			CompoundTag motionsTag = weaponMotionTag.getCompoundOrEmpty("livingmotions");
			
			for (String key : motionsTag.keySet()) {
				motions.add(Pair.of(LivingMotion.ENUM_MANAGER.getOrThrow(key), AnimationManager.byKey(motionsTag.getStringOr(key, ""))));
			}
			
			Tag weaponTypeTag = weaponMotionTag.get("weapon_categories");
			
			if (weaponTypeTag instanceof StringTag weaponType) {
				WeaponCategory weaponCategory = WeaponCategory.ENUM_MANAGER.getOrThrow(weaponType.value());
				if (!map.containsKey(weaponCategory)) {
					map.put(weaponCategory, Maps.newHashMap());
				}
				map.get(weaponCategory).put(style, motions.build());
				
			} else if (weaponTypeTag instanceof ListTag weaponTypesTag) {

				for (int j = 0; j < weaponTypesTag.size(); j++) {
					WeaponCategory weaponCategory = WeaponCategory.ENUM_MANAGER.getOrThrow(weaponTypesTag.getStringOr(j, ""));
					if (!map.containsKey(weaponCategory)) {
						map.put(weaponCategory, Maps.newHashMap());
					}
					map.get(weaponCategory).put(style, motions.build());
				}
			}
		}
		
		return map;
	}
	
	public static <T extends MobPatch<?>> CombatBehaviors.Builder<T> deserializeCombatBehaviorsBuilder(ListTag tag) {
		CombatBehaviors.Builder<T> builder = CombatBehaviors.builder();
		
		for (int i = 0; i < tag.size(); i++) {
			CompoundTag behaviorSeries = tag.getCompoundOrEmpty(i);
			float weight = (float)behaviorSeries.getDoubleOr("weight", 0.0);
			int cooldown = behaviorSeries.contains("cooldown") ? behaviorSeries.getIntOr("cooldown", 0) : 0;
			boolean canBeInterrupted = behaviorSeries.contains("canBeInterrupted") && behaviorSeries.getBooleanOr("canBeInterrupted", false);
			boolean looping = behaviorSeries.contains("looping") && behaviorSeries.getBooleanOr("looping", false);
			ListTag behaviorList = ParseUtil.getTypedList(behaviorSeries, "behaviors", Tag.TAG_COMPOUND);
			BehaviorSeries.Builder<T> behaviorSeriesBuilder = BehaviorSeries.builder();
			behaviorSeriesBuilder.weight(weight).cooldown(cooldown).canBeInterrupted(canBeInterrupted).looping(looping);
			
			for (int j = 0; j < behaviorList.size(); j++) {
				Behavior.Builder<T> behaviorBuilder = Behavior.builder();
				CompoundTag behavior = behaviorList.getCompoundOrEmpty(j);
				String animationName = behavior.getStringOr("animation", "");
				AnimationAccessor<? extends StaticAnimation> animation = AnimationManager.byKey(animationName);
				
				if (animation == null) {
					throw new NoSuchElementException("No animation named " + animationName);
				}
				
				ListTag conditionList = ParseUtil.getTypedList(behavior, "conditions", Tag.TAG_COMPOUND);
				behaviorBuilder.animationBehavior(animation);
				
				for (int k = 0; k < conditionList.size(); k++) {
					CompoundTag condition = conditionList.getCompoundOrEmpty(k);
					Condition<T> predicate = deserializeBehaviorPredicate(condition.getStringOr("predicate", ""), condition);
					behaviorBuilder.predicate(predicate);
				}
				
				behaviorSeriesBuilder.nextBehavior(behaviorBuilder);
			}
			
			builder.newBehaviorSeries(behaviorSeriesBuilder);
		}
		
		return builder;
	}
	
	public static <T extends MobPatch<?>> Condition<T> deserializeBehaviorPredicate(String type, CompoundTag args) {
		Identifier rl;
		
		if (type.contains(":")) {
			rl = Identifier.parse(type);
		} else {
			rl = EpicFight.identifier(type);
		}
		
		Supplier<Condition<T>> predicateProvider = EpicFightConditions.getConditionOrNull(rl);
        if (predicateProvider == null) {
            throw new IllegalArgumentException("Unknown mob behavior condition " + rl);
        }
        return predicateProvider.get().read(args);
	}
	

    public static CompoundTag filterClientData(CompoundTag tag) {
        return MobPatchClientData.snapshot(tag);
    }

    public static CompoundTag extractBranch(CompoundTag extract, CompoundTag original) {
        return MobPatchClientData.extractBranch(extract, original);
    }

    public static Stream<CompoundTag> getDataStream() {
        return TAGMAP.entrySet().stream().map(entry -> {
            CompoundTag payload = entry.getValue().copy();
            payload.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(entry.getKey()).toString());
            return payload;
        });
    }

    public static void processServerPacket(SPDatapackSync packet) {
        Map<EntityType<?>, Function<Entity, EntityPatch<?>>> providers = new LinkedHashMap<>();
        var renderer = RenderEngine.getInstance();
        renderer.clearCustomEntityRenderers();
        ResourceManager resources = Minecraft.getInstance().getResourceManager();
        for (CompoundTag tag : packet.tags()) {
            Identifier id = Identifier.tryParse(tag.getStringOr("id", ""));
            EntityType<?> entityType = id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
            if (entityType == null) {
                EpicFight.LOGGER.warn("Skipping mob patch with unknown entity ID {}", id);
                continue;
            }
            try {
                var provider = deserialize(entityType, tag, true, resources);
                providers.put(entityType, provider::get);
                if (!tag.getBooleanOr("disabled", false)) {
                    String rendererId = tag.getString("preset").orElseGet(() -> tag.getStringOr("renderer", ""));
                    renderer.registerCustomEntityRenderer(entityType, rendererId, tag);
                }
            } catch (Exception exception) {
                EpicFight.LOGGER.warn("Cannot load synced mob patch {}: {}", id, exception.getMessage());
            }
        }
        EpicFightCapabilities.ENTITY_PATCH_PROVIDER.replaceDatapackEntities(true, providers);
    }
}
