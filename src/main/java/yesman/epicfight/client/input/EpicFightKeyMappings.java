package yesman.epicfight.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.fabricmc.loader.api.FabricLoader;

import org.jetbrains.annotations.NotNull;
import yesman.epicfight.config.ClientConfig;
import yesman.epicfight.generated.LangKeys;
import yesman.epicfight.platform.client.ClientModPlatformProvider;

import java.util.ArrayList;
import java.util.List;

public class EpicFightKeyMappings {
    private static final boolean ARS_ASTRORUM = FabricLoader.getInstance().isModLoaded("ars_astrorum");

    // GUI key-mappings
    public static final KeyMapping WEAPON_INNATE_SKILL_TOOLTIP =
            registerKey(new KeyMapping(
                    LangKeys.KEY_SHOW_TOOLTIP,
                    InputConstants.Type.KEYBOARD,
                    InputConstants.KEY_LSHIFT,
                    EpicFightInputCategories.GUI
            ));

    public static final KeyMapping SKILL_EDIT =
            registerKey(new KeyMapping(
                    LangKeys.KEY_SKILL_GUI,
                    InputConstants.Type.KEYBOARD,
                    ARS_ASTRORUM ? InputConstants.KEY_P : InputConstants.KEY_K,
                    EpicFightInputCategories.GUI
            ));

    public static final KeyMapping OPEN_CONFIG_SCREEN =
            registerKey(new KeyMapping(
                    LangKeys.KEY_CONFIG,
                    InputConstants.Type.KEYBOARD,
                    InputConstants.UNKNOWN.getValue(),
                    EpicFightInputCategories.GUI
            ));

    public static final KeyMapping OPEN_EMOTE_WHEEL =
            registerKey(new KeyMapping(
                    LangKeys.KEY_EMOTE,
                    InputConstants.Type.KEYBOARD,
                    ARS_ASTRORUM ? InputConstants.KEY_SEMICOLON : InputConstants.KEY_Y,
                    EpicFightInputCategories.GUI
            ));

    // In-game keymappings
    public static final KeyMapping DODGE =
            registerKey(new CombatKeyMapping(
                    LangKeys.KEY_DODGE,
                    InputConstants.KEY_LALT,
                    EpicFightInputCategories.COMBAT
            ));

    public static final KeyMapping GUARD =
            registerKey(new CombatKeyMapping(
                    LangKeys.KEY_GUARD,
                    ARS_ASTRORUM ? InputConstants.Type.KEYBOARD : InputConstants.Type.MOUSE,
                    ARS_ASTRORUM ? InputConstants.KEY_COMMA : InputConstants.MOUSE_BUTTON_RIGHT,
                    EpicFightInputCategories.COMBAT
            ));

    public static final KeyMapping ATTACK =
            registerKey(new CombatKeyMapping(
                    LangKeys.KEY_ATTACK,
                    InputConstants.Type.MOUSE,
                    InputConstants.MOUSE_BUTTON_LEFT,
                    EpicFightInputCategories.COMBAT
            ));

    public static final KeyMapping WEAPON_INNATE_SKILL =
            registerKey(new CombatKeyMapping(
                    LangKeys.KEY_WEAPON_INNATE_SKILL,
                    InputConstants.Type.KEYBOARD,
                    InputConstants.KEY_R,
                    EpicFightInputCategories.COMBAT
            ));

    public static final KeyMapping MOVER_SKILL =
            registerKey(new CombatKeyMapping(
                    LangKeys.KEY_MOVER_SKILL,
                    InputConstants.KEY_SPACE,
                    EpicFightInputCategories.COMBAT
            ));

    public static final KeyMapping SWITCH_MODE =
            registerKey(new CombatKeyMapping(
                    LangKeys.KEY_SWITCH_MODE,
                    InputConstants.Type.KEYBOARD,
                    InputConstants.KEY_PERIOD,
                    EpicFightInputCategories.COMBAT
            ));

    public static final KeyMapping LOCK_ON =
            registerKey(new CombatKeyMapping(
                    LangKeys.KEY_LOCK_ON,
                    InputConstants.Type.KEYBOARD,
                    InputConstants.KEY_G,
                    EpicFightInputCategories.CAMERA
            ));

    public static final KeyMapping LOCK_ON_SHIFT_LEFT =
            registerKey(new CombatKeyMapping(
                    LangKeys.KEY_LOCK_ON_SHIFT_LEFT,
                    InputConstants.Type.KEYBOARD,
                    InputConstants.KEY_LEFT,
                    EpicFightInputCategories.CAMERA
            ));

    public static final KeyMapping LOCK_ON_SHIFT_RIGHT =
            registerKey(new CombatKeyMapping(
                    LangKeys.KEY_LOCK_ON_SHIFT_RIGHT,
                    InputConstants.Type.KEYBOARD,
                    InputConstants.KEY_RIGHT,
                    EpicFightInputCategories.CAMERA
            ));

    public static final KeyMapping LOCK_ON_SHIFT_FREELY =
            registerKey(new CombatKeyMapping(
                    LangKeys.KEY_LOCK_ON_SHIFT_FREELY,
                    InputConstants.Type.MOUSE,
                    InputConstants.MOUSE_BUTTON_MIDDLE,
                    EpicFightInputCategories.CAMERA
            ));

    // Systemical key mappings especially for debugging
    public static final KeyMapping SWITCH_VANILLA_MODEL_DEBUGGING =
            registerKey(new KeyMapping(
                    LangKeys.KEY_SWITCH_VANILLA_MODEL_DEBUG,
                    InputConstants.Type.KEYBOARD,
                    InputConstants.UNKNOWN.getValue(),
                    EpicFightInputCategories.SYSTEM
            ));


    private static List<@NotNull KeyMapping> keyMappings;

    private static @NotNull KeyMapping registerKey(@NotNull KeyMapping keyMapping) {
        if (keyMappings == null) {
            keyMappings = new ArrayList<>();
        }
        keyMappings.add(keyMapping);
        return keyMapping;
    }

    public static void migrateLegacyCombatBindings(Options options) {
        var migrated = ClientConfig.SEPARATE_CHARGED_ATTACK_BINDING;
        if (migrated.get()) return;

        var left = InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_LEFT);
        var legacyMode = InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_R);
        if (WEAPON_INNATE_SKILL.matches(left) && SWITCH_MODE.matches(legacyMode)) {
            WEAPON_INNATE_SKILL.setKey(WEAPON_INNATE_SKILL.getDefaultKey());
            SWITCH_MODE.setKey(SWITCH_MODE.getDefaultKey());
            KeyMapping.resetMapping();
            options.save();
        }
        migrated.set(true);
        migrated.save();
    }

    public static void registerKeys() {
        for (KeyMapping keyMapping : keyMappings) {
            ClientModPlatformProvider.get().keyMappingRegistrar().registerKeyMapping(keyMapping);
        }
    }
}
