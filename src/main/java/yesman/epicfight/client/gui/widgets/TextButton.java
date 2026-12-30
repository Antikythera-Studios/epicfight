package yesman.epicfight.client.gui.widgets;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public class TextButton extends Button {
    private int hoveredOrFocusedColor = 0xFF707070;
    private int defaultColor = 0xFFFFFFFF;
    private final Font font;

    public TextButton(Font font, int x, int y, int width, int height, Component message, Button.OnPress onPress, Button.CreateNarration createNarration, int hoveredOrFocusedColor, int defaultColor) {
        super(x, y, width, height, message, onPress, createNarration);

        this.font = font;
        this.hoveredOrFocusedColor = hoveredOrFocusedColor;
        this.defaultColor = defaultColor;
    }

    public TextButton setHoveredOrFocusedColor(int packedARGB) {
        this.hoveredOrFocusedColor = packedARGB;
        return this;
    }

    public TextButton setDefaultColor(int packedARGB) {
        this.defaultColor = packedARGB;
        return this;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor guiGraphics) {
        int mouseX = guiGraphics.mouseX(), mouseY = guiGraphics.mouseY();
        float partialTick = guiGraphics.partialTicks();
        guiGraphics.text(this.font, this.getMessage(), this.getX() + 2, this.getY(), this.isHighlighted() ? this.hoveredOrFocusedColor : this.defaultColor);
    }
}
