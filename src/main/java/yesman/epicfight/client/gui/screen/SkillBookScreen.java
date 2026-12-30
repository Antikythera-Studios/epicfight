package yesman.epicfight.client.gui.screen;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import org.jetbrains.annotations.NotNull;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.registry.RegisterAttributeIconEvent;
import yesman.epicfight.api.client.event.types.registry.RegisterWeaponCategoryIconEvent;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.EpicFight;
import yesman.epicfight.network.EpicFightNetworkManager;
import yesman.epicfight.network.client.CPChangeSkill;
import yesman.epicfight.registry.entries.EpicFightAttributes;
import yesman.epicfight.registry.entries.EpicFightItems;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillCategories;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.item.CapabilityItem.WeaponCategories;
import yesman.epicfight.world.capabilities.item.WeaponCategory;
import yesman.epicfight.world.item.SkillBookItem;

import javax.annotation.Nullable;
import java.util.*;

import static yesman.epicfight.generated.LangKeys.*;

public class SkillBookScreen extends Screen {
    private static final Map<WeaponCategory, ItemStack> WEAPON_CATEGORY_ICONS = new HashMap<> ();
    private static final Map<Holder<Attribute>, TextureInfo> ATTRIBUTE_ICONS = new HashMap<> ();
    private static final Identifier SKILLBOOK_BACKGROUND = EpicFight.identifier("textures/gui/screen/skillbook.png");

    public static final TextureInfo HEALTH_TEXTURE_INFO = new TextureInfo(SKILLBOOK_BACKGROUND, 22, 205, 10, 10);
    public static final TextureInfo STAMINA_TEXTURE_INFO = new TextureInfo(SKILLBOOK_BACKGROUND, 32, 205, 10, 10);
    public static final TextureInfo COOLDOWN_TEXTURE_INFO = new TextureInfo(SKILLBOOK_BACKGROUND, 42, 205, 10, 10);

    private static void registerIconItems() {
        WEAPON_CATEGORY_ICONS.put(WeaponCategories.NOT_WEAPON, new ItemStack(Items.AIR));
        WEAPON_CATEGORY_ICONS.put(WeaponCategories.AXE, new ItemStack(Items.IRON_AXE));
        WEAPON_CATEGORY_ICONS.put(WeaponCategories.FIST, new ItemStack(EpicFightItems.GLOVE.get()));
        WEAPON_CATEGORY_ICONS.put(WeaponCategories.GREATSWORD, new ItemStack(EpicFightItems.IRON_GREATSWORD.get()));
        WEAPON_CATEGORY_ICONS.put(WeaponCategories.HOE, new ItemStack(Items.IRON_HOE));
        WEAPON_CATEGORY_ICONS.put(WeaponCategories.PICKAXE, new ItemStack(Items.IRON_PICKAXE));
        WEAPON_CATEGORY_ICONS.put(WeaponCategories.SHOVEL, new ItemStack(Items.IRON_SHOVEL));
        WEAPON_CATEGORY_ICONS.put(WeaponCategories.SWORD, new ItemStack(Items.IRON_SWORD));
        WEAPON_CATEGORY_ICONS.put(WeaponCategories.UCHIGATANA, new ItemStack(EpicFightItems.UCHIGATANA.get()));
        WEAPON_CATEGORY_ICONS.put(WeaponCategories.SPEAR, new ItemStack(EpicFightItems.IRON_SPEAR.get()));
        WEAPON_CATEGORY_ICONS.put(WeaponCategories.TACHI, new ItemStack(EpicFightItems.IRON_TACHI.get()));
        WEAPON_CATEGORY_ICONS.put(WeaponCategories.TRIDENT, new ItemStack(Items.TRIDENT));
        WEAPON_CATEGORY_ICONS.put(WeaponCategories.LONGSWORD, new ItemStack(EpicFightItems.IRON_LONGSWORD.get()));
        WEAPON_CATEGORY_ICONS.put(WeaponCategories.DAGGER, new ItemStack(EpicFightItems.IRON_DAGGER.get()));
        WEAPON_CATEGORY_ICONS.put(WeaponCategories.SHIELD, new ItemStack(Items.SHIELD));
        WEAPON_CATEGORY_ICONS.put(WeaponCategories.BOW, new ItemStack(Items.BOW));

        ATTRIBUTE_ICONS.put(Attributes.MAX_HEALTH, new TextureInfo(SKILLBOOK_BACKGROUND, 22, 195, 10, 10));
        ATTRIBUTE_ICONS.put(EpicFightAttributes.MAX_STAMINA.asHolder(), new TextureInfo(SKILLBOOK_BACKGROUND, 42, 195, 10, 10));
        ATTRIBUTE_ICONS.put(Attributes.ATTACK_DAMAGE, new TextureInfo(SKILLBOOK_BACKGROUND, 52, 195, 10, 10));
        ATTRIBUTE_ICONS.put(EpicFightAttributes.STAMINA_REGEN.asHolder(), new TextureInfo(SKILLBOOK_BACKGROUND, 62, 195, 10, 10));
        ATTRIBUTE_ICONS.put(Attributes.ATTACK_SPEED, new TextureInfo(SKILLBOOK_BACKGROUND, 72, 195, 10, 10));

        RegisterWeaponCategoryIconEvent weaponCategoryIconRegisterEvent = new RegisterWeaponCategoryIconEvent(WEAPON_CATEGORY_ICONS);
        EpicFightClientEventHooks.Registry.WEAPON_CATEGORY_ICON.post(weaponCategoryIconRegisterEvent);

        RegisterAttributeIconEvent attributeIconRegisterEvent = new RegisterAttributeIconEvent(ATTRIBUTE_ICONS);
        EpicFightClientEventHooks.Registry.ATTRIBUTE_ICON.post(attributeIconRegisterEvent);
    }

