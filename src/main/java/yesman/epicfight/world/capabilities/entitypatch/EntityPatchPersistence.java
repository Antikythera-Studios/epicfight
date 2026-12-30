package yesman.epicfight.world.capabilities.entitypatch;

import com.mojang.serialization.MapCodec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class EntityPatchPersistence {
    // The patch format includes root-level keys in legacy saves.
    private static final MapCodec<CompoundTag> ROOT_DATA = MapCodec.assumeMapUnsafe(CompoundTag.CODEC);
    private static final String PERSISTENT_DATA = "ForgeData";

    private EntityPatchPersistence() {}

    public static CompoundTag readPatch(ValueInput input) {
        return input.read(ROOT_DATA).orElseGet(CompoundTag::new);
    }

    public static void writePatch(ValueOutput output, CompoundTag patch) {
        if (!patch.isEmpty()) {
            output.store(ROOT_DATA, patch);
        }
    }

    public static CompoundTag readPersistent(ValueInput input) {
        return input.read(PERSISTENT_DATA, CompoundTag.CODEC).orElseGet(CompoundTag::new);
    }

    public static void writePersistent(ValueOutput output, CompoundTag data) {
        if (!data.isEmpty()) {
            output.store(PERSISTENT_DATA, CompoundTag.CODEC, data);
        }
    }
}
