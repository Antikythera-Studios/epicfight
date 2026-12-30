package yesman.epicfight;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import yesman.epicfight.client.gui.widgets.common.ModelPreviewRenderer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import yesman.epicfight.api.data.reloader.ItemCapabilityReloadListener;
import yesman.epicfight.api.client.camera.EpicFightCameraAPI;
import yesman.epicfight.api.client.input.action.EpicFightInputAction;
import yesman.epicfight.api.client.input.action.InputAction;
import yesman.epicfight.api.client.input.action.MinecraftInputAction;
import yesman.epicfight.client.events.engine.IEventBasedEngine;
import yesman.epicfight.client.gui.widgets.AnchoredButton;
import yesman.epicfight.client.gui.widgets.ColorDeterminator;
import yesman.epicfight.client.gui.widgets.common.WidgetTheme;
import yesman.epicfight.client.input.EpicFightKeyMappings;
import yesman.epicfight.client.particle.AirBurstParticle;
import yesman.epicfight.client.particle.AnimationTrailParticle;
import yesman.epicfight.client.particle.AshDirectionalParticle;
import yesman.epicfight.client.particle.BloodParticle;
import yesman.epicfight.client.particle.BladeRushParticle;
import yesman.epicfight.client.particle.CatharsisParticle;
import yesman.epicfight.client.particle.CutParticle;
import yesman.epicfight.client.particle.DustParticle;
import yesman.epicfight.client.particle.EnderParticle;
import yesman.epicfight.client.particle.EntityAfterimageParticle;
import yesman.epicfight.client.particle.EviscerateParticle;
import yesman.epicfight.client.particle.FeatherParticle;
import yesman.epicfight.client.particle.ForceFieldEndParticle;
import yesman.epicfight.client.particle.ForceFieldParticle;
import yesman.epicfight.client.particle.GroundSlamParticle;
import yesman.epicfight.client.particle.HitBluntParticle;
import yesman.epicfight.client.particle.HitCutParticle;
import yesman.epicfight.client.particle.LaserParticle;
import yesman.epicfight.client.particle.ProjectileTrailParticle;
import yesman.epicfight.client.particle.TsunamiSplashParticle;
import yesman.epicfight.client.renderer.EpicFightFrustumHolder;
import yesman.epicfight.client.renderer.EntityRenderSource;
import yesman.epicfight.client.renderer.LegacyItemModels;
import yesman.epicfight.client.renderer.blockentity.FractureBlockRenderer;
import yesman.epicfight.client.renderer.entity.DroppedNetherStarRenderer;
import yesman.epicfight.client.renderer.entity.WitherGhostRenderer;
import yesman.epicfight.client.renderer.entity.WitherSkeletonMinionRenderer;
import yesman.epicfight.client.world.util.FakeLevel;
import yesman.epicfight.client.gui.screen.config.ItemsPreferenceScreen;
import yesman.epicfight.config.ClientConfig;
import yesman.epicfight.network.EpicFightClientPayloadRegistration;
import yesman.epicfight.network.EpicFightReloadListeners;
import yesman.epicfight.platform.fabric.client.FabricClientModPlatform;
import yesman.epicfight.registry.entries.EpicFightBlockEntities;
import yesman.epicfight.registry.entries.EpicFightEntityTypes;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.world.capabilities.provider.CommonEntityPatchProvider;

