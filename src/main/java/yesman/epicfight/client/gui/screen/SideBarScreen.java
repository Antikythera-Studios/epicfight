package yesman.epicfight.client.gui.screen;

import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.client.ClientEngine;
import yesman.epicfight.client.gui.datapack.screen.DatapackEditScreen;
import yesman.epicfight.client.gui.screen.config.EpicFightSettingScreen;
import yesman.epicfight.client.gui.widgets.common.AnchoredWidget;
import yesman.epicfight.client.gui.widgets.common.PressableWidget;
import yesman.epicfight.client.online.EpicFightServerConnectionHelper;
import yesman.epicfight.main.AuthenticationHelper;
import yesman.epicfight.main.EpicFightMod;
import yesman.epicfight.main.EpicFightSharedConstants;

import java.util.List;
import java.util.function.Supplier;

import static yesman.epicfight.generated.LangKeys.*;

public class SideBarScreen extends Screen {
    /// Screens opened from here go back to the settings when they are closed
    public static List<SideNavigationBarEntry> createConfigScreenSideNavBar(Screen settingScreen) {
        return List.of(
            new SideNavigationBarEntry(GUI_TITLE_SETTINGS, EpicFightSettingScreen.class, () -> settingScreen, null),
            new SideNavigationBarEntry(GUI_TITLE_DATAPACK_EDITOR, DatapackEditScreen.class, () -> new DatapackEditScreen(settingScreen), null),
            new SideNavigationBarEntry(GUI_TITLE_COSMETICS, null, () -> ClientEngine.getInstance().getAuthHelper().getAvatarEditorScreen(settingScreen), cosmeticsLockReason())
        );
    }

    @Nullable
    private static Component cosmeticsLockReason() {
        if (EpicFightSharedConstants.IS_DEV_ENV) return Component.translatable(GUI_TOOLTIP_DEV_ENVIRONMENT);
        if (!EpicFightServerConnectionHelper.supported()) return Component.translatable(GUI_TOOLTIP_COMMUNICATION_MODULE_ERROR);
        if (ClientEngine.getInstance().getAuthHelper().status() == AuthenticationHelper.Status.OFFLINE_MODE) return Component.translatable(GUI_TOOLTIP_OFFLINE_MODE);
        if (Minecraft.getInstance().level != null) return Component.translatable(GUI_TOOLTIP_COSMETICS_LEAVE_WORLD);
        return null;
    }

    private final SwitchableScreenList switchableScreenList;
    private final CloseButton closeButton;
    private Screen backgroundScreen;

    public SideBarScreen(Screen backgroundScreen, List<SideNavigationBarEntry> entries, int sideBarWidth) {
        super(Component.empty());

        this.switchableScreenList = new SwitchableScreenList(backgroundScreen.getMinecraft(), sideBarWidth);
        entries.forEach(this.switchableScreenList::addScreenEntry);

        this.backgroundScreen = backgroundScreen;
        this.closeButton = new CloseButton(sideBarWidth);
    }

    @Override
    protected void init() {
        this.addRenderableWidget(this.switchableScreenList);
        this.addRenderableWidget(this.closeButton);
        this.repositionElements();

        SwitchableScreenList.SideNavigationBarEntry entryToFocus = null;

        for (SwitchableScreenList.SideNavigationBarEntry entry : this.switchableScreenList.children()) {
            if (this.backgroundScreen.getClass().equals(entry.screenClass)) {
                entryToFocus = entry;
            }
        }

        this.setFocused(this.switchableScreenList);
        this.switchableScreenList.setFocused(entryToFocus);
    }

    @Override
    public void repositionElements() {
        this.backgroundScreen.resize(this.minecraft, this.width, this.height);
        this.switchableScreenList.relocate(this.getRectangle());
        this.closeButton.relocate(this.getRectangle());
    }

    @Override
    public void render(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Tricky way to disable the hover highlight by pushing mouse X, Y +10000
        this.backgroundScreen.render(guiGraphics, mouseX + 10000, mouseY + 10000, partialTick);

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(0, 0, 5000);

        this.renderBackground(guiGraphics);

        for (Renderable renderable : this.renderables) {
            renderable.render(guiGraphics, mouseX, mouseY, partialTick);
        }

        guiGraphics.pose().popPose();
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics guiGraphics) {
        guiGraphics.fillGradient(0, 0, this.width, this.height, 0xA0101010, 0xB0101010);
    }

