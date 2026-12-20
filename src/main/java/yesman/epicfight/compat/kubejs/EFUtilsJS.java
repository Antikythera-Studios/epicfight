package yesman.epicfight.compat.kubejs;

import dev.latvian.mods.kubejs.typings.Info;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.client.ClientEngine;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.entity.eventlistener.SkillCastEvent;

public class EFUtilsJS {
    @OnlyIn(Dist.CLIENT)
    @Info("""
            Requests the server to execute a skill. Called from the client.
            Returns null if the player doesn't have the skill equipped.
            """)
    @Nullable
    public static SkillCastEvent requestExecuteSkill(Skill skill) {
        LocalPlayerPatch playerpatch = EpicFightCapabilities.getEntityPatch(Minecraft.getInstance().player, LocalPlayerPatch.class);
        SkillContainer container = playerpatch == null || skill == null ? null : playerpatch.getSkill(skill);
        return container == null ? null : container.sendCastRequest(playerpatch, ClientEngine.getInstance().controlEngine);
    }
}
