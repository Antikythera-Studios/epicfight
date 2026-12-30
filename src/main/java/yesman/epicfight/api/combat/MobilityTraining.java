package yesman.epicfight.api.combat;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import yesman.epicfight.network.EpicFightNetworkManager;
import yesman.epicfight.network.server.SPAddLearnedSkill;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

public final class MobilityTraining {
    private MobilityTraining() {}

    public static boolean teach(ServerPlayer player) {
        var patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        if (patch == null) return false;

        var skills = patch.getPlayerSkills();
        List<Holder<Skill>> lessons = List.of(EpicFightSkills.STEP.asHolder(),
            EpicFightSkills.GUARD.asHolder(), EpicFightSkills.PARRYING.asHolder());
        var newLessons = lessons.stream().filter(lesson -> !skills.hasLearned(lesson.value())).toList();
        if (!newLessons.isEmpty()) {
            newLessons.forEach(lesson -> skills.addLearnedSkill(lesson.value()));
            EpicFightNetworkManager.sendToPlayer(new SPAddLearnedSkill(newLessons), player);
        }
        return true;
    }
}
