package yesman.epicfight.api.client.model.rebake;

import java.util.Map;
import java.util.Set;

import com.google.common.collect.Maps;
import com.google.common.collect.Sets;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/// Notices when an armor piece starts being drawn differently, so it is baked again without reloading the game.
public final class ArmorLook {
	private static final long SETTLE_INTERVAL_MS = 250L;

	private static final long DATA_INTERVAL_MS = 100L;

	private static final long LOOK_AGAIN_INTERVAL_MS = 2000L;

	private static final long CHECK_MOTION_INTERVAL_MS = 500L;

	private static final long FORGET_AFTER_MS = 60000L;

	private static final int SETTLING_LOOKS = 4;

	private static final int RESTLESS = 4;

	private static final Map<Worn, Look> LOOKS = Maps.newHashMap();

	/// The shapes each look was found resting in, where the first one is the shape it was baked in.
	private static final Map<Integer, RestingShapes> SHAPES = Maps.newHashMap();

	/// The pieces that move on their own, apart from the limbs.
	private static final Set<Kind> MOVING = Sets.newHashSet();

	private static long forgetAt;

	private ArmorLook() {
	}

	private record Worn(int entity, EquipmentSlot slot, int layer) {
	}

	private record RestingShapes(int first, Set<Integer> later) {
	}

	private record Kind(Item item, EquipmentSlot slot, int layer) {
	}

	private static final class Look {
		private ItemStack stack = ItemStack.EMPTY;
		private int outfit;
		private int model;
		private int paint;
		private int shape;
		private int key;
		private int looks;
		private int repaints;
		private boolean restless;
		private long lookedAt;
		private long lookAgainAt;
		private long seenAt;
		private long motionCheckedAt;
	}

	/// Returns a value that changes with the parts, texture coordinates, colors and resting shape of a worn piece.
	public static int of(LivingEntity entity, ItemStack stack, EquipmentSlot slot, RenderLayer<?, ?> vanillaLayer, Model armorModel, int model) {
		long now = System.currentTimeMillis();
		Look look = LOOKS.computeIfAbsent(new Worn(entity.getId(), slot, System.identityHashCode(vanillaLayer)), worn -> new Look());
		int outfit = outfitOf(entity);
		look.seenAt = now;

		boolean changed = look.stack.getItem() != stack.getItem() || look.outfit != outfit || look.model != model;

		// Some items change their data every tick, like the energy they hold
		if (!changed && now - look.lookedAt >= DATA_INTERVAL_MS) {
			changed = !ItemStack.isSameItemSameComponents(look.stack, stack);
		}

		if (changed) {
			if (look.stack.getItem() != stack.getItem()) {
				look.restless = false;
			}

			look.stack = stack.copy();
			look.outfit = outfit;
			look.model = model;
			look.looks = 0;
			look.repaints = 0;
		} else if (now < look.lookAgainAt || isPlain(vanillaLayer, armorModel) && look.looks >= SETTLING_LOOKS) {
			return look.key;
		}

		look.looks++;
		look.lookedAt = now;
		look.lookAgainAt = now + (look.looks < SETTLING_LOOKS ? SETTLE_INTERVAL_MS : LOOK_AGAIN_INTERVAL_MS);
		forgetUnseen(now);

		RawMesh drawn = ArmorRebaker.captureWorn(vanillaLayer, entity, stack, slot, armorModel, 0.0F);
		int shape = WornRebaker.shapeSignature(drawn);
		int paint = look.restless ? WornRebaker.partsSignature(drawn) : WornRebaker.lookSignature(drawn, drawn.vertexCount());

		if (look.looks > 1 && paint != look.paint && !look.restless) {
			// A piece that never stops changing its paint would be baked over and over
			if (++look.repaints >= RESTLESS) {
				look.restless = true;
				paint = WornRebaker.partsSignature(drawn);
			}
		} else {
			look.repaints = 0;
		}

		boolean resting = look.looks > 1 && paint == look.paint && shape == look.shape;
		RestingShapes shapes = SHAPES.computeIfAbsent(paint, key -> new RestingShapes(shape, Sets.newHashSet()));

		look.key = paint;

		if (shape != shapes.first()) {
			if (resting) {
				shapes.later().add(shape);
			}

			// Pieces that follow their own renderer don't need another mesh for each place they rest at
			if (shapes.later().contains(shape) && !MOVING.contains(kindOf(stack, slot, vanillaLayer))) {
				look.key = paint * 31 + shape;
			}
		}

		look.paint = paint;
		look.shape = shape;

		return look.key;
	}

	/// Moves the loose pieces of the mesh to where this entity's armor layer draws them now.
	public static void follow(RebakedMesh mesh, LivingEntity entity, ItemStack stack, EquipmentSlot slot, RenderLayer<?, ?> vanillaLayer, Model armorModel, float partialTicks) {
		LiveMotion motion = mesh.liveMotion();

		if (motion == null) {
			return;
		}

		Kind kind = kindOf(stack, slot, vanillaLayer);

		if (!MOVING.contains(kind)) {
			Look look = LOOKS.get(new Worn(entity.getId(), slot, System.identityHashCode(vanillaLayer)));
			long now = System.currentTimeMillis();

			if (look == null || now - look.motionCheckedAt < CHECK_MOTION_INTERVAL_MS) {
				return;
			}

			look.motionCheckedAt = now;
		}

		if (motion.follow(ArmorRebaker.captureWorn(vanillaLayer, entity, stack, slot, armorModel, partialTicks))) {
			MOVING.add(kind);
		}
	}

	private static Kind kindOf(ItemStack stack, EquipmentSlot slot, RenderLayer<?, ?> vanillaLayer) {
		return new Kind(stack.getItem(), slot, System.identityHashCode(vanillaLayer));
	}

	private static int outfitOf(LivingEntity entity) {
		int outfit = 1;

		for (ItemStack worn : entity.getArmorSlots()) {
			Item item = worn.getItem();
			outfit = outfit * 31 + System.identityHashCode(item);
		}

		return outfit;
	}

	/// Vanilla models don't move or change on their own.
	private static boolean isPlain(RenderLayer<?, ?> vanillaLayer, Model armorModel) {
		return armorModel.getClass() == HumanoidModel.class && vanillaLayer.getClass() == HumanoidArmorLayer.class;
	}

	private static void forgetUnseen(long now) {
		if (now >= forgetAt) {
			forgetAt = now + FORGET_AFTER_MS;
			LOOKS.values().removeIf(look -> now - look.seenAt > FORGET_AFTER_MS);
		}
	}

	static void clear() {
		LOOKS.clear();
		SHAPES.clear();
		MOVING.clear();
	}
}
