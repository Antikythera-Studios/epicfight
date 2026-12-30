package yesman.epicfight.api.client.animation.property;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import net.minecraft.resources.ResourceLocation;
import org.apache.commons.lang3.tuple.Pair;
import yesman.epicfight.api.animation.LivingMotion;
import yesman.epicfight.api.client.animation.property.JointMask.JointMaskSet;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class JointMaskEntry {
	public static final JointMaskSet BIPED_UPPER_JOINTS_WITH_ROOT = JointMaskSet.of(
		JointMask.of("Root", JointMask.KEEP_CHILD_LOCROT), JointMask.of("Torso"),
		JointMask.of("Chest"), JointMask.of("Head"),
		JointMask.of("Shoulder_R"), JointMask.of("Arm_R"),
		JointMask.of("Hand_R"), JointMask.of("Elbow_R"),
		JointMask.of("Tool_R"), JointMask.of("Shoulder_L"),
		JointMask.of("Arm_L"), JointMask.of("Hand_L"),
		JointMask.of("Elbow_L"), JointMask.of("Tool_L")
	);
	
	public static final JointMaskSet BIPED_JOINTS_WITH_ADAPTIVE_LEGS = JointMaskSet.of(
		JointMask.of("Root", JointMask.ADAPT_LEGS), JointMask.of("Torso"),
		JointMask.of("Thigh_R"), JointMask.of("Leg_R"), JointMask.of("Knee_R"),
		JointMask.of("Thigh_L"), JointMask.of("Leg_L"), JointMask.of("Knee_L"),
		JointMask.of("Chest"), JointMask.of("Head"),
		JointMask.of("Shoulder_R"), JointMask.of("Arm_R"),
		JointMask.of("Hand_R"), JointMask.of("Elbow_R"),
		JointMask.of("Tool_R"), JointMask.of("Shoulder_L"),
		JointMask.of("Arm_L"), JointMask.of("Hand_L"),
		JointMask.of("Elbow_L"), JointMask.of("Tool_L")
	);
	
	public static final JointMaskEntry COMBO_ATTACK_MASK = JointMaskEntry.builder().defaultMask(JointMaskEntry.BIPED_JOINTS_WITH_ADAPTIVE_LEGS).create();
	
	private final Map<LivingMotion, JointMaskSet> masks = Maps.newHashMap();
	private final JointMaskSet defaultMask;
	
	public JointMaskEntry(JointMaskSet defaultMask, List<Pair<LivingMotion, JointMaskSet>> masks) {
		this.defaultMask = defaultMask;
		
		for (Pair<LivingMotion, JointMaskSet> mask : masks) {
			this.masks.put(mask.getLeft(), mask.getRight());
		}
	}
	
	public JointMaskSet getMask(LivingMotion livingmotion) {
		return this.masks.getOrDefault(livingmotion, this.defaultMask);
	}
	
	public boolean isMasked(LivingMotion livingmotion, String jointName) {
		return !this.masks.getOrDefault(livingmotion, this.defaultMask).contains(jointName);
	}
	
	public Set<Map.Entry<LivingMotion, JointMaskSet>> getEntries() {
		return this.masks.entrySet();
	}
	
	public JointMaskSet getDefaultMask() {
		return this.defaultMask;
	}
	
	public boolean isValid() {
		return this.defaultMask != null;
	}

	/** Returns a copy with every joint name reflected through {@link yesman.epicfight.api.animation.PoseMirror#mirrorJointName}.
	 *  All per-{@link LivingMotion} masks are mirrored together with the default mask, so an
	 *  authored {@code right_arms} mask becomes {@code left_arms}, {@code right_arms_body}
	 *  becomes {@code left_arms_body}, and symmetric masks like {@code root_upper_joints} are
	 *  fixed points. */
	public JointMaskEntry mirror() {
		JointMaskEntry.Builder builder = builder();
		builder.defaultMask(JointMaskSet.mirror(this.defaultMask));
		for (Map.Entry<LivingMotion, JointMaskSet> entry : this.masks.entrySet()) {
			builder.mask(entry.getKey(), JointMaskSet.mirror(entry.getValue()));
		}
		return builder.create();
	}
	
	public static JointMaskEntry.Builder builder() {
		return new JointMaskEntry.Builder();
	}
	
	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		
		for (Map.Entry<LivingMotion, JointMaskSet> entry : this.masks.entrySet()) {
			builder.append(entry.getKey() + ": ");
			builder.append(JointMaskReloadListener.getKey(entry.getValue()) + ", ");
		}

        ResourceLocation maskKey = JointMaskReloadListener.getKey(this.defaultMask);

        if (maskKey == null) {
            builder.append("default: custom");
        } else {
            builder.append("default: ");
            builder.append(JointMaskReloadListener.getKey(this.defaultMask));
        }
		
		return builder.toString();
	}
	
	public static class Builder {
		private final List<Pair<LivingMotion, JointMaskSet>> masks = Lists.newArrayList();
		private JointMaskSet defaultMask = null;
		
		public JointMaskEntry.Builder mask(LivingMotion motion, JointMaskSet masks) {
			this.masks.add(Pair.of(motion, masks));
			return this;
		}
		
		public JointMaskEntry.Builder defaultMask(JointMaskSet masks) {
			this.defaultMask = masks;
			return this;
		}
		
		public JointMaskEntry create() {
			return new JointMaskEntry(this.defaultMask, this.masks);
		}
	}
}