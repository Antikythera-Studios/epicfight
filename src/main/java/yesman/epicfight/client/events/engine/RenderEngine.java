package yesman.epicfight.client.events.engine;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;




import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import yesman.epicfight.EpicFight;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.client.animation.AnimationSubFileReader;
import yesman.epicfight.api.client.camera.EpicFightCameraAPI;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.registry.RegisterPatchedRenderersEvent;
import yesman.epicfight.api.client.event.types.render.RenderEnderDragonEvent;
import yesman.epicfight.api.client.event.types.render.RenderHandEvent;
import yesman.epicfight.api.client.event.types.render.RenderLivingPreEvent;
import yesman.epicfight.api.client.event.types.render.RenderNameTagEvent;
import yesman.epicfight.api.client.input.InputManager;
import yesman.epicfight.api.client.input.action.EpicFightInputAction;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.client.model.SoftBodyTranslatable;
import yesman.epicfight.api.client.physics.cloth.ClothSimulatable;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.client.ClientEngine;
import yesman.epicfight.client.gui.BattleModeGui;
import yesman.epicfight.client.gui.CombatHudGraphics;
import yesman.epicfight.client.gui.EntityUI;
import yesman.epicfight.client.gui.VersionNotifier;
import yesman.epicfight.client.gui.screen.overlay.OverlayManager;
import yesman.epicfight.client.input.EpicFightKeyMappings;
import yesman.epicfight.client.mesh.HumanoidMesh;
import yesman.epicfight.client.renderer.EpicFightRenderTypes;
import yesman.epicfight.client.renderer.EntityRenderSource;
import yesman.epicfight.client.renderer.MiningBlockGuide;
import yesman.epicfight.client.renderer.FirstPersonRenderer;
import yesman.epicfight.client.renderer.patched.entity.*;
import yesman.epicfight.client.renderer.patched.item.*;
import yesman.epicfight.client.renderer.patched.layer.WearableItemLayer;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.config.ClientConfig;
import yesman.epicfight.registry.entries.EpicFightEntityTypes;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.boss.BossPatch;
import yesman.epicfight.world.capabilities.entitypatch.boss.enderdragon.EnderDragonPatch;
import yesman.epicfight.world.capabilities.item.*;
import yesman.epicfight.world.gamerule.EpicFightGameRules;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@SuppressWarnings("rawtypes")
public class RenderEngine implements IEventBasedEngine {
    private static final RenderEngine INSTANCE = new RenderEngine();

    public static RenderEngine getInstance() {
        return INSTANCE;
    }

    public final BattleModeGui battleModeHUD;
    public final VersionNotifier versionNotifier;
    public final Minecraft minecraft;

    private final BiMap<EntityType<?>, Function<EntityType<?>, PatchedEntityRenderer>> entityRendererProvider;
    private final Map<EntityType<?>, PatchedEntityRenderer> entityRendererCache;
    private final Map<Item, RenderItemBase> itemRendererMapByInstance;
    private final Map<Class<?>, RenderItemBase> itemRendererMapByClass;
    private final Map<UUID, BossPatch> bossEventOwners = new ConcurrentHashMap<> ();
    private final OverlayManager overlayManager;

    private FirstPersonRenderer firstPersonRenderer;
    private PHumanoidRenderer<?, ?, ?, ?, ?> basicHumanoidRenderer;
    private int modelInitTimer;
    private EntityRendererProvider.Context pendingContext;
    private EntityRendererProvider.Context rendererContext;
    private final Map<EntityType<?>, RendererSelection> rendererSelections = new LinkedHashMap<>();

    private RenderEngine() {
        this.minecraft = Minecraft.getInstance();
        this.battleModeHUD = new BattleModeGui(this.minecraft);
        this.versionNotifier = new VersionNotifier(this.minecraft);
        this.entityRendererProvider = HashBiMap.create();
        this.entityRendererCache = new HashMap<> ();
        this.itemRendererMapByInstance = new HashMap<> ();
        this.itemRendererMapByClass = new HashMap<> ();
        this.overlayManager = new OverlayManager();
    }

