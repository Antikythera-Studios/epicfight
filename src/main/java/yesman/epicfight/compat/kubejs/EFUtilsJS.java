package yesman.epicfight.compat.kubejs;

import dev.latvian.mods.kubejs.typings.Info;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.api.event.types.player.SkillCastEvent;
import yesman.epicfight.api.utils.side.ClientOnly;
import yesman.epicfight.client.events.engine.ControlEngine;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

public class EFUtilsJS {
    @ClientOnly
    @Info("""
            Requests the server to execute a skill. Called from the client.
            Returns null if the player doesn't have the skill equipped.
            """)
    @Nullable
    public static SkillCastEvent requestExecuteSkill(Skill skill) {
        LocalPlayerPatch playerpatch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        SkillContainer container = playerpatch == null || skill == null ? null : playerpatch.getSkill(skill);
        return container == null ? null : container.sendCastRequest(playerpatch, ControlEngine.getInstance());
    }
}