    protected final Player opener;
    protected final LocalPlayerPatch playerpatch;
    @NotNull
    protected final Skill skill;
    protected final Screen parentScreen;
    protected final SkillTooltipList skillTooltipList;
    protected final AvailableItemsList availableWeaponCategoryList;
    protected final AttributeIconList consumptionList;
    protected final AttributeIconList providingAttributesList;
    protected final InteractionHand hand;
    private float bookScale = 1.0F;
    private int bookWidth;
    private int bookHeight;
    private Button learnButton;

    public Button getLearnButton() {
        return learnButton;
    }

    /// Avoid using this constructor, check the existance of skill component because [#skill] is @NotNull
    @Deprecated
    public SkillBookScreen(Player opener, ItemStack stack, @Nullable InteractionHand hand) {
        this(opener, SkillBookItem.getContainSkill(stack).orElseThrow().value(), hand, null);
    }

    public SkillBookScreen(Player opener, @NotNull Skill skill, @Nullable InteractionHand hand, @Nullable Screen parentScreen) {
        super(Component.empty());
        if (WEAPON_CATEGORY_ICONS.isEmpty()) registerIconItems();

        this.opener = opener;
        this.playerpatch = EpicFightCapabilities.getEntityPatch(this.opener, LocalPlayerPatch.class);
        this.skill = skill;
        this.hand = hand;
        this.parentScreen = parentScreen;
        this.skillTooltipList = new SkillTooltipList(Minecraft.getInstance(), 0, 0, 0, Minecraft.getInstance().font.lineHeight);
        this.availableWeaponCategoryList = new AvailableItemsList(0, 0);
        this.consumptionList = new AttributeIconList(Minecraft.getInstance(), 0, 0, 100, 16);
        this.providingAttributesList = new AttributeIconList(Minecraft.getInstance(), 0, 0, 100, 16);

        List<FormattedCharSequence> list = Minecraft.getInstance().font.split(Component.translatable(this.skill.getTranslationKey() + ".tooltip", this.skill.getTooltipArgsOfScreen(new ArrayList<>()).toArray(new Object[0])), 148);
        list.forEach(this.skillTooltipList::add);

        if (this.skill.getAvailableWeaponCategories() != null) {
            this.skill.getAvailableWeaponCategories().forEach(this.availableWeaponCategoryList::addWeaponCategory);
        }

        if (!this.skill.getCustomConsumptionTooltips(this.consumptionList)) {
            this.consumptionList.resetEntries();

            switch (this.skill.getResourceType()) {
                case WEAPON_CHARGE -> {

                }
                case COOLDOWN -> {
                    this.consumptionList.add(
                        Component.translatable(ATTRIBUTE_NAME_COOLDOWN_CONSUME_TOOLTIP),
                        Component.translatable(
                            ATTRIBUTE_NAME_COOLDOWN_CONSUME,
                            String.format("%.1f", this.skill.getConsumption())
                        ),
                        COOLDOWN_TEXTURE_INFO
                    );
                }
                case STAMINA -> {
                    this.consumptionList.add(
                        Component.translatable(ATTRIBUTE_NAME_STAMINA_CONSUME_TOOLTIP),
                        Component.translatable(
                            ATTRIBUTE_NAME_STAMINA_CONSUME,
                            String.format("%.1f", this.skill.getConsumption())
                        ),
                        STAMINA_TEXTURE_INFO
                    );
                }
                case HEALTH -> {
                    this.consumptionList.add(
                        Component.translatable(ATTRIBUTE_NAME_HEALTH_CONSUME_TOOLTIP),
                        Component.translatable(ATTRIBUTE_NAME_HEALTH_CONSUME),
                        HEALTH_TEXTURE_INFO
                    );
                }
                default -> {
                }
            }
        }

        this.skill.getModfierEntry().forEach((entry) -> {
            this.providingAttributesList.add(entry.getKey(), entry.getValue(), ATTRIBUTE_ICONS.get(entry.getKey()));
        });
    }