    public void reloadItemRenderers(Map<Identifier, JsonElement> objects) {
        CombatHudGraphics.clearTextureCache();
        //Clear item renderers
        this.itemRendererMapByInstance.clear();
        this.itemRendererMapByClass.clear();

        Map<Identifier, Function<JsonElement, RenderItemBase>> itemRenderers = new HashMap<> ();
        itemRenderers.put(Identifier.withDefaultNamespace("base"), RenderItemBase::new);
        itemRenderers.put(Identifier.withDefaultNamespace("ranged"), RenderTwoHandedRangedWeapon::new);
        itemRenderers.put(Identifier.withDefaultNamespace("map"), RenderFilledMap::new);
        itemRenderers.put(Identifier.withDefaultNamespace("shield"), RenderShield::new);
        itemRenderers.put(Identifier.withDefaultNamespace("trident"), RenderTrident::new);
        itemRenderers.put(EpicFight.identifier("uchigatana"), RenderKatana::new);

        EpicFightClientEventHooks.Registry.PATCHED_ITEM.post(new RegisterPatchedRenderersEvent.Item(itemRenderers));

        for (Map.Entry<Identifier, JsonElement> entry : objects.entrySet()) {
            Identifier rl = entry.getKey();
            String pathString = rl.getPath();
            Identifier registryName = Identifier.fromNamespaceAndPath(rl.getNamespace(), pathString);

            if (!BuiltInRegistries.ITEM.containsKey(registryName)) {
                EpicFight.LOGGER.warn("Failed to load item skin: no item named " + registryName);
                continue;
            }

            Item item = BuiltInRegistries.ITEM.getValue(registryName);
            Function<JsonElement, RenderItemBase> rendererProvider;

            if (entry.getValue().getAsJsonObject().has("renderer")) {
                Identifier rendererName = Identifier.parse(entry.getValue().getAsJsonObject().get("renderer").getAsString());

                if (itemRenderers.containsKey(rendererName)) {
                    rendererProvider = itemRenderers.get(rendererName);
                } else {
                    EpicFight.LOGGER.warn("No renderer named " + rendererName);
                    rendererProvider = RenderItemBase::new;
                }
            } else {
                rendererProvider = RenderItemBase::new;
            }

            RenderItemBase itemRenderer = rendererProvider.apply(entry.getValue());
            this.itemRendererMapByInstance.put(item, itemRenderer);
        }

        JsonObject defaultSkin = new JsonObject();
        RenderItemBase baseRenderer = new RenderItemBase(defaultSkin);
        RenderTwoHandedRangedWeapon bowRenderer = new RenderTwoHandedRangedWeapon(objects.getOrDefault(BuiltInRegistries.ITEM.getKey(Items.BOW), defaultSkin));
        RenderTwoHandedRangedWeapon crossbowRenderer = new RenderTwoHandedRangedWeapon(objects.getOrDefault(BuiltInRegistries.ITEM.getKey(Items.CROSSBOW), defaultSkin));
        RenderTrident tridentRenderer = new RenderTrident(objects.getOrDefault(BuiltInRegistries.ITEM.getKey(Items.TRIDENT), defaultSkin));
        RenderFilledMap mapRenderer = new RenderFilledMap(objects.getOrDefault(BuiltInRegistries.ITEM.getKey(Items.FILLED_MAP), defaultSkin));
        RenderShield shieldRenderer = new RenderShield(objects.getOrDefault(BuiltInRegistries.ITEM.getKey(Items.SHIELD), defaultSkin));

        // Render by item classes
        this.itemRendererMapByClass.put(BowItem.class, bowRenderer);
        this.itemRendererMapByClass.put(CrossbowItem.class, crossbowRenderer);
        this.itemRendererMapByClass.put(ShieldItem.class, baseRenderer);
        this.itemRendererMapByClass.put(TridentItem.class, tridentRenderer);
        this.itemRendererMapByClass.put(ShieldItem.class, shieldRenderer);

        // Render by capability classes
        this.itemRendererMapByClass.put(BowCapability.class, bowRenderer);
        this.itemRendererMapByClass.put(CrossbowCapability.class, crossbowRenderer);
        this.itemRendererMapByClass.put(TridentCapability.class, tridentRenderer);
        this.itemRendererMapByClass.put(MapCapability.class, mapRenderer);
        this.itemRendererMapByClass.put(ShieldCapability.class, shieldRenderer);
    }

    public void resetRenderers() {
        this.entityRendererCache.clear();

        for (Map.Entry<EntityType<?>, Function<EntityType<?>, PatchedEntityRenderer>> entry : this.entityRendererProvider.entrySet()) {
            this.entityRendererCache.put(entry.getKey(), entry.getValue().apply(entry.getKey()));
        }

        EpicFightClientEventHooks.Registry.MODIFY_PATCHED_ENTITY.post(new RegisterPatchedRenderersEvent.ModifyEntity(this.entityRendererCache));
    }

