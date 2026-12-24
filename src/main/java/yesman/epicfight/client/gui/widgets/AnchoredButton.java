package yesman.epicfight.client.gui.widgets;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import yesman.epicfight.client.gui.widgets.common.AnchoredWidget;

import javax.annotation.Nullable;
import java.util.function.Function;

public class AnchoredButton extends Button implements AnchoredWidget {
    protected final Function<AbstractWidget, Boolean> highlightWhen;
    protected ButtonTheme theme;

    protected AnchoredButton(
        int x1,
        int x2,
        int y1,
        int y2,
        Component message,
        Button.OnPress onPress,
        Button.CreateNarration createNarration,
        AnchoredWidget.HorizontalAnchorType horizontalAnchorType,
        VerticalAnchorType verticalAnchorType,
        AnchoredButton.ButtonTheme theme,
        Function<AbstractWidget, Boolean> highlightWhen
    ) {
        super(0, 0, 0, 0, message, onPress, createNarration);

        this.x1 = x1;
        this.x2 = x2;
        this.y1 = y1;
        this.y2 = y2;
        this.horizontalAnchorType = horizontalAnchorType;
        this.verticalAnchorType = verticalAnchorType;
        this.theme = theme;
        this.highlightWhen = highlightWhen;
    }

    protected AnchoredButton(AnchoredButton.Builder builder) {
        this(
            builder.x1,
            builder.x2,
            builder.y1,
            builder.y2,
            builder.message,
            builder.onPress,
            builder.createNarration,
            builder.horizontalAnchorType,
            builder.verticalAnchorType,
            builder.buttonTheme,
            builder.highlihgtFontWhen
        );

        this.setTooltip(builder.tooltip);
        this.setAlpha(builder.alpha);
    }

    @Override
    protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.theme.renderBackground(this, guiGraphics, mouseX, mouseY, partialTick);
        int i = this.getFGColor();
        this.renderString(guiGraphics, Minecraft.getInstance().font, i | Mth.ceil(this.alpha * 255.0F) << 24);
    }

    @Override
    public int getFGColor() {
        if (this.packedFGColor != -1) {
            return this.packedFGColor;
        } else {
            return this.highlightWhen.apply(this) ? 0xFFFFFFFF : this.active ? 0xFFB6B6B6 : 0xFF1A1A1A;
        }
    }

    public ButtonTheme getTheme() {
        return this.theme;
    }

    public void setTheme(ButtonTheme theme) {
        this.theme = theme;
    }

    public interface ButtonTheme {
        void renderBackground(AnchoredButton widget, GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick);
    }

    @FunctionalInterface
    public interface ButtonRenderer {
        void renderBackground(AnchoredButton widget, GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick);
    }

    public enum BuiltInTheme implements ButtonTheme {
        VANILLA(
            (AnchoredButton widget, GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) -> {
                guiGraphics.setColor(1.0F, 1.0F, 1.0F, widget.alpha);
                RenderSystem.enableBlend();
                RenderSystem.enableDepthTest();
                int texture = !widget.active ? 0 : widget.highlightWhen.apply(widget) ? 2 : 1;
                guiGraphics.blitNineSliced(WIDGETS_LOCATION, widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight(), 20, 4, 200, 20, 0, 46 + texture * 20);
                guiGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            }
        ),
        BLACK(
            (AnchoredButton widget, GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) -> {
                guiGraphics.setColor(1.0F, 1.0F, 1.0F, widget.alpha);
                RenderSystem.enableBlend();
                RenderSystem.enableDepthTest();
                int color = widget.highlightWhen.apply(widget) ? 0xFF2A2A2A : widget.active ? 0xFF0A0A0A : 0xFF000000;
                guiGraphics.fill(widget.getX(), widget.getY(), widget.getX() + widget.getWidth(), widget.getY() + widget.getHeight(), color);
                guiGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            }
        ),
        TRANSPARENT(
            (AnchoredButton widget, GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) -> {
            }
        );

        final ButtonRenderer buttonRenderer;

        BuiltInTheme(ButtonRenderer buttonRenderer) {
            this.buttonRenderer = buttonRenderer;
        }

        @Override
        public void renderBackground(AnchoredButton widget, GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
            this.buttonRenderer.renderBackground(widget, guiGraphics, mouseX, mouseY, partialTick);
        }
    }

    public static AnchoredButton.Builder buttonBuilder(Component message, OnPress onPress) {
        return new AnchoredButton.Builder(message, onPress);
    }

    public static class Builder {
        private final Component message;
        private final OnPress onPress;
        @Nullable
        private Tooltip tooltip;
        private int x1;
        private int x2;
        private int y1;
        private int y2;
        private CreateNarration createNarration;
        private AnchoredWidget.HorizontalAnchorType horizontalAnchorType;
        private VerticalAnchorType verticalAnchorType;
        private ButtonTheme buttonTheme;
        private Function<AbstractWidget, Boolean> highlihgtFontWhen;
        private float alpha;

        private Builder(Component message, OnPress onPress) {
            this.createNarration = Button.DEFAULT_NARRATION;
            this.message = message;
            this.onPress = onPress;
            this.horizontalAnchorType = HorizontalAnchorType.LEFT_WIDTH;
            this.verticalAnchorType = VerticalAnchorType.TOP_HEIGHT;
            this.buttonTheme = BuiltInTheme.VANILLA;
            this.highlihgtFontWhen = AbstractWidget::isHoveredOrFocused;
            this.alpha = 1.0F;
        }

        public AnchoredButton.Builder xParams(int x1, int x2) {
            this.x1 = x1;
            this.x2 = x2;
            return this;
        }

        public AnchoredButton.Builder yParams(int y1, int y2) {
            this.y1 = y1;
            this.y2 = y2;
            return this;
        }

        public AnchoredButton.Builder horizontalAnchorType(AnchoredWidget.HorizontalAnchorType horizontalAnchorType) {
            this.horizontalAnchorType = horizontalAnchorType;
            return this;
        }

        public AnchoredButton.Builder verticalAnchorType(VerticalAnchorType verticalAnchorType) {
            this.verticalAnchorType = verticalAnchorType;
            return this;
        }

        public AnchoredButton.Builder tooltip(@Nullable Tooltip tooltip) {
            this.tooltip = tooltip;
            return this;
        }

        public AnchoredButton.Builder createNarration(CreateNarration createNarration) {
            this.createNarration = createNarration;
            return this;
        }

        public AnchoredButton.Builder theme(ButtonTheme theme) {
            this.buttonTheme = theme;
            return this;
        }

        public AnchoredButton.Builder highlihgtFontWhen(Function<AbstractWidget, Boolean> function) {
            this.highlihgtFontWhen = function;
            return this;
        }

        public AnchoredButton.Builder alpha(float alpha) {
            this.alpha = alpha;
            return this;
        }

        public AnchoredButton build() {
            return this.build(AnchoredButton::new);
        }

        public AnchoredButton build(Function<AnchoredButton.Builder, AnchoredButton> builder) {
            return builder.apply(this);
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
