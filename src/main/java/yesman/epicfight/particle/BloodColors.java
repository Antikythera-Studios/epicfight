package yesman.epicfight.particle;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.animal.horse.ZombieHorse;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Giant;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.data.reloader.MobPatchReloadListener;

/// Blood color of each entity, packed as 0xRRGGBB
public class BloodColors {
	public static final int RED = 0x990000;
	private static final int PURPLE = 0x7A20B8;
	private static final int GREEN = 0x487824;
	private static final int BONE = 0xBEBAAA;
	private static final int ASH = 0x2C2C2C;
	private static final int BLUE = 0x286880;
	private static final double SEARCH_SIZE = 2.0D;
	
	private static final Map<Class<?>, Integer> DEFAULTS = new HashMap<> ();
	
	static {
		DEFAULTS.put(EnderMan.class, PURPLE);
		DEFAULTS.put(Endermite.class, PURPLE);
		DEFAULTS.put(Shulker.class, PURPLE);
		DEFAULTS.put(EnderDragon.class, PURPLE);
		DEFAULTS.put(Creeper.class, 0x30A028);
		DEFAULTS.put(Zombie.class, GREEN);
		DEFAULTS.put(Giant.class, GREEN);
		DEFAULTS.put(Zoglin.class, GREEN);
		DEFAULTS.put(ZombieHorse.class, GREEN);
		DEFAULTS.put(Phantom.class, GREEN);
		DEFAULTS.put(AbstractSkeleton.class, BONE);
		DEFAULTS.put(SkeletonHorse.class, BONE);
		DEFAULTS.put(WitherSkeleton.class, ASH);
		DEFAULTS.put(WitherBoss.class, ASH);
		DEFAULTS.put(Spider.class, BLUE);
		DEFAULTS.put(Silverfish.class, BLUE);
		DEFAULTS.put(Strider.class, 0xB23A30);
		DEFAULTS.put(Slime.class, 0x5ABE46);
		DEFAULTS.put(MagmaCube.class, 0xE65A14);
		DEFAULTS.put(Blaze.class, 0xEB961E);
		DEFAULTS.put(Ghast.class, 0xCDCDD2);
		DEFAULTS.put(Vex.class, 0x96AABE);
		DEFAULTS.put(Guardian.class, 0x468C82);
		DEFAULTS.put(Warden.class, 0x0A5A64);
		DEFAULTS.put(IronGolem.class, 0x969696);
		DEFAULTS.put(SnowGolem.class, 0xEBF5FA);
	}
	
	/// Returns the color set by datapacks, or the default color of the closest parent class
	public static int get(Entity entity) {
		// NeoForge uses PartEntity.getParent(); in vanilla, EnderDragonPart exposes the parent via the parentMob field
		Entity owner = entity instanceof net.minecraft.world.entity.boss.EnderDragonPart part ? part.parentMob : entity;
		int customColor = MobPatchReloadListener.getBloodColor(owner);
		
		if (customColor >= 0) {
			return customColor;
		}
		
		for (Class<?> type = owner.getClass(); type != null; type = type.getSuperclass()) {
			Integer color = DEFAULTS.get(type);
			
			if (color != null) {
				return color;
			}
		}
		
		return RED;
	}
	
	/// Returns the blood color of the entity standing at the position
	public static int getAt(Level level, double x, double y, double z) {
		Vec3 position = new Vec3(x, y, z);
		Entity closest = null;
		double closestDistance = Double.MAX_VALUE;
		
		for (Entity entity : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(position, SEARCH_SIZE, SEARCH_SIZE, SEARCH_SIZE))) {
			AABB box = entity.getBoundingBox();
			double distance = box.distanceToSqr(position) * 100.0D + box.getCenter().distanceToSqr(position);
			
			if (distance < closestDistance) {
				closest = entity;
				closestDistance = distance;
			}
		}
		
		return closest == null ? RED : get(closest);
	}
	
	/// Packs a color into a particle argument. The result never overlaps with 0 and -1, which mean no color
	public static double toArgument(int color) {
		return -2.0D - color;
	}
	
	/// Unpacks a color made by [#toArgument(int)], or finds the color at the position if the argument has no color
	public static int fromArgument(double argument, Level level, double x, double y, double z) {
		if (argument > -2.0D || argument < -2.0D - 0xFFFFFF || argument != Math.rint(argument)) {
			return getAt(level, x, y, z);
		}
		
		return Mth.clamp((int)(-2.0D - argument), 0, 0xFFFFFF);
	}
}