    public void clearCustomEntityRenderers() {
        this.rendererSelections.clear();
        if (this.rendererContext != null) {
            this.resetRenderers();
        }
    }

    public void registerCustomEntityRenderer(EntityType<?> entityType, String renderer, CompoundTag data) {
        if (StringUtil.isNullOrEmpty(renderer)) {
            return;
        }
        var selection = new RendererSelection(renderer, data.copy());
        this.rendererSelections.put(entityType, selection);
        if (this.rendererContext != null) {
            this.applyCustomEntityRenderer(entityType, selection);
        }
    }

    @SuppressWarnings("unchecked")
    private void applyCustomEntityRenderer(EntityType<?> entityType, RendererSelection selection) {
        String rendererName = selection.name();
        CompoundTag compound = selection.data();
        var context = this.rendererContext;
        if ("player".equals(rendererName)) {
            this.entityRendererCache.put(entityType, this.basicHumanoidRenderer);
            return;
        }
        if ("epicfight:custom".equals(rendererName)) {
            var model = Identifier.tryParse(compound.getStringOr("model", ""));
            if (model == null) {
                EpicFight.LOGGER.warn("Cannot register a custom renderer without a model for {}", entityType);
                return;
            }
            if (compound.getBooleanOr("isHumanoid", compound.getBooleanOr("humanoid", false))) {
                var mesh = Meshes.getOrCreate(model, loader -> loader.loadSkinnedMesh(HumanoidMesh::new));
                this.entityRendererCache.put(entityType, new PCustomHumanoidEntityRenderer<>(mesh, context, entityType));
            } else {
                var mesh = Meshes.getOrCreate(model, loader -> loader.loadSkinnedMesh(yesman.epicfight.api.client.model.SkinnedMesh::new));
                this.entityRendererCache.put(entityType, new PCustomEntityRenderer(mesh));
            }
            return;
        }

        var rendererId = Identifier.tryParse(rendererName);
        var preset = rendererId == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(rendererId).orElse(null);
        var factory = this.entityRendererProvider.get(preset);
        if (factory == null) {
            EpicFight.LOGGER.warn("Unknown renderer preset {} for {}", rendererName, entityType);
            return;
        }
        var patched = factory.apply(entityType);
        var entityRenderers = context.getEntityRenderDispatcher().renderers;
        if (!(entityRenderers.get(entityType) instanceof LivingEntityRenderer<?, ?, ?>)
            && patched instanceof PatchedLivingEntityRenderer living
            && entityRenderers.get(preset) instanceof LivingEntityRenderer<?, ?, ?> base) {
            patched = new PresetRenderer(context, entityType, base, living.getDefaultMesh());
        }
        this.entityRendererCache.put(entityType, patched);
    }

    private record RendererSelection(String name, CompoundTag data) {}


    public RenderItemBase getItemRenderer(ItemStack itemstack) {
        RenderItemBase renderItem = this.itemRendererMapByInstance.get(itemstack.getItem());

        if (renderItem == null) {
            renderItem = this.findMatchingRendererByClass(itemstack.getItem().getClass());

            if (renderItem == null) {
                CapabilityItem itemCap = EpicFightCapabilities.getItemStackCapability(itemstack);
                renderItem = this.findMatchingRendererByClass(itemCap.getClass());
            }

            if (renderItem == null) {
                // Get generic renderer
                renderItem = this.itemRendererMapByInstance.get(Items.AIR);
            }

            this.itemRendererMapByInstance.put(itemstack.getItem(), renderItem);
        }

        return renderItem;
    }

    private RenderItemBase findMatchingRendererByClass(Class<?> clazz) {
        RenderItemBase renderer = null;

        for (; clazz != null && renderer == null; clazz = clazz.getSuperclass()) {
            renderer = this.itemRendererMapByClass.get(clazz);
        }

        return renderer;
    }

    public PatchedEntityRenderer getEntityRenderer(Entity entity) {
        return this.getEntityRenderer(entity.getType());
    }

    public PatchedEntityRenderer getEntityRenderer(EntityType entityType) {
        return this.entityRendererCache.get(entityType);
    }

    public boolean hasRendererFor(Entity entity) {
        return this.entityRendererCache.computeIfAbsent(entity.getType(), (key) -> this.entityRendererProvider.containsKey(key) ? this.entityRendererProvider.get(entity.getType()).apply(entity.getType()) : null) != null;
    }

