package yesman.epicfight.client.gui.widgets;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import yesman.epicfight.client.gui.widgets.common.AnchoredWidget;
import yesman.epicfight.client.gui.widgets.common.DataBoundWidget;

/// A [ColorSlider] for [WidgetTable].
public class ColorDeterminator extends ColorSlider implements AnchoredWidget, DataBoundWidget<Double> {
	private final AnchoredWidget.HorizontalAnchorType horizontalAnchorType;
	private final AnchoredWidget.VerticalAnchorType verticalAnchorType;
	private final Callable<Double> dataProvider;
	private final Consumer<Double> onWidgetChanged;
	
	public ColorDeterminator(Font font, int x1, int x2, int y1, int y2, AnchoredWidget.HorizontalAnchorType horizontalAnchor, AnchoredWidget.VerticalAnchorType verticalAnchor, Callable<Double> dataProvider, Consumer<Double> onWidgetChanged, Component message, int... colors) {
		super(font, x1, x2, y1, y2, null, null, message, ColorSlider.Style.SIMPLE, 0.0D, (position, color) -> onWidgetChanged.accept(position), colors);
		
		this.horizontalAnchorType = horizontalAnchor;
		this.verticalAnchorType = verticalAnchor;
		this.dataProvider = dataProvider;
		this.onWidgetChanged = onWidgetChanged;
	}
	
	private void setPosition(double position) {
		this.value = Mth.clamp(position, 0.0D, 1.0D);
	}
	
	@Override
	public HorizontalAnchorType getHorizontalAnchorType() {
		return this.horizontalAnchorType;
	}
	
	@Override
	public VerticalAnchorType getVerticalAnchorType() {
		return this.verticalAnchorType;
	}
	
	@Override
	public @NotNull Callable<Double> getDataProvider() {
		return this.dataProvider;
	}
	
	@Override
	public @NotNull Consumer<Double> valueChangeCallback() {
		return this.onWidgetChanged;
	}
	
	@Override
	public @NotNull Consumer<Double> valueSetter() {
		return this::setPosition;
	}
	
	@Override
	public void reset() {
		this.setPosition(0.0D);
	}
}
