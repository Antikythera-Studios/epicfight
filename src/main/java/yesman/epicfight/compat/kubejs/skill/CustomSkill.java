package yesman.epicfight.compat.kubejs.skill;

import dev.latvian.mods.kubejs.client.LangKubeEvent;
import dev.latvian.mods.kubejs.registry.BuilderBase;
import dev.latvian.mods.kubejs.script.ConsoleJS;
import dev.latvian.mods.kubejs.typings.Info;
import dev.latvian.mods.rhino.util.HideFromJS;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import yesman.epicfight.api.event.EntityEventListener;
import yesman.epicfight.api.utils.ParseUtil;
import yesman.epicfight.client.gui.BattleModeGui;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.compat.kubejs.CallbackUtils;
import yesman.epicfight.registry.entries.EpicFightCreativeTabs;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.*;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class CustomSkill extends Skill {
    public record DrawOnGuiContext(BattleModeGui getGui, SkillContainer getContainer, GuiGraphics getGuiGraphics, float getX, float getY) {}
    public record OnScreenContext(LocalPlayerPatch getLocalPlayerPatch, float getResolutionX, float getResolutionY) {}
    public record GetTooltipOnItem(ItemStack getItemStack, CapabilityItem getCap, PlayerPatch<?> getPlayerPatch) {}

    private final BiConsumer<SkillContainer, EntityEventListener> onInitiate;
    private final Consumer<SkillContainer> onRemoved;
    private final BiConsumer<SkillContainer, CompoundTag> executeOnServer;
    private final BiConsumer<SkillContainer, CompoundTag> executeOnClient;
    private final BiConsumer<SkillContainer, CompoundTag> cancelOnServer;
    private final BiConsumer<SkillContainer, CompoundTag> cancelOnClient;
    private final Consumer<DrawOnGuiContext> drawOnGui;
    private final Predicate<SkillContainer> shouldDraw;
    private final Predicate<PlayerPatch<?>> canEquip;
    private final Predicate<SkillContainer> canExecute;
    private final Predicate<PlayerPatch<?>> executableState;
    private final BiConsumer<SkillContainer, Float> setConsumption;
    private final Consumer<SkillContainer> updateContainer;
    private final Function<PlayerPatch<?>, Number> cooldownRegenPerSecond;
    private final int defaultMaxStackSize;
    private final int defaultMaxDuration;
    private final Predicate<PlayerPatch<?>> shouldDeactivateAutomatically;
    private final Consumer<OnScreenContext> onScreen;
    private final Function<GetTooltipOnItem, List<Component>> getTooltipOnItem;
    private final Function<List<Object>, List<Object>> getTooltipArgsOfScreen;

    private final ResourceLocation tab;
    private final ResourceLocation textureLocation;
    private final String translationKey;
    private final float defaultConsumption;

    public CustomSkill(CustomSkillBuilder builder) {
        super(
            new SkillBuilder<SkillBuilder<?>> (null)
                .setCategory(builder.resolveCategory())
                .setCreativeTab(BuiltInRegistries.CREATIVE_MODE_TAB.get(builder.tab))
                .setActivateType(builder.activateType)
                .setResource(builder.resource)
                .setRegistryName(builder.id)
        );

        this.onInitiate = builder.onInitiate;
        this.onRemoved = builder.onRemoved;
        this.executeOnServer = builder.executeOnServer;
        this.executeOnClient = builder.executeOnClient;
        this.cancelOnServer = builder.cancelOnServer;
        this.cancelOnClient = builder.cancelOnClient;
        this.drawOnGui = builder.drawOnGui;
        this.shouldDraw = builder.shouldDraw;
        this.canEquip = builder.canEquip;
        this.canExecute = builder.canExecute;
        this.executableState = builder.executableState;
        this.setConsumption = builder.setConsumption;
        this.updateContainer = builder.updateContainer;
        this.cooldownRegenPerSecond = builder.cooldownRegenPerSecond;
        this.defaultMaxStackSize = builder.maxStackSize;
        this.defaultMaxDuration = builder.maxDuration;
        this.defaultConsumption = builder.consumption;
        this.maxStackSize = this.defaultMaxStackSize;
        this.maxDuration = this.defaultMaxDuration;
        this.consumption = this.defaultConsumption;
        this.shouldDeactivateAutomatically = builder.shouldDeactivateAutomatically;
        this.onScreen = builder.onScreen;
        this.getTooltipOnItem = builder.getTooltipOnItem;
        this.getTooltipArgsOfScreen = builder.getTooltipArgsOfScreen;

        this.textureLocation = builder.textureLocation;
        this.translationKey = builder.getBuilderTranslationKey();
        this.tab = builder.tab;
    }

    private String errorMessage(String callback) {
        return "Error while executing " + callback + " for skill: " + this.getRegistryName();
    }

    /// Skill parameters from a datapack go first, the values set in the script are used for what it leaves out.
    @Override
    public void loadDatapackParameters(CompoundTag parameters) {
        super.loadDatapackParameters(parameters);
        if (!parameters.contains("consumption")) this.consumption = this.defaultConsumption;
        if (!parameters.contains("max_duration")) this.maxDuration = this.defaultMaxDuration;
        if (!parameters.contains("max_stacks")) this.maxStackSize = this.defaultMaxStackSize;
    }

    @Override
    public String getTranslationKey() {
        return this.translationKey.isEmpty() ? super.getTranslationKey() : this.translationKey;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(this.getTranslationKey());
    }

    @Override
    public boolean shouldDraw(SkillContainer container) {
        if (shouldDraw != null) return CallbackUtils.safeGet(() -> shouldDraw.test(container), false, this.errorMessage("shouldDraw"));
        return this.category == SkillCategories.WEAPON_INNATE;
    }

    @Override
    public boolean canEquip(PlayerPatch<?> playerpatch) {
        return canEquip == null || CallbackUtils.safeGet(() -> canEquip.test(playerpatch), false, this.errorMessage("canEquip"));
    }

    @Override
    public boolean canExecute(SkillContainer container) {
        if (canExecute != null) return CallbackUtils.safeGet(() -> canExecute.test(container), false, this.errorMessage("canExecute"));
        return super.canExecute(container);
    }

    @Override
    public boolean isExecutableState(PlayerPatch<?> executor) {
        if (executableState != null) return CallbackUtils.safeGet(() -> executableState.test(executor), false, this.errorMessage("executableState"));
        return super.isExecutableState(executor);
    }


    @Override
    public void executeOnServer(SkillContainer container, CompoundTag arguments) {
        if (executeOnServer != null) CallbackUtils.biSafeCallback(executeOnServer, container, arguments, "Error while executing executeOnServer for skill: " + getRegistryName());
        super.executeOnServer(container, arguments);
    }

    @Override
    public void executeOnClient(SkillContainer container, CompoundTag arguments) {
        if (executeOnClient != null) CallbackUtils.biSafeCallback(executeOnClient, container, arguments, "Error while executing executeOnClient for skill: " + getRegistryName());
        super.executeOnClient(container, arguments);
    }

    @Override
    public void cancelOnServer(SkillContainer container, CompoundTag arguments) {
        if (cancelOnServer != null) CallbackUtils.biSafeCallback(cancelOnServer, container, arguments, "Error while executing cancelOnServer for skill: " + getRegistryName());
        super.cancelOnServer(container, arguments);
    }

    @Override
    public void cancelOnClient(SkillContainer container, CompoundTag arguments) {
        if (cancelOnClient != null) CallbackUtils.biSafeCallback(cancelOnClient, container, arguments, "Error while executing cancelOnClient for skill: " + getRegistryName());
        super.cancelOnClient(container, arguments);
    }

    @Override
    public void drawOnGui(BattleModeGui gui, SkillContainer container, GuiGraphics guiGraphics, float x, float y, float partialTick) {
        if (drawOnGui != null) {
            DrawOnGuiContext context = new DrawOnGuiContext(gui, container, guiGraphics, x, y);
            CallbackUtils.safeCallback(drawOnGui, context, this.errorMessage("drawOnGui"));
        } else if (this.category == SkillCategories.WEAPON_INNATE) {
            EpicFightSkills.SWEEPING_EDGE.get().drawOnGui(gui, container, guiGraphics, x, y, partialTick);
        } else {
            guiGraphics.blit(this.getSkillTexture(), (int)x, (int)y, 24, 24, 0.0F, 0.0F, 1, 1, 1, 1);
        }
    }

    @Override
    public void onRemoved(SkillContainer container) {
        if (onRemoved != null) CallbackUtils.safeCallback(onRemoved, container, "Error while executing onRemoved for skill: " + getRegistryName());
        super.onRemoved(container);
    }

    @Override
    public void onInitiate(SkillContainer container, EntityEventListener entityEventListener) {
        if (onInitiate != null) CallbackUtils.biSafeCallback(onInitiate, container, entityEventListener, "Error while executing onInitiate for skill: " + getRegistryName());
        super.onInitiate(container, entityEventListener);
    }

    @Override
    public void setConsumption(SkillContainer container, float value) {
        if (setConsumption != null) {
            CallbackUtils.biSafeCallback(setConsumption, container, value, "Error while executing consumption for skill: " + getRegistryName());
            return;
        }
        super.setConsumption(container, value);
    }

    @Override
    public void updateContainer(SkillContainer container) {
        if (updateContainer != null) CallbackUtils.safeCallback(updateContainer, container, "Error while executing updateContainer for skill: " + getRegistryName());
        super.updateContainer(container);
    }

    @Override
    public float getCooldownRegenPerSecond(PlayerPatch<?> executor) {
        if (cooldownRegenPerSecond != null) return CallbackUtils.safeGet(() -> cooldownRegenPerSecond.apply(executor).floatValue(), 1.0F, this.errorMessage("cooldownRegenPerSecond"));
        return super.getCooldownRegenPerSecond(executor);
    }

    @Override
    public boolean shouldDeactivateAutomatically(PlayerPatch<?> executor) {
        if (shouldDeactivateAutomatically != null) return CallbackUtils.safeGet(() -> shouldDeactivateAutomatically.test(executor), super.shouldDeactivateAutomatically(executor), this.errorMessage("shouldDeactivateAutomatically"));
        return super.shouldDeactivateAutomatically(executor);
    }

    @Override
    public void onScreen(LocalPlayerPatch localPlayerPatch, float resolutionX, float resolutionY) {
        if (onScreen != null) {
            OnScreenContext context = new OnScreenContext(localPlayerPatch, resolutionX, resolutionY);
            CallbackUtils.safeCallback(onScreen, context, "Error while executing onScreen for skill: " + getRegistryName());
        }
        super.onScreen(localPlayerPatch, resolutionX, resolutionY);
    }

    @Override
    public List<Component> getTooltipOnItem(ItemStack itemStack, CapabilityItem cap, PlayerPatch<?> playerPatch) {
        if (getTooltipOnItem != null) {
            GetTooltipOnItem context = new GetTooltipOnItem(itemStack, cap, playerPatch);
            List<?> lines = CallbackUtils.safeGet(() -> getTooltipOnItem.apply(context), List.of(), this.errorMessage("getTooltipOnItem"));
            return lines.stream().map(line -> line instanceof Component component ? component : Component.literal(String.valueOf(line))).collect(Collectors.toCollection(ArrayList::new));
        }

        List<Component> tooltip = super.getTooltipOnItem(itemStack, cap, playerPatch);

        if (this.category == SkillCategories.WEAPON_INNATE) {
            tooltip.add(Component.translatable(this.getTranslationKey()).withStyle(ChatFormatting.WHITE).append(Component.literal(String.format("[%.0f]", this.consumption)).withStyle(ChatFormatting.AQUA)));
            tooltip.add(Component.translatable(this.getTranslationKey() + ".tooltip").withStyle(ChatFormatting.DARK_GRAY));
        }

        return tooltip;
    }

    @Override
    public List<Object> getTooltipArgsOfScreen(List<Object> args) {
        if (getTooltipArgsOfScreen != null) {
            List<Object> result = CallbackUtils.safeGet(() -> getTooltipArgsOfScreen.apply(args), args, this.errorMessage("getTooltipArgsOfScreen"));
            return result.stream().map(arg -> arg instanceof Double number && number == Math.rint(number) ? (Object)number.longValue() : arg).collect(Collectors.toCollection(ArrayList::new));
        }
        return super.getTooltipArgsOfScreen(args);
    }

    @Override
    public ResourceLocation getSkillTexture() {
        return this.textureLocation == null ? super.getSkillTexture() : this.textureLocation;
    }

    @Override
    public CreativeModeTab getCreativeTab() {
        if (tab != null) {
            return BuiltInRegistries.CREATIVE_MODE_TAB.get(tab);
        }
        return EpicFightCreativeTabs.ITEMS.get();
    }

    @Info("""
            Creates a custom skill. The builder should set at least these:
            - category
            - activateType
            - resource
            - texture
            """)
    public static class CustomSkillBuilder extends BuilderBase<Skill> {
        public ResourceLocation tab;
        public SkillCategory category;
        public Skill.ActivateType activateType = Skill.ActivateType.ONE_SHOT;
        public Skill.Resource resource = Skill.Resource.NONE;

        private BiConsumer<SkillContainer, EntityEventListener> onInitiate;
        private Consumer<SkillContainer> onRemoved;
        private BiConsumer<SkillContainer, CompoundTag> executeOnServer;
        private BiConsumer<SkillContainer, CompoundTag> executeOnClient;
        private BiConsumer<SkillContainer, CompoundTag> cancelOnServer;
        private BiConsumer<SkillContainer, CompoundTag> cancelOnClient;
        private Consumer<DrawOnGuiContext> drawOnGui;
        private Predicate<SkillContainer> shouldDraw;
        private Predicate<PlayerPatch<?>> canEquip;
        private Predicate<SkillContainer> canExecute;
        private Predicate<PlayerPatch<?>> executableState;
        private BiConsumer<SkillContainer, Float> setConsumption;
        private Consumer<SkillContainer> updateContainer;
        private Function<PlayerPatch<?>, Number> cooldownRegenPerSecond;
        private String categoryName;
        private Component description;
        private float consumption;
        private int maxStackSize = 1;
        private int maxDuration = 0;
        private Predicate<PlayerPatch<?>> shouldDeactivateAutomatically;
        private Consumer<OnScreenContext> onScreen;
        private Function<GetTooltipOnItem, List<Component>> getTooltipOnItem;
        private Function<List<Object>, List<Object>> getTooltipArgsOfScreen;

        private ResourceLocation textureLocation;

        public CustomSkillBuilder(ResourceLocation id) {
            super(id);
        }

        @Info("""
                Sets the creative tab that the skill book for this skill will be in.
                Optional.
                The KubeJS tab is `'kubejs:kubejs'` and the Epic Fight tab is `epicfight:items`.
                """)
        public CustomSkillBuilder tab(ResourceLocation tab) {
            this.tab = tab;
            return this;
        }

        @Info("""
                Sets the category of the skill, like `dodge`, `guard`, `passive`, `mover`, `identity` or `weapon_innate`. Categories added by addons work too.
                Required. Uses `passive` when it's missing or doesn't exist.
                """)
        public CustomSkillBuilder category(String category) {
            this.categoryName = category;
            return this;
        }

        @HideFromJS
        public CustomSkillBuilder category(SkillCategories category) {
            this.category = category;
            return this;
        }

        private SkillCategory resolveCategory() {
            SkillCategory defaultCategory = this.category == null ? SkillCategories.PASSIVE : this.category;

            if (this.categoryName == null) {
                if (this.category == null) {
                    ConsoleJS.STARTUP.warn("Skill '" + this.id + "' has no category, using 'passive'. Add .category() with one of these: " + categoryNames());
                }

                return defaultCategory;
            }

            SkillCategory found = SkillCategory.ENUM_MANAGER.get(this.categoryName);

            if (found == null) {
                ConsoleJS.STARTUP.error("Skill '" + this.id + "' has an unknown category '" + this.categoryName + "'. Use one of these: " + categoryNames());
                return defaultCategory;
            }

            return found;
        }

        private static String categoryNames() {
            return SkillCategory.ENUM_MANAGER.universalValues().stream().map(value -> ParseUtil.toLowerCase(value.toString())).collect(Collectors.joining(", "));
        }

        @Info("""
                Sets the description shown in the skill book.
                This will be overridden by a lang file if it exists.
                """)
        public CustomSkillBuilder description(Component description) {
            this.description = description;
            return this;
        }

        @Info("""
                Sets how much of the resource the skill uses: stamina points, seconds of cooldown, or the charge a weapon skill needs.
                The `consumption` in a skill parameter datapack file goes first.
                """)
        public CustomSkillBuilder consumption(float consumption) {
            this.consumption = consumption;
            return this;
        }

        @Info("""
                Sets the activate type of the skill. Input a string of the type.
                """)
        public CustomSkillBuilder activateType(Skill.ActivateType activateType) {
            this.activateType = activateType;
            return this;
        }

        @Info("""
                Sets the resource type of the skill. Input a string of the type.
                """)
        public CustomSkillBuilder resource(Skill.Resource resource) {
            this.resource = resource;
            return this;
        }

        @Info("""
                Sets the texture of the skill. Input a string or resource location of the texture.
                Example: `minecraft:textures/block/stone.png`
                Uses `<namespace>:textures/gui/skills/<category>/<name>.png` when it's missing.
                """)
        public CustomSkillBuilder texture(ResourceLocation textureLocation) {
            this.textureLocation = textureLocation;
            return this;
        }

        @Info("""
                This is called when the skill is learned by the player.
                """)
        public CustomSkillBuilder onInitiate(BiConsumer<SkillContainer, EntityEventListener> consumer) {
            this.onInitiate = consumer;
            return this;
        }

        @Info("""
                This is called when the skill is removed from the player.
                """)
        public CustomSkillBuilder onRemoved(Consumer<SkillContainer> consumer) {
            this.onRemoved = consumer;
            return this;
        }

        @Info("""
                This is called when the skill is executed on the server. This is where you should put your skill logic.
                The second argument is the buffer that is sent from the client. It's used for data synchronization.
                """)
        public CustomSkillBuilder executeOnServer(BiConsumer<SkillContainer, CompoundTag> consumer) {
            this.executeOnServer = consumer;
            return this;
        }

        @Info("""
                This is called when the skill is executed on the client. Best to use this in sync with the server if it is a skill that moves the player.
                The second argument is the buffer that is sent from the server. It's used for data synchronization.
                """)
        public CustomSkillBuilder executeOnClient(BiConsumer<SkillContainer, CompoundTag> consumer) {
            this.executeOnClient = consumer;
            return this;
        }

        @Info("""
                Called when the skill is cancelled on the server.
                """)
        public CustomSkillBuilder cancelOnServer(BiConsumer<SkillContainer, CompoundTag> consumer) {
            this.cancelOnServer = consumer;
            return this;
        }

        @Info("""
                Called when the skill is cancelled on the client.
                """)
        public CustomSkillBuilder cancelOnClient(BiConsumer<SkillContainer, CompoundTag> consumer) {
            this.cancelOnClient = consumer;
            return this;
        }

        @Info("""
                Called when the cooldown or charge of the skill changes. Replaces the default behavior, so the skill no longer gains stacks by itself.
                """)
        public CustomSkillBuilder setConsumption(BiConsumer<SkillContainer, Float> consumer) {
            this.setConsumption = consumer;
            return this;
        }

        @Info("""
                Called each tick the skill is active.
                """)
        public CustomSkillBuilder updateContainer(Consumer<SkillContainer> consumer) {
            this.updateContainer = consumer;
            return this;
        }

        @Info("""
                Called when the cooldown regeneration is being calculated.
                """)
        public CustomSkillBuilder cooldownRegenPerSecond(Function<PlayerPatch<?>, Number> consumer) {
            this.cooldownRegenPerSecond = consumer;
            return this;
        }

        @Info("""
                Sets the max stack size of the skill. The `max_stacks` in a skill parameter datapack file goes first.
                """)
        public CustomSkillBuilder maxStackSize(int maxStackSize) {
            this.maxStackSize = maxStackSize;
            return this;
        }

        @Info("""
                Sets the max duration of the skill in ticks. The `max_duration` in a skill parameter datapack file goes first.
                """)
        public CustomSkillBuilder maxDuration(int maxDuration) {
            this.maxDuration = maxDuration;
            return this;
        }

        @Info("""
                Predicate on whether the skill should deactivate automatically or not.
                """)
        public CustomSkillBuilder shouldDeactivateAutomatically(Predicate<PlayerPatch<?>> predicate) {
            this.shouldDeactivateAutomatically = predicate;
            return this;
        }

        @Info("""
                Consumer that is called to draw the skill on the GUI. Replaces the default icon.
                """)
        public CustomSkillBuilder drawOnGui(Consumer<DrawOnGuiContext> consumer) {
            this.drawOnGui = consumer;
            return this;
        }

        @Info("""
                Predicate that is called to check if the skill should be drawn on the GUI. Only weapon innate skills are drawn by default.
                """)
        public CustomSkillBuilder shouldDraw(Predicate<SkillContainer> predicate) {
            this.shouldDraw = predicate;
            return this;
        }

        @Info("""
                Predicate that is called to check if the player can equip the skill, like `p => p.getPlayerSkills().isEquipping('epicfight:guard')`.
                The skill is removed again when a change of another skill makes it return false.
                """)
        public CustomSkillBuilder canEquip(Predicate<PlayerPatch<?>> predicate) {
            this.canEquip = predicate;
            return this;
        }

        @Info("""
                Predicate that is called to check if the skill can be executed.
                """)
        public CustomSkillBuilder canExecute(Predicate<SkillContainer> predicate) {
            this.canExecute = predicate;
            return this;
        }

        @Info("""
                Predicate that is called to check if the skill is in executable state.
                """)
        public CustomSkillBuilder executableState(Predicate<PlayerPatch<?>> predicate) {
            this.executableState = predicate;
            return this;
        }

        @Info("""
                Consumer that is called when the skill is added from the skill HUD.
                """)
        public CustomSkillBuilder onScreen(Consumer<OnScreenContext> consumer) {
            this.onScreen = consumer;
            return this;
        }

        @Info("""
                Sets the tooltip of the skill on the item that has this skill as an innate.
                """)
        public CustomSkillBuilder getTooltipOnItem(Function<GetTooltipOnItem, List<Component>> function) {
            this.getTooltipOnItem = function;
            return this;
        }

        @Info("""
                Sets the parameters of the description of the skill on the skill book GUI.
                """)
        public CustomSkillBuilder getTooltipArgsOfScreen(Function<List<Object>, List<Object>> function) {
            this.getTooltipArgsOfScreen = function;
            return this;
        }

        @Override
        public void generateLang(LangKubeEvent lang) {
            super.generateLang(lang);
            lang.add(this.id.getNamespace(), this.getBuilderTranslationKey() + ".tooltip", this.description == null ? " " : this.description.getString());
        }

        @Override
        public Skill createObject() {
            return new CustomSkill(this);
        }
    }
}