    @Override
    public void onClose() {
        this.backgroundScreen.setFocused(null);
        this.minecraft.setScreen(this.backgroundScreen);
    }

    public record SideNavigationBarEntry(String title, @Nullable Class<?> screenCls, Supplier<Screen> screenProvider, @Nullable Component lockReason) {
    }

    private class CloseButton extends AbstractButton implements AnchoredWidget {
        private static final ResourceLocation ARROW_SPRITE = EpicFightMod.identifier("textures/gui/widget/arrow.png");
        private static final ResourceLocation ARROW_HIGHLIGHTED_SPRITE = EpicFightMod.identifier("textures/gui/widget/arrow_highlighted.png");

        private CloseButton(int sideBarWidth) {
            super(0, 0, 0, 0, Component.empty());

            this.horizontalAnchorType = HorizontalAnchorType.LEFT_WIDTH;
            this.verticalAnchorType = VerticalAnchorType.CENTER_HEIGHT;
            this.x1 = sideBarWidth;
            this.x2 = 8;
            this.y1 = 0;
            this.y2 = 50;
        }

        @Override
        public void onPress() {
            onClose();
        }

        @Override
        protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
            guiGraphics.fill(this.getX(), this.getY(), this.getX() + this.getWidth() + 1, this.getY() + this.getHeight(), 0xFFABABAB);
            guiGraphics.fill(this.getX(), this.getY() + 1, this.getX() + this.getWidth(), this.getY() + this.getHeight() - 1, 0xFF000000);

            ResourceLocation resourcelocation = this.isHoveredOrFocused() ? ARROW_HIGHLIGHTED_SPRITE : ARROW_SPRITE;

            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(this.getX() + this.getWidth() / 2.0F - 3 + 4, this.getY() + this.getHeight() / 2.0F + 3, 1.0F);
            guiGraphics.pose().mulPose(Axis.ZP.rotationDegrees(180.0F));
            guiGraphics.pose().translate(-(this.getX() + this.getWidth() / 2.0F - 3), -(this.getY() + this.getHeight() / 2.0F - 3), 1.0F);
            guiGraphics.blit(resourcelocation, this.getX() + this.getWidth() / 2 - 3, this.getY() + this.getHeight() / 2 - 3, 0.0F, 0.0F, 4, 6, 4, 6);
            guiGraphics.pose().popPose();
        }

        @Override
        protected void updateWidgetNarration(@NotNull NarrationElementOutput narrationElementOutput) {
            this.defaultButtonNarrationText(narrationElementOutput);
        }

        /*******************************************************************
         * {@link AnchoredWidget} implementations                         *
         *******************************************************************/
        private int x1;
        private int x2;
        private int y1;
        private int y2;
        private final AnchoredWidget.HorizontalAnchorType horizontalAnchorType;
        private final AnchoredWidget.VerticalAnchorType verticalAnchorType;

        @Override
        public int getX1() {
            return this.x1;
        }

        @Override
        public int getX2() {
            return this.x2;
        }

        @Override
        public int getY1() {
            return this.y1;
        }

        @Override
        public int getY2() {
            return this.y2;
        }

        @Override
        public void setX1(int i) {
            this.x1 = i;
        }

        @Override
        public void setX2(int i) {
            this.x2 = i;
        }

        @Override
        public void setY1(int i) {
            this.y1 = i;
        }

        @Override
        public void setY2(int i) {
            this.y2 = i;
        }

        @Override
        public HorizontalAnchorType getHorizontalAnchorType() {
            return this.horizontalAnchorType;
        }

