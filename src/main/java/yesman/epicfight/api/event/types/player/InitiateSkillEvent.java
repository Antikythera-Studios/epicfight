package yesman.epicfight.api.event.types.player;


import yesman.epicfight.api.event.LivingEntityPatchEvent;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public class InitiateSkillEvent extends LivingEntityPatchEvent {


    public Skill getInitiatedSkill() {
        return InitiatedSkill;
    }

    public SkillContainer getSkillContainer() {
        return skillContainer;
    }

    private final Skill InitiatedSkill;


    private final SkillContainer skillContainer;

    public InitiateSkillEvent(LivingEntityPatch<?> entityPatch, Skill initiatedSkill, SkillContainer skillContainer) {
        super(entityPatch);
        this.InitiatedSkill = initiatedSkill;
        this.skillContainer = skillContainer;
    }




}
