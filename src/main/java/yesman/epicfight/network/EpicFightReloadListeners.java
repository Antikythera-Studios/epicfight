package yesman.epicfight.network;

import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import yesman.epicfight.EpicFight;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.client.animation.property.JointMaskReloadListener;
import yesman.epicfight.api.client.model.ItemSkinsReloadListener;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.data.reloader.ItemCapabilityReloadListener;
import yesman.epicfight.api.data.reloader.MobPatchReloadListener;
import yesman.epicfight.api.data.reloader.SkillReloadListener;
import yesman.epicfight.api.ex_cap.listeners.ConditionalReloadListener;
import yesman.epicfight.api.ex_cap.listeners.ExCapDataCreationReloadListener;
import yesman.epicfight.api.ex_cap.listeners.ExCapDataReloadListener;
import yesman.epicfight.api.ex_cap.listeners.ItemPresetReloadListener;
import yesman.epicfight.api.ex_cap.listeners.MovesetReloadListener;
import yesman.epicfight.api.ex_cap.listeners.WeaponModifierReloadListener;
import yesman.epicfight.world.capabilities.item.ItemKeywordReloadListener;
import yesman.epicfight.world.capabilities.item.WeaponTypeReloadListener;

public final class EpicFightReloadListeners {
    private EpicFightReloadListeners() {}

    public static void register() {
        var loader = ResourceLoader.get(PackType.SERVER_DATA);
        registerInOrder(loader,
            new Listener("item_presets", new ItemPresetReloadListener()),
            new Listener("weapon_modifiers", new WeaponModifierReloadListener()),
            new Listener("movesets", new MovesetReloadListener()),
            new Listener("conditional", new ConditionalReloadListener()),
            new Listener("excap_data_creation", new ExCapDataCreationReloadListener()),
            new Listener("excap_data", new ExCapDataReloadListener()),
            new Listener("skill_parameters", SkillReloadListener.getInstance()),
            new Listener("epicfight_mobpatch", new MobPatchReloadListener()),
            new Listener("animation_manager", AnimationManager.getInstance()),
            new Listener("weapon_types", new WeaponTypeReloadListener()),
            new Listener("item_keywords", new ItemKeywordReloadListener()),
            new Listener("capabilities", new ItemCapabilityReloadListener()));
    }

    public static void registerClient() {
        var loader = ResourceLoader.get(PackType.CLIENT_RESOURCES);
        registerInOrder(loader,
            new Listener("joint_mask", new JointMaskReloadListener()),
            new Listener("meshes", Meshes.INSTANCE),
            new Listener("animation_manager_client", AnimationManager.getInstance()),
            new Listener("item_skins", ItemSkinsReloadListener.INSTANCE));
    }

    // The preparation stage may run in parallel. Apply each registry before its consumers.
    private static void registerInOrder(ResourceLoader loader, Listener... listeners) {
        Identifier previous = null;
        for (Listener entry : listeners) {
            Identifier id = EpicFight.identifier(entry.name());
            loader.registerReloadListener(id, entry.delegate());
            if (previous != null) loader.addListenerOrdering(previous, id);
            previous = id;
        }
    }

    private record Listener(String name, PreparableReloadListener delegate) {}
}
