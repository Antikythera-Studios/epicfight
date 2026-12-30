package yesman.epicfight.client.input;

import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public final class EpicFightInputCategories {
    private EpicFightInputCategories() {
    }

    public static final KeyMapping.Category COMBAT = register("combat");
    public static final KeyMapping.Category GUI = register("gui");
    public static final KeyMapping.Category SYSTEM = register("system");
    public static final KeyMapping.Category CAMERA = register("camera");

    private static KeyMapping.Category register(String path) {
        return KeyMapping.Category.register(Identifier.fromNamespaceAndPath("epicfight", path));
    }
}