    @Override
    protected void init() {
        Optional<SkillContainer> skillContainer = this.playerpatch != null ? this.playerpatch.getSkillContainerFor(this.skill) : Optional.empty();
        Optional<SkillContainer> priorSkillContainer = this.playerpatch != null ? this.playerpatch.getSkillContainerFor(this.skill.getPriorSkill()) : Optional.empty();

        boolean isUsing = skillContainer.isPresent();
        boolean meetsCondition = this.skill.getPriorSkill() == null || priorSkillContainer.isPresent();
        Component tooltip = CommonComponents.EMPTY;

        if (!isUsing) {
            if (meetsCondition) {
                tooltip = Component.translatable(GUI_MESSAGE_SKILL_BOOK_REPLACE, Component.translatable(this.skill.getTranslationKey()).getString());
            } else {
                tooltip = Component.translatable(GUI_MESSAGE_SKILL_BOOK_MUST_LEARN, Component.translatable(this.skill.getPriorSkill().getTranslationKey()).getString());
            }
        }

        Window window = this.minecraft.getWindow();
        float preferredScale = window.getGuiScale() > 1 && this.height < 270
            ? (window.getGuiScale() - 1.0F) / window.getGuiScale() : 1.0F;
        this.bookScale = Math.min(preferredScale, Math.min(this.width / 384.0F, this.height / 279.0F));
        this.bookScale = Math.max(this.bookScale, 1.0F / 384.0F);
        this.bookWidth = Math.round(this.width / this.bookScale);
        this.bookHeight = Math.round(this.height / this.bookScale);

        String buttonMessage;

        if (isUsing) {
            buttonMessage = GUI_WIDGET_SKILL_BOOK_APPLIED;
        } else if (meetsCondition) {
            buttonMessage = GUI_WIDGET_SKILL_BOOK_LEARN;
        } else {
            buttonMessage = GUI_WIDGET_SKILL_BOOK_UNUSABLE;
        }

        Button.Builder buttonBuilder =
            Button.builder(
                Component.translatable(buttonMessage),
                button -> {
                    Set<SkillContainer> skillContainers = this.playerpatch.getPlayerSkills().getSkillContainersFor(this.skill.getCategory());

                    if (skillContainers.size() == 1) {
                        this.acquireSkillTo(skillContainers.iterator().next());
                    } else {
                        SlotSelectScreen slotSelectScreen = new SlotSelectScreen(skillContainers, this);
                        this.minecraft.gui.setScreen(slotSelectScreen);
                    }
                }
            )
            .bounds(this.bookWidth / 2 + 54, this.bookHeight / 2 + 90, 67, 21);

        this.learnButton = new LearnButton(buttonBuilder);
        this.learnButton.setTooltip(Tooltip.create(tooltip, null));

        if (isUsing || !meetsCondition || this.playerpatch == null) {
            this.learnButton.active = false;
        }

        if (this.hand == null) {
            this.learnButton.setVisible(false);
        }

        this.availableWeaponCategoryList.setX(this.bookWidth / 2 + 21);
        this.availableWeaponCategoryList.setY(this.bookHeight / 2 + 50);

        this.skillTooltipList.updateSizeAndPosition(210, (this.bookHeight + (this.availableWeaponCategoryList.availableCategories.isEmpty() ? 150 : 80)) / 2 - (this.bookHeight / 2 - 100), this.bookWidth / 2 - 40, this.bookHeight / 2 - 100);

        int consumptionEndPos = this.bookHeight / 2 + 20 + (20 * Math.min(2, this.consumptionList.children().size()));

        this.consumptionList.updateSizeAndPosition(140, consumptionEndPos - this.bookHeight / 2 + 20, this.bookWidth / 2 - 160, this.bookHeight / 2 + 20);

        this.providingAttributesList.updateSizeAndPosition(140, 60, this.bookWidth / 2 - 160, consumptionEndPos);

        this.addRenderableWidget(learnButton);
        this.addRenderableWidget(this.skillTooltipList);
        this.addRenderableWidget(this.availableWeaponCategoryList);

        if (!this.consumptionList.children().isEmpty()) {
            this.addRenderableWidget(this.consumptionList);
        }

        if (!this.providingAttributesList.children().isEmpty()) {
            this.addRenderableWidget(this.providingAttributesList);
        }
    }