        @Override
        public VerticalAnchorType getVerticalAnchorType() {
            return this.verticalAnchorType;
        }
    }

    public class SwitchableScreenList extends ObjectSelectionList<SwitchableScreenList.SideNavigationBarEntry> implements AnchoredWidget {
        private final Minecraft minecraft;
        private final Font font;

        public SwitchableScreenList(Minecraft minecraft, int width) {
            super(minecraft, 0, 0, 0, 0, 21);

            this.setRenderBackground(false);
            this.setRenderTopAndBottom(false);
            this.minecraft = minecraft;
            this.font = minecraft.font;
            this.x1 = 0;
            this.x2 = width;
            this.y1 = 40;
            this.y2 = 40;
            this.horizontalAnchorType = HorizontalAnchorType.LEFT_WIDTH;
            this.verticalAnchorType = VerticalAnchorType.TOP_BOTTOM;
        }

        @Override
        protected void renderBackground(GuiGraphics guiGraphics) {
            guiGraphics.fill(this.x0, 0, this.x0 + this.width + 1, SideBarScreen.this.height, 0xFFABABAB);
            guiGraphics.fill(this.x0, 0, this.x0 + this.width, SideBarScreen.this.height, 0xFF000000);
        }

        public void addScreenEntry(SideBarScreen.SideNavigationBarEntry entry) {
            this.addEntry(new SwitchableScreenList.SideNavigationBarEntry(entry.title(), entry.screenProvider(), entry.screenCls(), entry.lockReason()));
        }

        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            if (this.getSelected() != null) {
                return this.getSelected().keyPressed(keyCode, scanCode, modifiers);
            } else {
                return false;
            }
        }

        public class SideNavigationBarEntry extends ObjectSelectionList.Entry<SideNavigationBarEntry> implements PressableWidget {
            private final Supplier<Screen> screenProvider;
            @Nullable
            private final Class<?> screenClass;
            private final String title;
            @Nullable
            private final Component lockReason;

            public SideNavigationBarEntry(String title, Supplier<Screen> screenProvider, @Nullable Class<?> screenClass, @Nullable Component lockReason) {
                this.screenProvider = screenProvider;
                this.screenClass = screenClass;
                this.title = title;
                this.lockReason = lockReason;
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int button) {
                this.onPressed();
                return true;
            }

            @Override
            public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
                if (CommonInputs.selected(keyCode)) {
                    this.onPressed();
                    return true;
                } else {
                    return false;
                }
            }

            @Override
            public void onPressed() {
                if (this.lockReason != null) return;

                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                backgroundScreen = this.screenProvider.get();
                backgroundScreen.init(minecraft, SideBarScreen.this.width, SideBarScreen.this.height);
            }

            @Override
            public void render(GuiGraphics guiGraphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean isMouseOver, float partialTick) {
                if (isMouseOver && this.lockReason != null) SideBarScreen.this.setTooltipForNextRenderPass(font.split(this.lockReason, 170));

                int color = this.lockReason != null ? 0xFF5F5F5F : this.isFocused() || isMouseOver ? 0xFFE8E8E8 : 0xFF9F9F9F;
                guiGraphics.drawString(
                    font,
                    Component.translatable(this.title).withStyle(this.isFocused() || isMouseOver ? new ChatFormatting[] {ChatFormatting.ITALIC, ChatFormatting.UNDERLINE} : new ChatFormatting[] {ChatFormatting.ITALIC}),
                    6,
                    top + SwitchableScreenList.this.itemHeight / 2 - 6,
                    color
                );
            }

            @Override
            public @NotNull Component getNarration() {
                return Component.translatable("narrator.select", this.title);
            }
        }

        /*******************************************************************
         * {@link AnchoredWidget} implementations                         *
         *******************************************************************/
        private int x1;
        private int x2;
        private int y1;
        private int y2;
        private final AnchoredWidget.HorizontalAnchorType horizontalAnchorType;
        private final VerticalAnchorType verticalAnchorType;

        @Override
        public int getX1() {
            return this.x1;
        }

        @Override
        public int getX2() {
            return this.x2;
        }

        @Override
        public int getY1() {
            return this.y1;
        }

        @Override
        public int getY2() {
            return this.y2;
        }

        @Override
        public void setX1(int i) {
            this.x1 = i;
        }

        @Override
        public void setX2(int i) {
            this.x2 = i;
        }

        @Override
        public void setY1(int i) {
            this.y1 = i;
        }

        @Override
        public void setY2(int i) {
            this.y2 = i;
        }

        @Override
        public HorizontalAnchorType getHorizontalAnchorType() {
            return this.horizontalAnchorType;
        }

        @Override
        public VerticalAnchorType getVerticalAnchorType() {
            return this.verticalAnchorType;
        }
    }
}
