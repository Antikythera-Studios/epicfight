package yesman.epicfight.client.gui.widgets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import yesman.epicfight.client.gui.widgets.common.AnchoredWidget;
import yesman.epicfight.client.gui.widgets.common.GuiGradient;
import yesman.epicfight.client.gui.widgets.common.PressableWidget;
import yesman.epicfight.registry.entries.EpicFightSounds;

import java.util.function.Consumer;
import java.util.function.Supplier;

public class SettingTitle extends AbstractWidget implements AnchoredWidget, PressableWidget {
    private final Font font;
    private final Component tooltip;
    private final Consumer<Component> tooltipMessageSetter;
    private final Supplier<SettingTitle> hoveringWidgetProvider;
    private final Consumer<SettingTitle> hoveringWidgetSetter;
    private final Supplier<GuiEventListener> focusedWidgetProvider;

    public SettingTitle(
        Font font,
        int x1,
        int x2,
        int y1,
        int y2,
        AnchoredWidget.HorizontalAnchorType horizontalAnchor,
        VerticalAnchorType verticalAnchor,
        String translatable,
        Consumer<Component> tooltipMessageSetter,
        Supplier<SettingTitle> hoveringWidgetProvider,
        Consumer<SettingTitle> hoveringWidgetSetter,
        Supplier<GuiEventListener> focusedWidgetProvider
    ) {
        super(0, 0, 0, 0, Component.translatable(translatable));

        this.font = font;
        this.x1 = x1;
        this.x2 = x2;
        this.y1 = y1;
        this.y2 = y2;
        this.horizontalAnchorType = horizontalAnchor;
        this.verticalAnchorType = verticalAnchor;
        this.tooltip = Component.translatable(translatable.replace("widget", "tooltip"));
        this.tooltipMessageSetter = tooltipMessageSetter;
        this.hoveringWidgetProvider = hoveringWidgetProvider;
        this.hoveringWidgetSetter = hoveringWidgetSetter;
        this.focusedWidgetProvider = focusedWidgetProvider;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics) {
        int mouseX = guiGraphics.mouseX(), mouseY = guiGraphics.mouseY();
        float partialTick = guiGraphics.partialTicks();
        SettingTitle hoveringTitle = this.hoveringWidgetProvider.get();

        if (this.isActive() && this.isHovered() && hoveringTitle != this) {
            this.hoveringWidgetSetter.accept(this);
            this.tooltipMessageSetter.accept(this.tooltip);
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(EpicFightSounds.HOVER_WIDGET.get())));
        } else if (hoveringTitle == this && !this.isHovered()) {
            this.hoveringWidgetSetter.accept(null);

            if (!this.isFocused()) {
                GuiEventListener focusedWidget = this.focusedWidgetProvider.get();

                if (focusedWidget instanceof SettingTitle settingTitle) {
                    this.tooltipMessageSetter.accept(settingTitle.tooltip);
                } else {
                    this.tooltipMessageSetter.accept(Component.empty());
                }
            }
        }

        int leftGradientStart = this.getX() + 10;
        int leftGradientEnd = this.getX() + 20;
        int rightGradientStart = Math.min(leftGradientEnd + this.font.width(this.getMessage()), this.getX() + this.getWidth() - 10);
        int rightGradientEnd = rightGradientStart + 10;
        int yStart = this.getY() + this.getHeight() / 2 - 1;
        int yEnd = this.getY() + this.getHeight() / 2;
        int color = this.isHighlighted() ? 0xFFFFFFFF : 0xFF9F9F9F;

        guiGraphics.fill(this.getX(), yStart, leftGradientStart, yEnd, color);
        GuiGradient.horizontal(guiGraphics, leftGradientStart, yStart, leftGradientEnd, yEnd, color, 0x00000000);
        GuiGradient.horizontal(guiGraphics, rightGradientStart, yStart, rightGradientEnd, yEnd, 0x00000000, color);
        guiGraphics.fill(rightGradientEnd, yStart, this.getX() + this.getWidth(), yEnd, color);

        String correctedString = this.font.plainSubstrByWidth(this.getMessage().getString(), this.getWidth() - 20);
        guiGraphics.text(this.font, correctedString, leftGradientEnd, this.getY() + this.height / 2 - this.font.lineHeight / 2, color, false);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
        this.defaultButtonNarrationText(narrationElementOutput);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!this.isValidClickButton(event.buttonInfo()) || !this.isMouseOver(event.x(), event.y())) return false;
        this.playDownSound(Minecraft.getInstance().getSoundManager());
        this.onPressed();
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!this.active || !this.visible || !event.isSelection()) return false;
        this.onPressed();
        return true;
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (focused) this.onPressed();
    }

    @Override
    public void onPressed() {
        this.tooltipMessageSetter.accept(this.tooltip);
    }

    /// ***************************************************************
    /// [AnchoredWidget] implementations                              *
    /// ***************************************************************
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