    protected void acquireSkillTo(SkillContainer skillContainer) {
        skillContainer.setSkill(this.skill);
        this.minecraft.gui.setScreen(null);
        this.playerpatch.getPlayerSkills().addLearnedSkill(this.skill);
        int i = this.hand == InteractionHand.MAIN_HAND ? this.opener.getInventory().getSelectedSlot() : 40;
        EpicFightNetworkManager.sendToServer(new CPChangeSkill(skillContainer.getSlot(), this.skill.holder(), i));
    }

    protected boolean consumesItem() {
        return true;
    }

    @Override
    public void onClose() {
        if (this.parentScreen != null) {
            this.minecraft.gui.setScreen(this.parentScreen);
        } else {
            super.onClose();
        }
    }

    private MouseButtonEvent bookMouse(MouseButtonEvent event) {
        return new MouseButtonEvent(event.x() / this.bookScale, event.y() / this.bookScale, event.buttonInfo());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return super.mouseClicked(this.bookMouse(event), doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return super.mouseReleased(this.bookMouse(event));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return super.mouseDragged(this.bookMouse(event), dx / this.bookScale, dy / this.bookScale);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double xScroll, double yScroll) {
        return super.mouseScrolled(mouseX / this.bookScale, mouseY / this.bookScale, xScroll, yScroll);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        this.extractBook(graphics, mouseX, mouseY, partialTick);
    }

    void extractBook(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        var pose = graphics.pose();
        pose.pushMatrix();
        try {
            pose.scale(this.bookScale);
            // Widget extraction now takes its pointer directly from the graphics context.
            var pointer = (yesman.epicfight.mixin.client.GuiGraphicsExtractorAccessor) graphics;
            int oldX = pointer.epicfight$rawMouseX(), oldY = pointer.epicfight$rawMouseY();
            int x = (int) Math.floor(mouseX / this.bookScale);
            int y = (int) Math.floor(mouseY / this.bookScale);
            try {
                pointer.epicfight$setMouseX(x);
                pointer.epicfight$setMouseY(y);
                this.renderBookContents(graphics, x, y, partialTick);
            } finally {
                pointer.epicfight$setMouseX(oldX);
                pointer.epicfight$setMouseY(oldY);
            }
        } finally {
            pose.popMatrix();
        }
    }

    private void renderBookContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        int posX = (this.bookWidth - 284) / 2;
        int posY = (this.bookHeight - 165) / 2;

        guiGraphics.blit(GuiPipeline.TEXTURED, SKILLBOOK_BACKGROUND,
            this.bookWidth / 2 - 192, this.bookHeight / 2 - 140, 0, 0, 384, 279, 256, 186, 256, 256);

        int iconStartX = 106;
        int iconStartY = 211;

        if (this.skill.getCategory() == SkillCategories.DODGE) {
            iconStartX += 9;
        } else if (this.skill.getCategory() == SkillCategories.GUARD) {
            iconStartX += 18;
        } else if (this.skill.getCategory() == SkillCategories.IDENTITY) {
            iconStartX += 27;
        } else if (this.skill.getCategory() == SkillCategories.MOVER) {
            iconStartX += 36;
        } else if (this.skill.getCategory() == SkillCategories.PASSIVE) {
            iconStartX += 45;
        }

        int iconY = this.bookHeight / 2 - 73;
        guiGraphics.blit(GuiPipeline.TEXTURED, SKILLBOOK_BACKGROUND,
            this.bookWidth / 2 - 160, iconY, iconStartX, iconStartY, 12, 12, 9, 9, 256, 256);

        var pose = guiGraphics.pose();
        pose.pushMatrix();
        try {
            pose.translate(this.bookWidth / 2 - 16, iconY);
            pose.scale(-1.0F, 1.0F);
            guiGraphics.blit(GuiPipeline.TEXTURED, SKILLBOOK_BACKGROUND,
                0, 0, iconStartX, iconStartY, 12, 12, 9, 9, 256, 256);
        } finally {
            pose.popMatrix();
        }

        guiGraphics.blit(GuiPipeline.TEXTURED, this.skill.getSkillTexture(),
            this.bookWidth / 2 - 122, this.bookHeight / 2 - 99, 0, 0, 68, 68, 128, 128, 128, 128);

        String translationName = this.skill.getTranslationKey();
        String skillName = Component.translatable(translationName).getString();
        int width = this.font.width(skillName);
        guiGraphics.text(this.font, skillName, posX + 56 - width / 2, posY + 75, 0xFF000000, false);

        String skillCategory = String.format("(%s)", this.skill.getCategory().getTranslationKey().getString());
        width = this.font.width(skillCategory);

        guiGraphics.text(this.font, skillCategory, posX + 56 - width / 2, posY + 90, 0xFF000000, false);

        for (Renderable renderable : this.renderables) {
            renderable.extractRenderState(guiGraphics);
        }
    }

