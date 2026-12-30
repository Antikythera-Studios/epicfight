package yesman.epicfight.api.data.reloader;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/// Copies the mob patch fields needed to render and classify the entity on the client.
public final class MobPatchClientData {
    private static final List<String> CUSTOM_FIELDS = List.of(
        "model", "armature", "renderer", "faction", "default_livingmotions",
        "attributes", "swing_sound", "hit_sound", "hit_particle"
    );

    private MobPatchClientData() {}

    public static CompoundTag snapshot(CompoundTag tag) {
        CompoundTag payload = extractBranch(new CompoundTag(), tag);
        for (int index = 0; ; index++) {
            String branchKey = "branch_" + index;
            var branch = tag.getCompound(branchKey);
            if (branch.isEmpty()) {
                return payload;
            }
            payload.put(branchKey, snapshot(branch.get()));
        }
    }

    public static CompoundTag extractBranch(CompoundTag extract, CompoundTag original) {
        original.getCompound("condition").ifPresent(condition -> extract.put("condition", condition.copy()));
        if (original.getBooleanOr("disabled", false)) {
            extract.putBoolean("disabled", true);
        } else if (original.contains("preset")) {
            extract.putString("preset", original.getStringOr("preset", ""));
        } else {
            extract.putBoolean("isHumanoid", original.getBooleanOr("isHumanoid", false));
            for (String field : CUSTOM_FIELDS) {
                Tag value = original.get(field);
                if (value != null) {
                    extract.put(field, value.copy());
                }
            }
        }
        return extract;
    }
}
