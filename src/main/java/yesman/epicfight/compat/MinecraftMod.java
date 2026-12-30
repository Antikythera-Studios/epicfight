package yesman.epicfight.compat;

import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.EpicFight;

// List of mods with custom compatibility modules.
// Only includes mods requiring manual registration via ICompatModule.
// Mods with official API entry-points (e.g., Shoulder Surfing, Controlify, JEI) are excluded.
// Dropped mods (no Fabric port): KubeJS, Vampirism, Werewolves.
// Curios replaced by Trinkets on Fabric (see TrinketsCompat).
public enum MinecraftMod {
    GECKO_LIB("geckolib", true, "yesman.epicfight.compat.geckolib.GeckolibCompat"),
    AZURE_LIB("azurelib", true, "yesman.epicfight.compat.azurelib.AzureLibCompat"),
    AZURE_LIB_ARMOR("azurelibarmor", true, "yesman.epicfight.compat.azurelib.AzureLibArmorCompat"),
    FIRST_PERSON("firstperson", true, "yesman.epicfight.compat.firstperson.FirstPersonCompat"),
    SKIN_LAYERS_3D("skinlayers3d", true, "yesman.epicfight.compat.skinlayer3d.SkinLayer3DCompat"),
    IRIS("iris", true, "yesman.epicfight.compat.iris.IRISCompat"),
    PLAYER_ANIMATOR("player_animation_library", true, "yesman.epicfight.compat.playeranimator.PlayerAnimatorCompat"),
    BETTER_THIRD_PERSON("betterthirdperson", true, "yesman.epicfight.compat.betterthirdperson.BetterThirdPersonCompat"),
    PLAYER_REVIVE("playerrevive", false, "yesman.epicfight.compat.playerrevive.PlayerReviveCompat"),
    WILDFIRES_GENDER_MOD("wildfire_gender", true, "yesman.epicfight.compat.fgm.WildfireFGMCompat"),
    SIMPLY_TOOLTIPS("simplytooltips", true, "yesman.epicfight.compat.simplytooltips.SimplyTooltipsModule"),
    SPATIAL_GUI("spatial-gui", true, "yesman.epicfight.compat.spatialgui.SpatialGUICompat"),
    TRINKETS("trinkets", true, "yesman.epicfight.compat.trinkets.TrinketsCompat", "trinkets_updated");

    private final @NotNull String modId;
    private final boolean isClientOnly;
    private final String compatibilityModule;

    private final String[] alternativeIds;

    MinecraftMod(@NotNull String modId, boolean isClientOnly, String compatibilityModule, String... alternativeIds) {
        this.alternativeIds = alternativeIds;
        this.modId = modId;
        this.isClientOnly = isClientOnly;
        this.compatibilityModule = compatibilityModule;
    }

    public @NotNull String getModId() {
        return modId;
    }

    public boolean isClientOnly() {
        return isClientOnly;
    }

    private Optional<ModContainer> installedMod() {
        FabricLoader loader = FabricLoader.getInstance();
        Optional<ModContainer> mod = loader.getModContainer(modId);
        for (String alternativeId : alternativeIds) {
            mod = mod.or(() -> loader.getModContainer(alternativeId));
        }
        return mod;
    }

    public boolean isLoaded() {
        return installedMod().isPresent();
    }

    public String versionString() {
        return installedMod()
            .map(container -> container.getMetadata().getVersion().getFriendlyString())
            .orElse("0.0.0");
    }

    // https://semver.org
    public enum VersionComponent {
        MAJOR(0), MINOR(1), PATCH(2);

        final int index;

        VersionComponent(int index) {
            this.index = index;
        }
    }

    public @Nullable Integer getVersionComponent(@NotNull VersionComponent component) {
        final String version = versionString();

        try {
            final String[] parts = version.split("\\.");
            return Integer.parseInt(parts[component.index]);
        } catch (Exception e) {
            EpicFight.LOGGER.error("Failed to parse the '{}' mod version '{}': {}", name(), version, e.toString());
            return null;
        }
    }

    public Optional<Class<? extends ICompatModule>> getCompatibilityModule() {
        try {
            String adapter = compatibilityModule;
            if (this == GECKO_LIB && FabricLoader.getInstance().getModContainer("minecraft")
                    .map(game -> game.getMetadata().getVersion().getFriendlyString().startsWith("26.")).orElse(false)) {
                adapter = "yesman.epicfight.compat.gecko26.Gecko26Compat";
            }
            return Optional.of(Class.forName(adapter, false, MinecraftMod.class.getClassLoader())
                .asSubclass(ICompatModule.class));
        } catch (ClassNotFoundException missing) {
            EpicFight.LOGGER.info("Epic Fight adapter for {} is absent from this build", modId);
        } catch (LinkageError incompatible) {
            EpicFight.LOGGER.warn("Epic Fight adapter for {} could not be linked", modId, incompatible);
        }
        return Optional.empty();
    }
}