    protected class SkillTooltipList extends ObjectSelectionList<SkillTooltipList.TooltipLine> {
        public SkillTooltipList(Minecraft minecraft, int width, int height, int y, int itemHeight) {
            super(minecraft, width, height, y, itemHeight);

        }

        @Override
        protected void enableScissor(GuiGraphicsExtractor graphics) {
            // The book uses a scaled coordinate space. Clip after applying its pose.
            graphics.enableScissor(getX(), getY(), getRight(), getBottom());
        }

        @Override
        protected void extractListBackground(@NotNull GuiGraphicsExtractor guiGraphics) {
        }

        @Override
        protected void extractListSeparators(@NotNull GuiGraphicsExtractor guiGraphics) {
        }

        public void add(FormattedCharSequence tooltip) {
            this.addEntry(new TooltipLine(tooltip));
        }

        @Override
        protected int scrollBarX() {
            return this.getRight() - 6;
        }

        private class TooltipLine extends ObjectSelectionList.Entry<SkillTooltipList.TooltipLine> {
            private final FormattedCharSequence tooltip;

            private TooltipLine(FormattedCharSequence string) {
                this.tooltip = string;
            }

            @Override
            public void extractContent(GuiGraphicsExtractor guiGraphics, boolean isMouseOver) {
                int mouseX = guiGraphics.mouseX(), mouseY = guiGraphics.mouseY();
                float partialTicks = guiGraphics.partialTicks();
                guiGraphics.text(SkillBookScreen.this.font, this.tooltip, this.getX() + 59, this.getY(), 0xFF000000, false);
            }

