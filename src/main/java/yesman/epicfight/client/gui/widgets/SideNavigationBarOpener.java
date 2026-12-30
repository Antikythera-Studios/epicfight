package yesman.epicfight.client.gui.widgets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import yesman.epicfight.client.gui.screen.SideBarScreen;
import yesman.epicfight.client.gui.widgets.common.AnchoredWidget;
import yesman.epicfight.client.gui.widgets.common.PressableWidget;
import yesman.epicfight.EpicFight;

import java.util.List;
import java.util.function.Function;

public class SideNavigationBarOpener extends AbstractWidget implements AnchoredWidget, PressableWidget {
    private static final Identifier ARROW_SPRITE = EpicFight.identifier("widget/arrow");
    private static final Identifier ARROW_HIGHLIGHTED_SPRITE = EpicFight.identifier("widget/arrow_highlighted");

    private final Screen owner;
    private final Screen twoStepsParent;
    private final Function<Screen, List<SideBarScreen.SideNavigationBarEntry>> entriesProvider;

    public SideNavigationBarOpener(Screen owner, Screen twoStepsParent, Function<Screen, List<SideBarScreen.SideNavigationBarEntry>> entriesProvider) {
        super(0, 0, 0, 21, Component.empty());

        this.owner = owner;
        this.twoStepsParent = twoStepsParent;
        this.entriesProvider = entriesProvider;
        this.x1 = 0;
        this.x2 = 8;
        this.y1 = 0;
        this.y2 = 34;
        this.horizontalAnchorType = HorizontalAnchorType.LEFT_WIDTH;
        this.verticalAnchorType = VerticalAnchorType.CENTER_HEIGHT;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics) {
        int mouseX = guiGraphics.mouseX(), mouseY = guiGraphics.mouseY();
        float partialTick = guiGraphics.partialTicks();
        this.setWidth(this.isHighlighted() ? 16 : 8);
        int outlineColor = this.isHighlighted() ? -6250336 : -12566463;
        int minX = this.getX();
        int minY = this.getY();
        int maxX = this.getX() + this.getWidth();
        int maxY = this.getY() + this.getHeight();


        guiGraphics.fill(minX, minY, maxX, maxY, outlineColor);
        guiGraphics.fill(minX, minY + 1, maxX - 1, maxY - 1, 0xFF000000);

        Identifier resourcelocation = this.isHighlighted() ? ARROW_HIGHLIGHTED_SPRITE : ARROW_SPRITE;
        guiGraphics.blitSprite(GuiPipeline.TEXTURED, resourcelocation, this.getX() + this.getWidth() / 2 - 3, this.getY() + this.getHeight() / 2 - 3, 4, 6);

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
        this.playDownSound(Minecraft.getInstance().getSoundManager());
        this.onPressed();
        return true;
    }

    @Override
    public void onPressed() {
        Minecraft.getInstance().gui.setScreen(new SideBarScreen(this.owner, this.entriesProvider.apply(this.twoStepsParent), 110));
    }

    /*******************************************************************
     * {@link AnchoredWidget} implementations                          *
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