public class EpicFightFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        EpicFightClient.initialize(new FabricClientModPlatform());
        LegacyItemModels.register();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            yesman.epicfight.client.renderer.EpicFightRenderTypes.clearWorldRenderTypes();
            yesman.epicfight.client.renderer.GpuSkinningPalette.shutdown();
            yesman.epicfight.client.online.texture.RemoteTexture.shutdown(client);
        });
        PictureInPictureRendererRegistry.register(context -> new ModelPreviewRenderer());

        LevelExtractionEvents.END_EXTRACTION.register(context -> {
            var level = context.levelState();
            EpicFightFrustumHolder.set(level.cameraRenderState.cullFrustum);
            var camera = EpicFightCameraAPI.getInstance();
            if (camera.isLockingOnTarget()) {
                for (var state : level.entityRenderStates) {
                    var source = EntityRenderSource.get(state);
                    if (source != null && camera.shouldHighlightTarget(source.entity())) {
                        state.outlineColor = 0xff000000 | ClientConfig.packedTargetOutlineColor;
                        level.shouldShowEntityOutlines = true;
                    }
                }
            }
        });

        // Register entity renderers
        registerRenderer(EpicFightEntityTypes.AREA_EFFECT_BREATH.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        registerRenderer(EpicFightEntityTypes.DROPPED_NETHER_STAR.get(), DroppedNetherStarRenderer::new);
        registerRenderer(EpicFightEntityTypes.DEATH_HARVEST_ORB.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        registerRenderer(EpicFightEntityTypes.DODGE_LOCATION_INDICATOR.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        registerRenderer(EpicFightEntityTypes.WITHER_GHOST_CLONE.get(), WitherGhostRenderer::new);
        registerRenderer(EpicFightEntityTypes.WITHER_SKELETON_MINION.get(), WitherSkeletonMinionRenderer::new);
        net.minecraft.core.Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
            BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(EpicFightBlockEntities.FRACTURE.get()),
            (net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<yesman.epicfight.world.level.block.entity.FractureBlockEntity, FractureBlockRenderer.State>) FractureBlockRenderer::new);

        // Register particle providers
        ParticleProviderRegistry registry = ParticleProviderRegistry.getInstance();
        registry.register(EpicFightParticles.ENDERMAN_DEATH_EMIT.get(), EnderParticle.EndermanDeathEmitProvider::new);
        registry.register(EpicFightParticles.HIT_BLUNT.get(), HitBluntParticle.Provider::new);
        registry.register(EpicFightParticles.CUT.get(), CutParticle.Provider::new);
        registry.register(EpicFightParticles.NORMAL_DUST.get(), DustParticle.NormalDustProvider::new);
        registry.register(EpicFightParticles.DUST_EXPANSIVE.get(), DustParticle.ExpansiveDustProvider::new);
        registry.register(EpicFightParticles.DUST_CONTRACTIVE.get(), DustParticle.ContractiveDustProvider::new);
        registry.register(EpicFightParticles.BLOOD.get(), BloodParticle.Provider::new);
        registry.register(EpicFightParticles.BLADE_RUSH_SKILL.get(), BladeRushParticle.Provider::new);
        registry.register(EpicFightParticles.BREATH_FLAME.get(), EnderParticle.BreathFlameProvider::new);
        registry.register(EpicFightParticles.TSUNAMI_SPLASH.get(), TsunamiSplashParticle.Provider::new);
        registry.register(EpicFightParticles.FEATHER.get(), FeatherParticle.Provider::new);
        registry.register(EpicFightParticles.ASH_DIRECTIONAL.get(), AshDirectionalParticle.Provider::new);
        registry.register(EpicFightParticles.CATHARSIS.get(), CatharsisParticle.Provider::new);
        registry.register(EpicFightParticles.HIT_BLADE.get(), new HitCutParticle.Provider());
        registry.register(EpicFightParticles.EVISCERATE.get(), new EviscerateParticle.Provider());
        registry.register(EpicFightParticles.GROUND_SLAM.get(), new GroundSlamParticle.Provider());
        registry.register(EpicFightParticles.GROUND_FRACTURE.get(), new GroundSlamParticle.BlockParticleProvider());
        registry.register(EpicFightParticles.FORCE_FIELD.get(), new ForceFieldParticle.Provider());
        registry.register(EpicFightParticles.FORCE_FIELD_END.get(), new ForceFieldEndParticle.Provider());
        registry.register(EpicFightParticles.ADRENALINE_PLAYER_BEATING.get(), new EntityAfterimageParticle.AdrenalineParticleProvider());
        registry.register(EpicFightParticles.ENTITY_AFTER_IMAGE.get(), new EntityAfterimageParticle.WhiteAfterimageProvider());
        registry.register(EpicFightParticles.WHITE_AFTERIMAGE.get(), new EntityAfterimageParticle.WhiteAfterimageProvider());
        registry.register(EpicFightParticles.LASER.get(), new LaserParticle.Provider());
        registry.register(EpicFightParticles.NEUTRALIZE.get(), new DustParticle.ExpansiveMetaParticle.Provider());
        registry.register(EpicFightParticles.BOSS_CASTING.get(), new DustParticle.ContractiveMetaParticle.Provider());
        registry.register(EpicFightParticles.SWING_TRAIL.get(), new AnimationTrailParticle.Provider());
        registry.register(EpicFightParticles.PROJECTILE_TRAIL.get(), new ProjectileTrailParticle.Provider());
        registry.register(EpicFightParticles.AIR_BURST.get(), new AirBurstParticle.Provider());

        IEventBasedEngine.init(null, null);
        EpicFightReloadListeners.registerClient();

        // Register built-in resource pack
        net.fabricmc.fabric.api.resource.ResourceManagerHelper.registerBuiltinResourcePack(
            EpicFight.identifier("epicfight_legacy"),
            FabricLoader.getInstance().getModContainer(EpicFight.MODID).orElseThrow(),
            net.fabricmc.fabric.api.resource.ResourcePackActivationType.NORMAL
        );

        // Load CLIENT config
        java.nio.file.Path configDir = FabricLoader.getInstance().getConfigDir();
        yesman.epicfight.platform.neoforged.fml.config.ModConfig clientCfg = new yesman.epicfight.platform.neoforged.fml.config.ModConfig(
            yesman.epicfight.platform.neoforged.fml.config.ModConfig.Type.CLIENT, yesman.epicfight.config.ClientConfig.SPEC, configDir, EpicFight.MODID);
        yesman.epicfight.config.ClientConfig.epicfight$modConfigLoading(clientCfg);

        EpicFightClientPayloadRegistration.registerClientHandlers();

        // Register client-side extensible enums
        InputAction.ENUM_MANAGER.registerEnumCls(EpicFight.MODID, EpicFightInputAction.class);
        InputAction.ENUM_MANAGER.registerEnumCls("minecraft", MinecraftInputAction.class);
        InputAction.ENUM_MANAGER.loadEnum();
        WidgetTheme.ENUM_MANAGER.registerEnumCls(EpicFight.MODID + ":color_determinator_theme", ColorDeterminator.Theme.class);
        WidgetTheme.ENUM_MANAGER.registerEnumCls(EpicFight.MODID + ":anchored_button_built_in_theme", AnchoredButton.BuiltInTheme.class);
        WidgetTheme.ENUM_MANAGER.loadEnum();

        EpicFightKeyMappings.registerKeys();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED
            .register(client -> EpicFightKeyMappings.migrateLegacyCombatBindings(client.options));
        CommonEntityPatchProvider.ClientModule.registerClientPlayerPatches();

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (handler.getConnection().isMemoryConnection()) {
                ItemsPreferenceScreen.initializeDefaults();
            }
        });
        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> {
            if (level instanceof FakeLevel) return;
            EpicFightCameraAPI.getInstance().resetForLevelChange();
            EpicFightFrustumHolder.set(null);
            if (level == null) {
                FakeLevel.unloadFakeLevel();
                return;
            }

            try {
                FakeLevel.getFakeLevel(level);
            } catch (RuntimeException exception) {
                EpicFight.LOGGER.warn("FakeLevel load failed", exception);
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ItemCapabilityReloadListener.onDisconnect(handler.getConnection().isMemoryConnection());
            EpicFightCameraAPI.getInstance().resetForLevelChange();
            EpicFightFrustumHolder.set(null);
            FakeLevel.unloadFakeLevel();
        });

        // Wire screen event hooks
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) ->
                !yesman.epicfight.api.client.event.impl.VanillaGUIEventHooks.onMouseButtonPressedInScreen(screen));
            ScreenMouseEvents.allowMouseRelease(screen).register((s, event) ->
                !yesman.epicfight.api.client.event.impl.VanillaGUIEventHooks.onMouseButtonReleasedInScreen(screen));
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) ->
                !yesman.epicfight.api.client.event.impl.VanillaGUIEventHooks.onKeyboardPressedInScreen(screen, event.key()));
        });
    }

    private static <T extends net.minecraft.world.entity.Entity> void registerRenderer(
            net.minecraft.world.entity.EntityType<? extends T> type, net.minecraft.client.renderer.entity.EntityRendererProvider<T> provider) {
        net.minecraft.core.Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), provider);
    }
}