            @Override
            public @NotNull Component getNarration() {
                return Component.empty();
            }
        }
    }

    protected class AvailableItemsList extends AbstractWidget {
        private static final float ICON_LENGTH = 21.25F;
        private final List<WeaponCategory> availableCategories = new ArrayList<>();
        private int startIdx;
        private int size;

        private AvailableItemsList(int x, int y) {
            super(x, y, 0, 0, Component.translatable(GUI_MESSAGE_SKILL_BOOK_AVAILABLE_WEAPON_TYPES));

            this.width = 0;
            this.height = 28;
        }

        public void addWeaponCategory(WeaponCategory weaopnCategory) {
            this.availableCategories.add(weaopnCategory);
            this.width += (int)ICON_LENGTH;
            this.size++;
        }

        @Override
        protected void extractWidgetRenderState(@NotNull GuiGraphicsExtractor guiGraphics) {
            int mouseX = guiGraphics.mouseX(), mouseY = guiGraphics.mouseY();
            float partialTicks = guiGraphics.partialTicks();
            if (this.availableCategories.isEmpty()) {
                return;
            }

            float x = this.getX() + 3;
            int y = this.getY() + 13;
            boolean updatedTooltip = false;

            guiGraphics.blit(GuiPipeline.TEXTURED, SKILLBOOK_BACKGROUND, SkillBookScreen.this.bookWidth / 2 + 20, SkillBookScreen.this.bookHeight / 2 + 60, 0, 223, 130, 22, 104, 17, 256, 256);

            int displayedCount = 0;

            for (int i = this.startIdx; i < this.size; i++) {
                if (displayedCount > 5) {
                    break;
                }

                WeaponCategory category = this.availableCategories.get(i);

                if (WEAPON_CATEGORY_ICONS.containsKey(category)) {
                    guiGraphics.item(WEAPON_CATEGORY_ICONS.get(category), (int)x, y);
                }

                if (mouseX >= x && mouseX <= x + ICON_LENGTH && mouseY >= y && mouseY <= y + ICON_LENGTH) {
                    this.setTooltip(Tooltip.create(category.getTranslatable()));
                    updatedTooltip = true;
                }

                x += ICON_LENGTH;
                displayedCount++;
            }

            if (!updatedTooltip) {
                this.setTooltip(null);
            }

            if (this.size > 6) {
                int x1 = SkillBookScreen.this.bookWidth / 2 + 20;
                int y1 = SkillBookScreen.this.bookHeight / 2 + 83;
                int scrollSize = (int)(130 * (6.0D / this.size));
                int scrollStart = this.startIdx * (130 - scrollSize) / (this.size - 6) + 1;

                guiGraphics.fill(x1, y1, x1 + 130, y1 + 4, 0xFFE3D6B6);
                guiGraphics.fill(x1 + scrollStart, y1 + 1, x1 + scrollStart + scrollSize - 2, y1 + 3, 0xFFC2B79C);
            }

            guiGraphics.text(SkillBookScreen.this.font, this.getMessage(), this.getX(), this.getY(), 0xFF000000, false);
        }

