package yesman.epicfight.skill.dodge;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

public final class StepSkill extends DodgeSkill {
    public StepSkill(Builder<?> builder) {
        super(builder);
    }

    @Override
    protected void setDirectionArguments(CompoundTag arguments, int vertical, int horizontal, float yaw) {
        if (vertical == 0 && horizontal != 0) {
            arguments.putInt("direction", horizontal > 0 ? 2 : 3);
            arguments.putFloat("yRot", Mth.wrapDegrees(yaw));
            return;
        }
        super.setDirectionArguments(arguments, vertical, horizontal, yaw);
    }
}
