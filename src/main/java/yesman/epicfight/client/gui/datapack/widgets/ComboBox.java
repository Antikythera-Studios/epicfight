package yesman.epicfight.client.gui.datapack.widgets;

import java.util.Collection;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

@Deprecated
public class ComboBox<T> extends yesman.epicfight.client.gui.widgets.ComboBox<T> implements DataBindingComponent<T, T> {
    private final HorizontalSizing horizontal;
    private final VerticalSizing vertical;
    private Consumer<T> responder;

    public ComboBox(Screen parent, Font font, int x1, int x2, int y1, int y2, HorizontalSizing horizontal,
                    VerticalSizing vertical, int maxRows, Component title, Collection<T> items,
                    Function<T, String> displayStringMapper, Consumer<T> responder) {
        super(parent, font, x1, x2, y1, y2, HorizontalAnchorType.LEFT_WIDTH, VerticalAnchorType.TOP_HEIGHT,
            () -> null, value -> {}, maxRows, title, items, displayStringMapper);
        this.horizontal = horizontal;
        this.vertical = vertical;
        this.responder = responder;
    }

    @Override
    public void relocate(ScreenRectangle rectangle) {
        this.resize(rectangle);
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        return Component.translatable("gui.epicfight.narrate.comboBox", this.getMessage());
    }

    @Override
    public Consumer<T> valueChangeCallback() {
        return value -> {
            if (this.responder != null) {
                this.responder.accept(value);
            }
        };
    }

    @Override
    public HorizontalSizing getHorizontalSizingOption() {
        return this.horizontal;
    }

    @Override
    public VerticalSizing getVerticalSizingOption() {
        return this.vertical;
    }

    @Override
    public void _setActive(boolean active) {
        this.active = active;
        if (!active) {
            this.setSelectionListVisible(false);
        }
    }

    @Override
    public void _setResponder(Consumer<T> responder) {
        this.responder = responder;
    }

    @Override
    public Consumer<T> _getResponder() {
        return this.responder;
    }

    @Override
    public void _setValue(@Nullable T value) {
        this.setValue(value);
    }

    @Override
    public T _getValue() {
        return this.getValue();
    }

    @Override
    public int _getX() {
        return this.getX();
    }

    @Override
    public int _getY() {
        return this.getY();
    }

    @Override
    public int _getWidth() {
        return this.getWidth();
    }

    @Override
    public int _getHeight() {
        return this.getHeight();
    }

    @Override
    public void _setX(int x) {
        this.setX(x);
    }

    @Override
    public void _setY(int y) {
        this.setY(y);
    }

    @Override
    public void _setWidth(int width) {
        this.setWidth(width);
    }

    @Override
    public void _setHeight(int height) {
        this.setHeight(height);
    }

    @Override
    public Component _getMessage() {
        return this.getMessage();
    }
}
