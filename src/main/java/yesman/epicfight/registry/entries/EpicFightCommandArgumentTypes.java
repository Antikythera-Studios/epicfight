package yesman.epicfight.registry.entries;
import yesman.epicfight.EpicFight;

import net.minecraft.core.registries.Registries;
import net.minecraft.commands.arguments.SerializableArgument;
import yesman.epicfight.registry.deferred_shim.DeferredHolderShim;
import yesman.epicfight.registry.deferred_shim.DeferredRegisterShim;
import yesman.epicfight.main.EpicFightMod;
import yesman.epicfight.server.commands.arguments.AnimationArgument;
import yesman.epicfight.server.commands.arguments.SkillArgument;

public final class EpicFightCommandArgumentTypes {
	private EpicFightCommandArgumentTypes() {}
	
	public static final DeferredRegisterShim<SerializableArgument.Type<?>> REGISTRY = new DeferredRegisterShim<>(Registries.COMMAND_ARGUMENT_TYPE, EpicFight.MODID);
	
	// The singleton codec encodes only the same argument instance used at registration.
	public static final DeferredHolderShim<SerializableArgument.Type<?>, SerializableArgument.Type<SkillArgument>> SKILL = REGISTRY.register("skill", () -> SerializableArgument.singletonType(SkillArgument.skill()));
	public static final DeferredHolderShim<SerializableArgument.Type<?>, SerializableArgument.Type<AnimationArgument>> ANIMATION = REGISTRY.register("animation", () -> SerializableArgument.singletonType(AnimationArgument.animation()));
}
