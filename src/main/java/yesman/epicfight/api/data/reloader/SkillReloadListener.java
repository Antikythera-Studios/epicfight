package yesman.epicfight.api.data.reloader;
import yesman.epicfight.EpicFight;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import yesman.epicfight.api.utils.side.ClientOnly;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.network.server.SPDatapackSync;
import yesman.epicfight.registry.EpicFightRegistries;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillCategories;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.weaponinnate.DatapackInnateSkill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.skill.PlayerSkills;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

public class SkillReloadListener extends SimpleJsonResourceReloadListener {
	private static final List<CompoundTag> SKILL_PARAMS = Lists.newArrayList();
	private static final Map<ResourceLocation, DatapackInnateSkill> DATAPACK_SKILLS = Maps.newConcurrentMap();
	private static final String DATAPACK_SKILL_TAG = "datapack_skill";
	private static final Gson GSON = (new GsonBuilder()).create();
	
	/// Like [Skill#STREAM_CODEC], but also sends datapack skills. They can arrive before their parameters do, so only packets for the client use it.
	public static final StreamCodec<RegistryFriendlyByteBuf, Holder<Skill>> STREAM_CODEC = ByteBufCodecs.holder(
		EpicFightRegistries.Keys.SKILL,
		ResourceLocation.STREAM_CODEC.<Skill>map(id -> DATAPACK_SKILLS.computeIfAbsent(id, DatapackInnateSkill::new), Skill::getRegistryName).cast()
	);
	
	public static List<CompoundTag> getSkillParams() {
		return Collections.unmodifiableList(SKILL_PARAMS);
	}
	
	public static Skill getSkill(String name) {
		ResourceLocation rl;
		
		if (name.indexOf(':') >= 0) {
			rl = ResourceLocation.parse(name);
		} else {
            rl = EpicFight.identifier(name);
		}
		
		if (EpicFightRegistries.SKILL.containsKey(rl)) {
			return EpicFightRegistries.SKILL.get(rl);
		} else {
			return DATAPACK_SKILLS.get(rl);
		}
	}
	
	/// Lists the innate skills that are defined by datapacks. They are not in the skill registry.
	public static Collection<DatapackInnateSkill> getDatapackSkills() {
		return Collections.unmodifiableCollection(DATAPACK_SKILLS.values());
	}
	
	public static Collection<Skill> getSkills(Predicate<Skill> predicate) {
		return EpicFightRegistries.SKILL.holders().map(Holder::value).filter(skill -> predicate.test(skill)).toList();
	}
	
	public static Stream<ResourceLocation> getSkillNames(Predicate<Skill> predicate) {
		return EpicFightRegistries.SKILL.holders().map(Holder::value).filter(skill -> predicate.test(skill)).map(skill -> skill.getRegistryName());
	}
	
	public static void reloadAllSkillsAnimations() {
		EpicFightRegistries.SKILL.holders().map(Holder::value).forEach((skill) -> {
			try {
				skill.registerPropertiesToAnimation();
			} catch (NullPointerException e) {
				// Animation accessors may not be loaded yet during early resource reload
			}
		});
	}
	
    @ClientOnly
	public static void processServerPacket(SPDatapackSync packet) {
		Set<ResourceLocation> datapackSkills = Sets.newHashSet();
		
		for (CompoundTag tag : packet.tags()) {
			ResourceLocation id = ResourceLocation.parse(tag.getString("id"));

			if (tag.getBoolean(DATAPACK_SKILL_TAG)) {
				DATAPACK_SKILLS.computeIfAbsent(id, DatapackInnateSkill::new).loadDatapackParameters(tag);
				datapackSkills.add(id);
				continue;
			}

			if (!EpicFightRegistries.SKILL.containsKey(id)) {
				EpicFight.LOGGER.warn("Failed to syncronize Datapack for skill: " + tag.getString("id"));
				continue;
			}
			
			EpicFightRegistries.SKILL.get(id).loadDatapackParameters(tag);
		}
		
		DATAPACK_SKILLS.keySet().retainAll(datapackSkills);

		LocalPlayerPatch localplayerpatch = EpicFightCapabilities.ClientModule.getCachedLocalPlayerPatch();
		
		if (localplayerpatch != null) {
			PlayerSkills skillCapability = localplayerpatch.getPlayerSkills();
			
			for (SkillContainer skill : skillCapability.skillContainers) {
				if (skill.getSkill() != null) {
					// Reload skill
					skill.setSkill(getSkill(skill.getSkill().toString()), true);
				}
			}
			
			skillCapability.skillContainers[SkillCategories.BASIC_ATTACK.universalOrdinal()].setSkill(EpicFightSkills.COMBO_ATTACKS.get());
			skillCapability.skillContainers[SkillCategories.KNOCKDOWN_WAKEUP.universalOrdinal()].setSkill(EpicFightSkills.KNOCKDOWN_WAKEUP.get());
		}
	}
	
	private static Pair<ResourceLocation, CompoundTag> parseParameters(Map.Entry<ResourceLocation, JsonElement> entry) {
		try {
			CompoundTag tag = TagParser.parseTag(entry.getValue().toString());
			tag.putString("id", entry.getKey().toString());
			SKILL_PARAMS.add(tag);
			
			return Pair.of(entry.getKey(), tag);
		} catch (CommandSyntaxException e) {
			EpicFight.LOGGER.warn("Can't parse skill parameter for " + entry.getKey() + " because of " + e.getMessage());
			e.printStackTrace();
			
			return Pair.of(entry.getKey(), new CompoundTag());
		}
	}
	
	private static final SkillReloadListener INSTANCE = new SkillReloadListener();
	
	public static SkillReloadListener getInstance() {
		return INSTANCE;
	}
	
	public SkillReloadListener() {
		super(GSON, "skill_parameters");
	}
	
	@Override
	protected void apply(Map<ResourceLocation, JsonElement> objectIn, ResourceManager resourceManager, ProfilerFiller profileFiller) {
		SKILL_PARAMS.clear();
		
		objectIn.entrySet().stream().filter((entry) -> {
			if (!EpicFightRegistries.SKILL.containsKey(entry.getKey())) {
				EpicFight.LOGGER.warn("Skill " + entry.getKey() + " doesn't exist in the registry.");
				return false;
			}
			
			return true;
		}).map(SkillReloadListener::parseParameters).forEach((pair) -> EpicFightRegistries.SKILL.get(pair.getFirst()).loadDatapackParameters(pair.getSecond()));
		
		this.loadDatapackSkills(resourceManager);
	}
	
	private void loadDatapackSkills(ResourceManager resourceManager) {
		Map<ResourceLocation, JsonElement> files = Maps.newHashMap();
		scanDirectory(resourceManager, DatapackInnateSkill.DIRECTORY, GSON, files);
		
		files.keySet().removeIf(id -> {
			if (EpicFightRegistries.SKILL.containsKey(id)) {
				EpicFight.LOGGER.warn("Innate skill " + id + " can't be added by a datapack because a skill with that name already exists.");
				return true;
			}
			
			return false;
		});
		
		files.entrySet().stream().map(SkillReloadListener::parseParameters).forEach(pair -> {
			pair.getSecond().putBoolean(DATAPACK_SKILL_TAG, true);
			DATAPACK_SKILLS.computeIfAbsent(pair.getFirst(), DatapackInnateSkill::new).loadDatapackParameters(pair.getSecond());
		});
		
		DATAPACK_SKILLS.keySet().retainAll(files.keySet());
	}
}