    public Set<Identifier> getRendererEntries() {
        Set<Identifier> availableRendererEntities = this.entityRendererProvider.keySet().stream().map((entityType) -> EntityType.getKey(entityType)).collect(Collectors.toSet());
        availableRendererEntities.add(EpicFight.identifier("custom"));

        return availableRendererEntities;
    }

    public void setModelInitializerTimer(int tick) {
        this.modelInitTimer = tick;
    }

    public OverlayManager getOverlayManager() {
        return this.overlayManager;
    }

    public FirstPersonRenderer getFirstPersonRenderer() {
        return firstPersonRenderer;
    }

    public boolean shouldRenderVanillaModel() {
        return ClientEngine.getInstance().isVanillaModelDebuggingMode() || this.modelInitTimer > 0;
    }

    public static boolean isLocalPlayerInFirstPerson(Entity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        return (entity == minecraft.player) && minecraft.gui.screen() == null && minecraft.options.getCameraType().isFirstPerson();
    }

    public void addBossEventOwner(UUID uuid, BossPatch bosspatch) {
        this.bossEventOwners.put(uuid, bosspatch);
    }

    public void removeBossEventOwner(UUID uuid, BossPatch bosspatch) {
        this.bossEventOwners.remove(uuid);
    }

    public void initHUD(LocalPlayerPatch playerpatch) {
        this.battleModeHUD.init(playerpatch);
        this.versionNotifier.init();
    }

    private void freeUnusedSources() {
        this.bossEventOwners.entrySet().removeIf((entry) -> {
            Entity entity = entry.getValue().cast().getOriginal();
            return !entity.isAlive() || entity.isRemoved();
        });

        if (!RenderSystem.isOnRenderThread()) {
            this.minecraft.execute(() -> {
                EpicFightRenderTypes.freeUnusedWorldRenderTypes();
            });
        } else {
            EpicFightRenderTypes.freeUnusedWorldRenderTypes();
        }
    }

    public void clear() {
        EpicFightCameraAPI.getInstance().zoomOut(0);
        this.bossEventOwners.clear();
        this.minecraft.execute(() -> {
            this.clearCustomEntityRenderers();
            EpicFightRenderTypes.clearWorldRenderTypes();
        });
    }

    public static boolean hitResultEquals(@Nullable HitResult hitResult, HitResult.Type hitType) {
        return hitResult == null ? false : hitType.equals(hitResult.getType());
    }

    public static boolean hitResultNotEquals(@Nullable HitResult hitResult, HitResult.Type hitType) {
        return hitResult == null ? true : !hitType.equals(hitResult.getType());
    }

    /// More strict type sensitive hit result getter by instanceof
    public static BlockHitResult asBlockHitResult(@Nullable HitResult hitResult) {
        if (hitResult == null) {
            return null;
        }

        if (hitResult.getType() == HitResult.Type.BLOCK && hitResult instanceof BlockHitResult blockHitResult) {
            return blockHitResult;
        }

        return null;
    }

    /// More strict type sensitive hit result getter by instanceof
    public static EntityHitResult asEntityHitResult(@Nullable HitResult hitResult) {
        if (hitResult == null) {
            return null;
        }

        if (hitResult.getType() == HitResult.Type.ENTITY && hitResult instanceof EntityHitResult entityHitResult) {
            return entityHitResult;
        }

        return null;
    }

