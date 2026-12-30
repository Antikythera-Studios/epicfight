package yesman.epicfight.api.data.reloader;
import yesman.epicfight.EpicFight;

import com.google.gson.JsonElement;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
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
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.skill.PlayerSkills;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Stream;

public class SkillReloadListener extends SimpleJsonResourceReloadListener<JsonElement> {
	private static List<CompoundTag> skillParams = List.of();

	
	public static List<CompoundTag> getSkillParams() {
		return skillParams.stream().map(CompoundTag::copy).toList();
	}
	
	public static Skill getSkill(String name) {
		Identifier rl;
		
		if (name.indexOf(':') >= 0) {
			rl = Identifier.parse(name);
		} else {
            rl = EpicFight.identifier(name);
		}
		
        return EpicFightRegistries.SKILL.getValue(rl);
    }

	public static Collection<Skill> getSkills(Predicate<Skill> predicate) {
		return EpicFightRegistries.SKILL.stream().filter(skill -> predicate.test(skill)).toList();
	}
	
	public static Stream<Identifier> getSkillNames(Predicate<Skill> predicate) {
		return EpicFightRegistries.SKILL.stream().filter(skill -> predicate.test(skill)).map(skill -> skill.getRegistryName());
	}
	
	public static void reloadAllSkillsAnimations() {
		EpicFightRegistries.SKILL.stream().forEach((skill) -> {
			try {
				skill.registerPropertiesToAnimation();
			} catch (NullPointerException e) {
				// Animation accessors may not be loaded yet during early resource reload
			}
		});
	}
	
    @ClientOnly
	public static void processServerPacket(SPDatapackSync packet) {
        for (CompoundTag tag : packet.tags()) {
            var skill = tag.getString("id").map(Identifier::tryParse).map(EpicFightRegistries.SKILL::getValue).orElse(null);
            if (skill == null) {
                EpicFight.LOGGER.warn("Could not synchronize skill parameters for {}", tag.getStringOr("id", "<missing>"));
                continue;
            }
            skill.loadDatapackParameters(tag);
        }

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
	
	private static final SkillReloadListener INSTANCE = new SkillReloadListener();
	
	public static SkillReloadListener getInstance() {
		return INSTANCE;
	}
	
	public SkillReloadListener() {
		super(ExtraCodecs.JSON, FileToIdConverter.json("skill_parameters"));
	}
	
	@Override
	protected void apply(Map<Identifier, JsonElement> objectIn, ResourceManager resourceManager, ProfilerFiller profileFiller) {
        var loaded = new ArrayList<CompoundTag>();
        objectIn.forEach((id, data) -> {
            var skill = EpicFightRegistries.SKILL.getValue(id);
            if (skill == null) {
                EpicFight.LOGGER.warn("Unknown skill {} in skill parameters", id);
                return;
            }

            try {
                CompoundTag tag = TagParser.parseCompoundFully(data.toString());
                tag.putString("id", id.toString());
                skill.loadDatapackParameters(tag);
                loaded.add(tag);
            } catch (CommandSyntaxException exception) {
                EpicFight.LOGGER.warn("Invalid parameters for skill {}: {}", id, exception.getMessage());
            }
        });
        skillParams = List.copyOf(loaded);
    }
}
