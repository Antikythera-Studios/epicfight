package yesman.epicfight.particle;

import java.util.function.BiFunction;

import org.joml.Vector3d;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/// Hit particle that sends the blood color of the target as its third argument
public class BloodHitParticleType extends HitParticleType {
	public BloodHitParticleType(boolean overrideLimiter, BiFunction<Entity, Entity, Vector3d> positionProvider, BiFunction<Entity, Entity, Vector3d> argumentProvider) {
		super(overrideLimiter, positionProvider, argumentProvider);
	}
	
	@Override
	public void spawnParticleWithArgument(ServerLevel world, BiFunction<Entity, Entity, Vector3d> positionProvider, BiFunction<Entity, Entity, Vector3d> argumentProvider, Entity target, Entity attacker) {
		BiFunction<Entity, Entity, Vector3d> arguments = argumentProvider == null ? this.argumentProvider : argumentProvider;
		
		super.spawnParticleWithArgument(world, positionProvider, (e1, e2) -> {
			Vector3d argument = arguments.apply(e1, e2);
			return new Vector3d(argument.x, argument.y, BloodColors.toArgument(BloodColors.get(e1)));
		}, target, attacker);
	}
}