    /******************
     * EventHook listeners (ported from NeoForge to Fabric callbacks)
     ******************/
    @SuppressWarnings("unchecked")
    public boolean submitCustomEntityPreset(EntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                                            CameraRenderState camera) {
        var source = EntityRenderSource.get(state);
        if (source == null || !(this.getEntityRenderer(source.entity()) instanceof PresetRenderer preset)) {
            return false;
        }
        var patch = EpicFightCapabilities.getEntityPatch(source.entity(), LivingEntityPatch.class);
        return patch != null && patch.overrideRender()
            && preset.submitPreset(source, (LivingEntityPatch<LivingEntity>) patch, state, pose, collector, camera);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void epicfight$renderLivingPre(RenderLivingPreEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level() == null) {
            return;
        }
        LivingEntityPatch<?> entityPatch = EpicFightCapabilities.getEntityPatch(entity, LivingEntityPatch.class);
        if (entityPatch != null && entityPatch.overrideRender() && this.hasRendererFor(entity)) {
            PatchedEntityRenderer renderer = this.getEntityRenderer(entity);
            if (event.isGuiPreview() && entityPatch instanceof LocalPlayerPatch local) {
                event.getPoseStack().pushPose();
                try {
                    event.getPoseStack().translate(0, .1F, 0);
                    local.withGuiPose(event.getState(), () -> renderer.submitLiving(entity, entityPatch, event, false));
                } finally {
                    event.getPoseStack().popPose();
                }
            } else {
                boolean debugVanilla = this.shouldRenderVanillaModel();
                renderer.submitLiving(entity, entityPatch, event, debugVanilla);
                if (debugVanilla) {
                    event.getPoseStack().translate(this.modelInitTimer > 0 ? 10000.0F : 1.5F, 0.0F, 0.0F);
                    --this.modelInitTimer;
                }
            }
        }

        if (event.hasReplacedModel() && !event.isGuiPreview()) {
            var state = event.getState();
            var name = new RenderNameTagEvent(entity, state.nameTag != null ? state.nameTag : entity.getDisplayName(),
                event.getRenderer(), event.getPoseStack(), event.getCollector(), event.getPackedLight(), event.getPartialTick());
            EpicFightClientEventHooks.Render.RENDER_NAME_TAG.post(name);
            switch (name.getResult()) {
                case DENY -> state.nameTag = null;
                case ALWAYS_RENDER -> {
                    state.nameTag = name.getContent();
                    if (state.nameTagAttachment == null) {
                        state.nameTagAttachment = new Vec3(0, state.boundingBoxHeight + .5, 0);
                    }
                }
                case DEFAULT -> {
                    if (state.nameTag != null) {
                        state.nameTag = name.getContent();
                    }
                }
            }
        }
        if (!event.isGuiPreview() && !this.minecraft.gui.hud.isHidden() && !EpicFightGameRules.DISABLE_ENTITY_UI.getRuleValue(entity.level())) {
            EpicFightCapabilities.getUnparameterizedEntityPatch(this.minecraft.player, LocalPlayerPatch.class).ifPresent(playerPatch -> {
                for (EntityUI indicator : EntityUI.ENTITY_UI_LIST) {
                    if (indicator.shouldDraw(entity, entityPatch, playerPatch, event.getPartialTick())) {
                        indicator.draw(entity, entityPatch, playerPatch, event.getPoseStack(), event.getCollector(), event.getPartialTick());
                    }
                }
            });
        }
    }

    private Predicate<ItemStack> externalSkillTooltip = stack -> false;

    public void setExternalSkillTooltip(Predicate<ItemStack> renderer) {
        this.externalSkillTooltip = renderer;
    }

