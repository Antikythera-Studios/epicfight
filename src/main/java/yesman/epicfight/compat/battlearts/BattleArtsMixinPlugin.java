package yesman.epicfight.compat.battlearts;

import net.neoforged.fml.loading.LoadingModList;
import org.jetbrains.annotations.NotNull;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import yesman.epicfight.compat.ModMixinPlugin;

/// Battle Arts sets an animation for a living motion of Epic ParCool without checking if that mod is there, which crashed the game.
public class BattleArtsMixinPlugin extends ModMixinPlugin {
	private static final String PARCOOL_MOTIONS = "com/yesman/epicparcool/ParcoolLivingMotions";
	
	private final boolean isEpicParcoolInstalled = LoadingModList.get().getModFileById("epicparcool") != null;
	
	@Override
	public @NotNull String getModId() {
		return "battle_arts";
	}
	
	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		return super.shouldApplyMixin(targetClassName, mixinClassName) && !(this.isEpicParcoolInstalled && mixinClassName.endsWith("MixinMercenaryMoveset"));
	}
	
	/// Removes each `addLivingMotionModifier(ParcoolLivingMotions.X, animation)` from the builder calls.
	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
		for (MethodNode method : targetClass.methods) {
			for (AbstractInsnNode instruction : method.instructions.toArray()) {
				if (instruction instanceof FieldInsnNode motion && motion.owner.equals(PARCOOL_MOTIONS)
					&& nextInstruction(motion) instanceof FieldInsnNode animation
					&& nextInstruction(animation) instanceof MethodInsnNode call && call.name.equals("addLivingMotionModifier")) {
					method.instructions.remove(motion);
					method.instructions.remove(animation);
					method.instructions.remove(call);
				}
			}
		}
	}
	
	/// The next instruction that does something, without labels and line numbers.
	private static AbstractInsnNode nextInstruction(AbstractInsnNode instruction) {
		do {
			instruction = instruction.getNext();
		} while (instruction != null && instruction.getOpcode() < 0);
		
		return instruction;
	}
}
