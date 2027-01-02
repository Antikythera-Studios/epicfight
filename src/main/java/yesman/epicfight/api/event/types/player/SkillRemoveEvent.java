package yesman.epicfight.api.event.types.player;

import yesman.epicfight.api.event.LivingEntityPatchEvent;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;


/// Fired when a Skill is Removed on the Skill's onRemoved() method
public class SkillRemoveEvent  extends LivingEntityPatchEvent {


    private final Skill removedSkill;


    public SkillRemoveEvent(LivingEntityPatch<?> entityPatch, Skill removedSkill) {
        super(entityPatch);
        this.removedSkill = removedSkill;
    }

    public Skill getRemovedSkill() {
        return removedSkill;
    }


}
