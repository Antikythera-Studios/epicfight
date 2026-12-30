package yesman.epicfight.client.gui.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.ScreenDirection;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.client.gui.widgets.common.AnchoredWidget;
import yesman.epicfight.client.gui.widgets.common.DataBoundWidget;
import yesman.epicfight.client.gui.widgets.common.GuiPopupQueue;
import yesman.epicfight.client.gui.widgets.common.PressableWidget;

public class ComboBox<T> extends AbstractWidget implements AnchoredWidget, DataBoundWidget<T>, PressableWidget {
    private static final int ROW_HEIGHT = 15;
    private final ComboItemList options;
    private final Font font;
    private final int maxRows;
    private final Callable<T> dataProvider;
    private final Consumer<T> responder;
    private ComboItemList.Option chosen;

    public ComboBox(Screen parent, Font font, int x1, int x2, int y1, int y2, HorizontalAnchorType horizontalAnchor,
                    VerticalAnchorType verticalAnchor, Callable<T> dataProvider, Consumer<T> responder,
                    int maxRows, Component title, Collection<T> items, Function<T, String> displayStringMapper) {
        super(x1, y1, x2, y2, title);
        this.font = font;
        this.maxRows = Math.max(0, Math.min(maxRows, items.size()));
        this.dataProvider = dataProvider;
        this.responder = responder;
        this.x1 = x1;
        this.x2 = x2;
        this.y1 = y1;
        this.y2 = y2;
        this.horizontalAnchorType = horizontalAnchor;
        this.verticalAnchorType = verticalAnchor;
        this.options = new ComboItemList(Minecraft.getInstance());
        for (T item : items) {
            this.options.addOption(item, Component.literal(displayStringMapper.apply(item)));
        }
        this.setSelectionListVisible(false);
        this.positionOptions();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!this.isActive() || !this.visible || !this.isValidClickButton(event.buttonInfo())) {
            return false;
        }
        if (this.isSelectionListVisible() && this.options.mouseClicked(event, doubleClick)) {
            return true;
        }
        if (!super.isMouseOver(event.x(), event.y())) {
            this.setSelectionListVisible(false);
            return false;
        }
        if (event.x() >= this.getRight() - 14) {
            this.onPressed();
        } else {
            this.setSelectionListVisible(false);
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        return this.isSelectionListVisible() && this.options.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return this.isSelectionListVisible() && this.options.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return this.isSelectionListVisible() && this.options.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!this.isActive() || !this.visible || this.maxRows == 0) {
            return false;
        }
        if (event.isSelection()) {
            if (this.isSelectionListVisible() && this.options.getSelected() != null) {
                this.choose(this.options.getSelected());
            } else {
                this.onPressed();
            }
            return true;
        }
        if (!this.isSelectionListVisible()) {
            return false;
        }
        if (event.key() == InputConstants.KEY_ESCAPE) {
            this.setSelectionListVisible(false);
            return true;
        }
        if (event.key() == InputConstants.KEY_UP || event.key() == InputConstants.KEY_DOWN) {
            this.options.moveHighlight(event.key() == InputConstants.KEY_DOWN ? ScreenDirection.DOWN : ScreenDirection.UP);
            return true;
        }
        return false;
    }

    public boolean isSelectionListVisible() {
        return this.options.isVisible() && this.isActive() && this.visible;
    }

    public void setSelectionListVisible(boolean visible) {
        boolean open = visible && this.maxRows > 0;
        this.options.setVisible(open);
        this.options.active = open;
        if (open) {
            this.positionOptions();
            this.options.highlight(this.chosen != null ? this.chosen : this.options.children().getFirst());
        } else {
            this.options.setFocused(null);
            this.options.setDragging(false);
        }
    }

    @Override
    public boolean isMouseOver(double x, double y) {
        return super.isMouseOver(x, y) || this.isSelectionListVisible() && this.options.isMouseOver(x, y);
    }

    @Override
    public void setX(int x) {
        super.setX(x);
        this.positionOptions();
    }

    @Override
    public void setY(int y) {
        super.setY(y);
        this.positionOptions();
    }

    @Override
    public void setWidth(int width) {
        super.setWidth(Math.max(width, 0));
        this.positionOptions();
    }

    @Override
    public void setHeight(int height) {
        super.setHeight(Math.max(height, 0));
        this.positionOptions();
    }

    private void positionOptions() {
        if (this.options == null) {
            return;
        }
        int above = Math.max(0, this.getY() - 1);
        int below = Math.max(0, Minecraft.getInstance().getWindow().getGuiScaledHeight() - this.getBottom() - 1);
        int desired = ROW_HEIGHT * this.maxRows + 4;
        boolean opensUp = below < desired && above > below;
        int height = Math.min(desired, opensUp ? above : below);
        int top = opensUp ? this.getY() - height - 1 : this.getBottom() + 1;
        this.options.updateSizeAndPosition(this.width, height, this.getX(), top);
    }

    @Override
    public void onPressed() {
        if (this.isActive() && this.visible && this.maxRows > 0) {
            this.setSelectionListVisible(!this.isSelectionListVisible());
            this.playDownSound(Minecraft.getInstance().getSoundManager());
        }
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        int outline = this.isFocused() ? 0xFFFFFFFF : this.isActive() ? 0xFFA0A0A0 : 0xFF404040;
        graphics.fill(this.getX() - 1, this.getY() - 1, this.getRight() + 1, this.getBottom() + 1, outline);
        graphics.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(), 0xFF000000);
        int y = this.getY() + (this.height - this.font.lineHeight) / 2 + 1;
        int color = this.isActive() ? 0xFFFFFFFF : 0xFF404040;
        String selectedText = this.chosen == null ? "" : this.chosen.label.getString();
        graphics.text(this.font, this.font.plainSubstrByWidth(selectedText, Math.max(0, this.width - 17)),
            this.getX() + 4, y, color, false);
        graphics.text(this.font, "▼", this.getRight() - 8, y, color, false);

        if (this.isSelectionListVisible()) {
            ((GuiPopupQueue) graphics).epicfight$deferPopup(() -> this.options.extractRenderState(graphics));
        }
    }

    public void setValue(@Nullable T value) {
        this.chosen = this.options.entries.get(value);
        if (this.isSelectionListVisible()) {
            this.options.highlight(this.chosen);
        }
        this.valueChangeCallback().accept(value);
    }

    @Nullable
    public T getValue() {
        return this.chosen == null ? null : this.chosen.value;
    }

    private void choose(ComboItemList.Option option) {
        this.setSelectionListVisible(false);
        this.setValue(option.value);
        this.playDownSound(Minecraft.getInstance().getSoundManager());
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (!focused) {
            this.setSelectionListVisible(false);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, this.chosen == null
            ? this.createNarrationMessage() : this.createNarrationMessage().append(" ").append(this.chosen.label));
    }

    private final class ComboItemList extends ObjectSelectionList<ComboItemList.Option> {
        private final Map<T, Option> entries = new HashMap<>();

        ComboItemList(Minecraft client) {
            super(client, ComboBox.this.width, 0, 0, ROW_HEIGHT);
        }

        void addOption(T value, Component label) {
            var option = new Option(value, label);
            this.entries.put(value, option);
            this.addEntry(option);
        }

        void highlight(@Nullable Option option) {
            this.setSelected(option);
            if (option != null) {
                this.scrollToEntry(option);
            }
        }

        void moveHighlight(ScreenDirection direction) {
            var current = this.getSelected();
            int index = this.children().indexOf(current);
            int next = direction == ScreenDirection.DOWN ? index + 1 : index - 1;
            this.highlight(this.children().get(Math.clamp(next, 0, this.children().size() - 1)));
        }

        @Override
        public int getRowLeft() {
            return this.getX() + 1;
        }

        @Override
        public int getRowWidth() {
            return Math.max(0, this.width - 2 - (this.maxScrollAmount() > 0 ? this.scrollbarWidth() : 0));
        }

        @Override
        protected int scrollBarX() {
            return this.getRight() - this.scrollbarWidth();
        }

        @Override
        protected void extractListBackground(GuiGraphicsExtractor graphics) {}

        @Override
        protected void extractListSeparators(GuiGraphicsExtractor graphics) {}

        @Override
        public void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
            float partialTick = graphics.partialTicks();
            graphics.fill(this.getX() - 1, this.getY() - 1, this.getRight() + 1, this.getBottom() + 1, 0xFFFFFFFF);
            graphics.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(), 0xFF000000);
            super.extractWidgetRenderState(graphics);
        }

        private final class Option extends Entry<Option> {
            private final T value;
            private final Component label;

            Option(T value, Component label) {
                this.value = value;
                this.label = label;
            }

            @Override
            public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
                if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
                    return false;
                }
                ComboBox.this.choose(this);
                return true;
            }

            @Override
            public Component getNarration() {
                return this.label;
            }

            @Override
            public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
                int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
                float partialTick = graphics.partialTicks();
                graphics.text(ComboBox.this.font, this.label, this.getContentX(),
                    this.getContentYMiddle() - ComboBox.this.font.lineHeight / 2, 0xFFFFFFFF, false);
            }
        }
    }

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

    /*******************************************************************
     * {@link DataBoundWidget} implementations                         *
     *******************************************************************/

    @Override
    public Callable<T> getDataProvider() {
        return this.dataProvider;
    }

    @Override
    public Consumer<T> valueChangeCallback() {
        return this.responder;
    }

    @Override
    public Consumer<T> valueSetter() {
        return this::setValue;
    }

    @Override
    public void reset() {
        this.chosen = null;
        this.setSelectionListVisible(false);
    }
}