    private void epicfight$itemTooltip(ItemStack itemStack, Item.TooltipContext tooltipContext, TooltipFlag tooltipFlag, List<Component> tooltipLines) {
        if (ClientConfig.showEpicFightAttributesInTooltip && this.minecraft.level != null && this.minecraft.level.isClientSide()) {
            EpicFightCapabilities.getUnparameterizedEntityPatch(this.minecraft.player, LocalPlayerPatch.class).ifPresent(playerpatch -> {
                EpicFightCapabilities.getItemCapability(itemStack).ifPresent(itemCapability -> {
                    if (InputManager.isActionPhysicallyActive(EpicFightInputAction.WEAPON_INNATE_SKILL_TOOLTIP) && !this.externalSkillTooltip.test(itemStack)) {
                        Skill weaponInnateSkill = itemCapability.getInnateSkill(playerpatch, itemStack);
                        if (weaponInnateSkill != null) {
                            tooltipLines.clear();
                            List<Component> skilltooltip = weaponInnateSkill.getTooltipOnItem(itemStack, itemCapability, playerpatch);

                            for (Component s : skilltooltip) {
                                tooltipLines.add(s);
                            }
                        }
                    } else {
                        if (!this.externalSkillTooltip.test(itemStack)) {
                            itemCapability.modifyItemTooltip(itemStack, tooltipLines, playerpatch);
                        } else {
                            itemCapability.modifySimplyTooltip(itemStack, tooltipLines, playerpatch);
                        }

                        for (int i = 0; i < tooltipLines.size(); i++) {
                            Component textComp = tooltipLines.get(i);

                            if (!textComp.getSiblings().isEmpty()) {
                                Component sibling = textComp.getSiblings().getFirst();

                                if (sibling instanceof MutableComponent mutableComponent && mutableComponent.getContents() instanceof TranslatableContents translatableContent) {
                                    if (translatableContent.getArgs().length > 1 && translatableContent.getArgs()[1] instanceof MutableComponent mutableComponent$2) {
                                        if (mutableComponent$2.getContents() instanceof TranslatableContents translatableContent$2) {
                                            if (translatableContent$2.getKey().equals(Attributes.ATTACK_SPEED.value().getDescriptionId())) {
                                                float weaponSpeed = (float)playerpatch.getWeaponAttribute(Attributes.ATTACK_SPEED, itemStack);
                                                tooltipLines.remove(i);
                                                tooltipLines.add(i, Component.literal(String.format(" %.2f ", playerpatch.getModifiedAttackSpeedOfItem(itemCapability, weaponSpeed)))
                                                        .append(Component.translatable(Attributes.ATTACK_SPEED.value().getDescriptionId())));

                                            } else if (translatableContent$2.getKey().equals(Attributes.ATTACK_DAMAGE.value().getDescriptionId())) {
                                                float weaponDamage = (float)playerpatch.getWeaponAttribute(Attributes.ATTACK_DAMAGE, itemStack);
                                                String damageFormat = ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(playerpatch.getModifiedBaseDamage(weaponDamage));

                                                tooltipLines.remove(i);
                                                tooltipLines.add(i, Component.literal(String.format(" %s ", damageFormat))
                                                                        .append(Component.translatable(Attributes.ATTACK_DAMAGE.value().getDescriptionId()))
                                                                        .withStyle(ChatFormatting.DARK_GREEN));
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Skill weaponInnateSkill = itemCapability.getInnateSkill(playerpatch, itemStack);
                        if (weaponInnateSkill != null && !this.externalSkillTooltip.test(itemStack)) {
                            tooltipLines.add(Component.translatable("inventory.epicfight.guide_innate_tooltip", yesman.epicfight.client.input.InputUtils.getKey(EpicFightKeyMappings.WEAPON_INNATE_SKILL_TOOLTIP).getDisplayName()).withStyle(ChatFormatting.DARK_GRAY));
                        }
                    }
                });
            });
        }
    }


    private void epicfight$extractHud(GuiGraphicsExtractor graphics) {
        DeltaTracker deltaTracker = this.minecraft.getDeltaTracker();
        LocalPlayerPatch patch = EpicFightCapabilities.ClientModule.getCachedLocalPlayerPatch();
        if (patch == null || patch.getOriginal() != this.minecraft.player) {
            return;
        }

        if (!this.minecraft.gui.hud.isHidden()) {
            patch.getPlayerSkills().listSkillContainers().filter(container -> !container.isEmpty()).forEach(container ->
                container.getSkill().onScreen(patch, graphics.guiWidth(), graphics.guiHeight()));
            this.battleModeHUD.extract(graphics, deltaTracker, patch);
            this.versionNotifier.render(graphics, true);
        }

        this.overlayManager.renderTick(graphics, deltaTracker);
    }

    private static final Identifier YELLOWBAR_BACKGROUND = Identifier.withDefaultNamespace("boss_bar/yellow_background");
    private static final Identifier YELLOWBAR_PROGRESS = Identifier.withDefaultNamespace("boss_bar/yellow_progress");

    public void epicfight$bossEventProgress(GuiGraphicsExtractor graphics, int x, int y, BossEvent bossEvent) {
        var owner = this.bossEventOwners.get(bossEvent.getId());
        if (owner == null) {
            return;
        }

        LivingEntityPatch<?> patch = owner.cast();
        if (patch.getOriginal().getType() != EntityTypes.ENDER_DRAGON || patch.getMaxStunShield() <= 0) {
            return;
        }

        int filled = Math.round(182 * CombatHudGraphics.progress(patch.getStunShield() / patch.getMaxStunShield()));
        if (filled > 0) {
            graphics.blitSprite(GuiPipeline.TEXTURED, YELLOWBAR_BACKGROUND, x, y + 6, 182, 5);
            graphics.blitSprite(GuiPipeline.TEXTURED, YELLOWBAR_PROGRESS, 182, 5, 0, 0, x, y + 6, filled, 5);
        }
    }

    private static BooleanSupplier firstPersonBodyOwner = () -> false;

    public static void setFirstPersonBodyOwner(BooleanSupplier owner) {
        firstPersonBodyOwner = Objects.requireNonNull(owner, "owner must not be null");
    }

    private void epicfight$renderHand(RenderHandEvent event) {
        LocalPlayerPatch patch = EpicFightCapabilities.ClientModule.getCachedLocalPlayerPatch();
        if (patch == null || patch.getOriginal() != event.getPlayer() || !patch.isEpicFightMode()
            || !ClientConfig.enableAnimatedFirstPersonModel || firstPersonBodyOwner.getAsBoolean()
            || this.firstPersonRenderer == null) {
            return;
        }
        var hands = event.getHands();
        var mainHand = this.getItemRenderer(hands.mainHandItem);
        var offHand = this.getItemRenderer(hands.offHandItem);
        if ((mainHand != null && mainHand.forceVanillaFirstPerson())
            || (offHand != null && offHand.forceVanillaFirstPerson())) {
            return;
        }
        if (this.firstPersonRenderer.submit(patch, event)) {
            event.cancel();
        }
    }

    private void epicfight$renderEnderDragon(RenderEnderDragonEvent event) {
        EnderDragon dragon = event.getEntity();
        if (event.isCanceled() || !this.hasRendererFor(dragon) || !(this.getEntityRenderer(dragon) instanceof PEnderDragonRenderer renderer)) {
            return;
        }

        EpicFightCapabilities.getUnparameterizedEntityPatch(dragon, EnderDragonPatch.class).ifPresent(patch -> {
            if (renderer.submit(patch, event)) {
                event.cancel();
            }
        });
    }

    private void epicfight$clientTick$Pre(Minecraft client) {
        EpicFightCameraAPI.getInstance().preClientTick();
        this.freeUnusedSources();
    }

    private void epicfight$clientTick$Post(Minecraft client) {
        EpicFightCameraAPI.getInstance().postClientTick();
        var patch = EpicFightCapabilities.ClientModule.getCachedLocalPlayerPatch();
        if (patch != null && patch.getOriginal() == client.player) {
            this.battleModeHUD.tick(patch);
        }
    }

    private void epicfight$levelTickPost(Minecraft client) {
        if (this.minecraft.level == null || !this.minecraft.level.isClientSide()) {
            return;
        }

        EntityUI.HEALTH_BAR.tick();
    }

    private void epicfight$extractLevel(LevelExtractionContext context) {
        EntityUI.HEALTH_BAR.reset();
        var patch = EpicFightCapabilities.ClientModule.getCachedLocalPlayerPatch();
        boolean inCombat = patch != null && patch.getOriginal() == this.minecraft.player && patch.isEpicFightMode();
        MiningBlockGuide.extract(context, inCombat, inCombat && patch.canPlayAttackAnimation(),
            ClientConfig.mineBlockGuideOption.showBlockHighlight());
    }

    /**********************
     * EventHook listeners end
     **********************/

    /**********************
     * Mod EventHook listeners
     **********************/
    @SuppressWarnings("unchecked")
    private void epicfight$addLayers(EntityRendererProvider.Context context) {
        this.entityRendererProvider.clear();
        this.entityRendererProvider.put(EntityTypes.CREEPER, (entityType) -> new PCreeperRenderer(context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.ENDERMAN, (entityType) -> new PEndermanRenderer(context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.ZOMBIE, (entityType) -> new PHumanoidRenderer<>(Meshes.BIPED_OLD_TEX, context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.ZOMBIE_VILLAGER, (entityType) -> new PZombieVillagerRenderer(context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.ZOMBIFIED_PIGLIN, (entityType) -> new PHumanoidRenderer<>(Meshes.PIGLIN, context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.HUSK, (entityType) -> new PHumanoidRenderer<>(Meshes.BIPED_OLD_TEX, context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.SKELETON, (entityType) -> new PHumanoidRenderer<>(Meshes.SKELETON, context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.WITHER_SKELETON, (entityType) -> new PHumanoidRenderer<>(Meshes.SKELETON, context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.STRAY, (entityType) -> new PStrayRenderer(context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.PLAYER, (entityType) -> new PPlayerRenderer(context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.SPIDER, (entityType) -> new PSpiderRenderer(context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.CAVE_SPIDER, (entityType) -> new PSpiderRenderer(context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.IRON_GOLEM, (entityType) -> new PIronGolemRenderer(context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.VINDICATOR, (entityType) -> new PVindicatorRenderer(context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.EVOKER, (entityType) -> new PIllagerRenderer<> (context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.WITCH, (entityType) -> new PWitchRenderer(context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.DROWNED, (entityType) -> new PDrownedRenderer(context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.PILLAGER, (entityType) -> new PIllagerRenderer<> (context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.RAVAGER, (entityType) -> new PRavagerRenderer(context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.VEX, (entityType) -> new PVexRenderer(context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.PIGLIN, (entityType) -> new PHumanoidRenderer<>(Meshes.PIGLIN, context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.PIGLIN_BRUTE, (entityType) -> new PHumanoidRenderer<>(Meshes.PIGLIN, context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.HOGLIN, (entityType) -> new PHoglinRenderer<> (context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.ZOGLIN, (entityType) -> new PHoglinRenderer<> (context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EntityTypes.ENDER_DRAGON, (entityType) -> new PEnderDragonRenderer());
        this.entityRendererProvider.put(EntityTypes.WITHER, (entityType) -> new PWitherRenderer(context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EpicFightEntityTypes.WITHER_SKELETON_MINION.get(), (entityType) -> new PWitherSkeletonMinionRenderer(context, entityType).initLayerLast(context, entityType));
        this.entityRendererProvider.put(EpicFightEntityTypes.WITHER_GHOST_CLONE.get(), (entityType) -> new WitherGhostCloneRenderer());

        this.firstPersonRenderer = new FirstPersonRenderer(context, EntityTypes.PLAYER);
        this.basicHumanoidRenderer = new PHumanoidRenderer<>(Meshes.BIPED, context, EntityTypes.PLAYER);

        EpicFightClientEventHooks.Registry.ADD_PATCHED_ENTITY.post(new RegisterPatchedRenderersEvent.AddEntity(this.entityRendererProvider, context));

        this.resetRenderers();
    }
    /**********************
     * Mod EventHook listeners end
     **********************/

    @Override
    public void gameEventBus(Object gameEventBus) {
        // Register Epic Fight custom events
        EpicFightClientEventHooks.Render.RENDER_ENDER_DRAGON.registerEvent(this::epicfight$renderEnderDragon);
        EpicFightClientEventHooks.Render.RENDER_LIVING_PRE.registerEvent(this::epicfight$renderLivingPre);
        EpicFightClientEventHooks.Render.RENDER_HAND.registerEvent(this::epicfight$renderHand);

        // Client tick events (combat tick loop + camera + HUD tick)
        ClientTickEvents.START_CLIENT_TICK.register(this::epicfight$clientTick$Pre);
        ClientTickEvents.END_CLIENT_TICK.register(this::epicfight$clientTick$Post);
        // Level tick post (entity health bar tick) — same END_CLIENT_TICK, guarded by level check
        ClientTickEvents.END_CLIENT_TICK.register(this::epicfight$levelTickPost);

        LevelExtractionEvents.END_EXTRACTION.register(this::epicfight$extractLevel);
        LevelRenderEvents.COLLECT_SUBMITS.register(MiningBlockGuide::submit);
        LevelRenderEvents.END_MAIN.register(context -> EntityUI.HEALTH_BAR.remove());

        // HUD render — battle HUD, skill icons, version notifier
        HudElementRegistry.addLast(EpicFight.identifier("combat_hud"), this::epicfight$extractHud);

        // Item tooltip — weapon stats / innate skill tooltip
        ItemTooltipCallback.EVENT.register(this::epicfight$itemTooltip);
    }

    @Override
    public void modEventBus(Object modEventBus) {
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) ->
            this.pendingContext = context);
    }

    public void completeRendererReload() {
        if (this.pendingContext == null) {
            return;
        }
        this.rendererContext = this.pendingContext;
        this.pendingContext = null;
        WearableItemLayer.clearModels();
        SoftBodyTranslatable.TRACKING_SIMULATION_SUBJECTS.removeIf(ClothSimulatable::invalid);
        for (ClothSimulatable owner : SoftBodyTranslatable.TRACKING_SIMULATION_SUBJECTS) {
            owner.getClothSimulator().getAllRunningObjects().forEach(entry ->
                owner.getClothSimulator().restart(entry.getKey()));
        }
        this.epicfight$addLayers(this.rendererContext);
        this.rendererSelections.forEach(this::applyCustomEntityRenderer);
    }

    /**
     * @deprecated Use {@link EpicFightCameraAPI#zoomIn()} instead
     */
    @Deprecated(forRemoval = true)
    public void zoomIn() {
        EpicFightCameraAPI.getInstance().zoomIn();
    }

    /**
     * @deprecated Use {@link EpicFightCameraAPI#zoomOut(int)} instead
     */
    @Deprecated(forRemoval = true)
    public void zoomOut(int zoomOutTicks) {
        EpicFightCameraAPI.getInstance().zoomOut(zoomOutTicks);
    }
}