        @Override
        protected void extractTooltipForNextRenderPass(GuiGraphicsExtractor graphics) {
            int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
            super.extractTooltipForNextRenderPass(graphics);
        }

        @Override
        public boolean mouseScrolled(double x, double y, double xScroll, double yScroll) {
            if (this.isMouseOver(x, y) && this.size > 6) {
                this.startIdx = Math.clamp((int)(this.startIdx - yScroll), 0, this.size - 6);
                return true;
            }

            return false;
        }

        @Override
        protected void updateWidgetNarration(@NotNull NarrationElementOutput narrationElementOutput) {
        }
    }

    public class AttributeIconList extends ContainerObjectSelectionList<AttributeIconList.ProvidingAttributeEntry> {
        private void resetEntries() { this.clearEntries(); }

        public AttributeIconList(Minecraft minecraft, int width, int height, int y, int itemHeight) {
            super(minecraft, width, height, y, itemHeight);

        }

        @Override
        protected void enableScissor(GuiGraphicsExtractor graphics) {
            // The book uses a scaled coordinate space. Clip after applying its pose.
            graphics.enableScissor(getX(), getY(), getRight(), getBottom());
        }

        @Override
        protected void extractListBackground(@NotNull GuiGraphicsExtractor guiGraphics) {
        }

        @Override
        protected void extractListSeparators(@NotNull GuiGraphicsExtractor guiGraphics) {
        }

        public void add(Holder<Attribute> attribute, AttributeModifier ability, TextureInfo textureInfo) {
            this.addEntry(new ProvidingAttributeEntry(attribute, ability, textureInfo));
        }

        public void add(Component tooltip, Component descriptor, TextureInfo textureInfo) {
            this.addEntry(new ProvidingAttributeEntry(tooltip, descriptor, textureInfo));
        }

        @Override
        protected int scrollBarX() {
            return this.getRight() - 6;
        }

        @Override
        public int getRowLeft() {
            return this.getX() + 2;
        }

        private class ProvidingAttributeEntry extends ContainerObjectSelectionList.Entry<AttributeIconList.ProvidingAttributeEntry> {
            private final List<AbstractWidget> icons = new ArrayList<>();

            private ProvidingAttributeEntry(Holder<Attribute> attribute, AttributeModifier ability, TextureInfo textureInfo) {
                String amountString = "";
                String operator = "+";
                double amount = ability.amount();

                if (amount < 0) {
                    operator = "-";
                    amount = Math.abs(amount);
                }

                switch (ability.operation()) {
                case ADD_VALUE -> amountString = ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(amount);
                case ADD_MULTIPLIED_BASE, ADD_MULTIPLIED_TOTAL -> amountString = ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(amount * 100.0D) + "%";
                }

                this.icons.add(new AttributeIcon(0, 0, 12, 12, attribute, textureInfo));

                var label = Component.literal(operator + amountString + " ")
                    .append(Component.translatable(attribute.value().getDescriptionId()));
                this.icons.add(new BookLabel(label));
            }

            private ProvidingAttributeEntry(Component customTooltip, Component customDescription, TextureInfo textureInfo) {
                this.icons.add(new AttributeIcon(0, 0, 12, 12, customTooltip, textureInfo));

                this.icons.add(new BookLabel(customDescription));
            }

            @Override
            public void extractContent(@NotNull GuiGraphicsExtractor guiGraphics, boolean isMouseOver) {
                int mouseX = guiGraphics.mouseX(), mouseY = guiGraphics.mouseY();
                float partialTicks = guiGraphics.partialTicks();
                int widgetLeft = this.getX();

                for (AbstractWidget widget : this.icons) {
                    widget.setPosition(widgetLeft, this.getY());
                    widget.extractRenderState(guiGraphics);

                    widgetLeft += widget.getWidth() + 4;
                }
            }

            @Override
            public @NotNull List<? extends GuiEventListener> children() {
                return this.icons;
            }

            @Override
            public @NotNull List<? extends NarratableEntry> narratables() {
                return this.icons;
            }
        }
    }

    private final class BookLabel extends AbstractWidget {
        private BookLabel(Component label) {
            super(0, 0, 140, 15, label);
            this.active = false;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
            float partialTick = graphics.partialTicks();
            String label = font.plainSubstrByWidth(this.getMessage().getString(), this.getWidth());
            graphics.text(font, label, this.getX(), this.getY() + (this.height - font.lineHeight) / 2,
                0xFF000000, false);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {}
    }

    private class AttributeIcon extends AbstractWidget {
        private final TextureInfo textureInfo;

        public AttributeIcon(int x, int y, int width, int height, Holder<Attribute> attribute, TextureInfo textureInfo) {
            super(x, y, width, height, Component.translatable(attribute.value().getDescriptionId() + ".skillbook_tooltip"));
            this.textureInfo = textureInfo;
        }

        public AttributeIcon(int x, int y, int width, int height, Component customTooltip, TextureInfo textureInfo) {
            super(x, y, width, height, customTooltip);
            this.textureInfo = textureInfo;
        }

        @Override
        protected void extractWidgetRenderState(@NotNull GuiGraphicsExtractor guiGraphics) {
            int mouseX = guiGraphics.mouseX(), mouseY = guiGraphics.mouseY();
            float partialTicks = guiGraphics.partialTicks();
            if (this.textureInfo != null) {
                guiGraphics.blit(GuiPipeline.TEXTURED, this.textureInfo.resourceLocation, this.getX(), this.getY(), this.textureInfo.u, this.textureInfo.v, this.getWidth(), this.getHeight(), this.textureInfo.width, this.textureInfo.height, 256, 256);
            }


        }

        @Override
        protected void extractTooltipForNextRenderPass(GuiGraphicsExtractor graphics) {
            int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
            int screenX = Math.round(mouseX * bookScale);
            int screenY = Math.round(mouseY * bookScale);
            if (this.getRectangle().containsPoint(mouseX, mouseY) && graphics.containsPointInScissor(screenX, screenY)) {
                graphics.setTooltipForNextFrame(this.getMessage(), screenX, screenY);
            }
        }

        @Override
        protected void updateWidgetNarration(@NotNull NarrationElementOutput narrationElementOutput) {
        }
    }

    public record TextureInfo(Identifier resourceLocation, int u, int v, int width, int height) {
    }

    private class LearnButton extends Button {
        protected static final WidgetSprites SPRITES = new WidgetSprites(
            EpicFight.identifier("widget/skillbook_button"),
            EpicFight.identifier("widget/skillbook_button_disabled"),
            EpicFight.identifier("widget/skillbook_button_highlighted")
        );

        protected LearnButton(Builder builder) {
            super(builder.x, builder.y, builder.width, builder.height, builder.message, builder.onPress, Button.DEFAULT_NARRATION);
        }

        @Override
        protected void extractTooltipForNextRenderPass(GuiGraphicsExtractor graphics) {
            int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
            super.extractTooltipForNextRenderPass(graphics);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
            float partialTick = graphics.partialTicks();
            int opacity = Mth.ceil(this.alpha * 255.0F) << 24;
            graphics.blitSprite(GuiPipeline.TEXTURED, SPRITES.get(this.active, this.isHighlighted()),
                this.getX(), this.getY(), this.getWidth(), this.getHeight(), opacity | 0xFFFFFF);
            var font = Minecraft.getInstance().font;
            graphics.centeredText(font, this.getMessage(), this.getX() + this.getWidth() / 2,
                this.getY() + (this.getHeight() - font.lineHeight) / 2, opacity | (this.active ? 0xFFFFFF : 0xA0A0A0));
        }
    }
}
