package yesman.epicfight.client.gui.widgets;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.client.gui.widgets.common.AnchoredWidget;
import yesman.epicfight.client.gui.widgets.common.ContainerWidget;
import yesman.epicfight.client.gui.widgets.common.DataBoundWidget;
import yesman.epicfight.client.gui.widgets.common.WarningMarkableWidget;

/// A layout class for multiple widgets. Each widget must inherit [AbstractWidget] and [AnchoredWidget]
public class WidgetTable extends ContainerWidget implements AnchoredWidget {
	private final RowList rows;
	@Nullable
	private WidgetEntry lastEntry;
	private int x1;
	private int x2;
	private int y1;
	private int y2;
	private final AnchoredWidget.HorizontalAnchorType horizontalAnchorType;
	private final AnchoredWidget.VerticalAnchorType verticalAnchorType;
	
	public WidgetTable(Screen parentScreen, int x1, int x2, int y1, int y2, AnchoredWidget.HorizontalAnchorType horizontalAnchor, AnchoredWidget.VerticalAnchorType verticalAnchor, int itemHeight) {
		super(0, 0, 0, 0, Component.empty());
		
		this.rows = new RowList(parentScreen.getMinecraft(), itemHeight);
		this.x1 = x1;
		this.x2 = x2;
		this.y1 = y1;
		this.y2 = y2;
		this.horizontalAnchorType = horizontalAnchor;
		this.verticalAnchorType = verticalAnchor;
	}
	
	public int nextX(int spacing) {
		Objects.requireNonNull(this.lastEntry);
		
		if (this.lastEntry.widgets.isEmpty()) {
			return spacing;
		}
		
		AbstractWidget lastWidget = this.lastEntry.widgets.get(this.lastEntry.widgets.size() - 1);
		return lastWidget.getX() + lastWidget.getWidth() + spacing;
	}
	
	public WidgetTable newRow() {
		this.lastEntry = new WidgetEntry();
		this.rows.addRow(this.lastEntry);
		return this;
	}
	
	public <T extends AbstractWidget & AnchoredWidget> WidgetTable addWidget(T widget) {
		if (widget.getVerticalAnchorType() != VerticalAnchorType.TOP_HEIGHT) {
			throw new IllegalArgumentException("Only TOP_HEIGHT vertical anchor is allowed in WidgetTable");
		}
		
		Objects.requireNonNull(this.lastEntry);
		this.lastEntry.widgets.add(widget);
		this.lastEntry.anchored.add(widget);
		if (widget instanceof DataBoundWidget<?> dataBoundWidget) this.lastEntry.dataBound.add(dataBoundWidget);
		
		return this;
	}
	
	/// Initialize widget that inherits [DataBoundWidget]
	@SuppressWarnings("unchecked")
	public void initialize() {
		for (WidgetEntry widgetEntry : this.rows.children()) {
			for (DataBoundWidget<?> widget : widgetEntry.dataBound) {
				Callable<?> callable = widget.getDataProvider();
				
				try {
					((DataBoundWidget<Object>)widget).valueSetter().accept(callable.call());
				} catch (Exception e) {
					if (widget instanceof WarningMarkableWidget<?> warningMarkableWidget) warningMarkableWidget.mark();
				}
			}
		}
	}
	
	/// Returns the widget in use inside the focused row
	@Nullable
	public GuiEventListener getFocusedWidget() {
		WidgetEntry focusedRow = this.rows.getFocused();
		return focusedRow == null ? null : focusedRow.getFocused();
	}
	
	@Override
	public void relocate(ScreenRectangle screenRectangle) {
		AnchoredWidget.super.relocate(screenRectangle);
		this.rows.layout(this.getX(), this.getY(), this.width, this.height);
	}
	
	@Override
	protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
		this.rows.render(guiGraphics, mouseX, mouseY, partialTick);
	}
	
	@Override
	public List<? extends GuiEventListener> children() {
		return List.of(this.rows);
	}
	
	@Override
	public void setFocused(@Nullable GuiEventListener listener) {
		if (listener == null) this.rows.clearFocus();
		super.setFocused(listener);
	}
	
	@Override
	protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
		this.rows.updateNarration(narrationElementOutput);
	}
	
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
	
	private static class RowList extends ContainerObjectSelectionList<WidgetEntry> {
		private RowList(Minecraft minecraft, int itemHeight) {
			super(minecraft, 0, 0, 0, 0, itemHeight);
			this.setRenderBackground(false);
			this.setRenderTopAndBottom(false);
		}
		
		private void addRow(WidgetEntry entry) {
			this.addEntry(entry);
		}
		
		private void clearFocus() {
			if (this.getFocused() != null) this.getFocused().setFocused(null);
			this.setFocused(null);
		}
		
		private void layout(int x, int y, int width, int height) {
			this.updateSize(width, height, y, y + height);
			this.setLeftPos(x);
			this.setScrollAmount(this.getScrollAmount());
			
			ScreenRectangle rectangle = new ScreenRectangle(x, y, width, height);
			
			for (int i = 0; i < this.children().size(); i++) {
				for (AnchoredWidget widget : this.children().get(i).anchored) {
					int widgetHeight = widget.getVerticalAnchorType().scaler().withSize(rectangle, widget);
					widget.setY1(this.getRowTop(i) + this.itemHeight / 2 - widgetHeight / 2 - y);
					widget.relocate(rectangle);
				}
			}
		}
		
		/// The focused row comes first because an open drop-down reaches over the rows next to it.
		@Nullable
		private WidgetEntry visibleFocusedRow() {
			WidgetEntry focusedRow = this.getFocused();
			
			if (focusedRow == null) {
				return null;
			}
			
			int index = this.children().indexOf(focusedRow);
			return this.getRowTop(index) <= this.y1 && this.getRowBottom(index) >= this.y0 ? focusedRow : null;
		}
		
		@Override
		public boolean mouseClicked(double mouseX, double mouseY, int button) {
			WidgetEntry focusedRow = this.visibleFocusedRow();
			
			if (focusedRow != null && this.isMouseOver(mouseX, mouseY)) {
				for (GuiEventListener widget : focusedRow.children()) {
					if (widget.mouseClicked(mouseX, mouseY, button)) {
						focusedRow.setFocused(widget);
						return true;
					}
				}
			}
			
			return super.mouseClicked(mouseX, mouseY, button);
		}
		
		@Override
		public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
			WidgetEntry focusedRow = this.visibleFocusedRow();
			
			if (focusedRow != null) {
				for (GuiEventListener widget : focusedRow.children()) {
					if (widget.mouseScrolled(mouseX, mouseY, delta)) {
						return true;
					}
				}
			}
			
			return super.mouseScrolled(mouseX, mouseY, delta);
		}
		
		@Override
		public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
			WidgetEntry focusedRow = this.visibleFocusedRow();
			
			if (!this.scrolling && focusedRow != null && focusedRow.getFocused() != null && focusedRow.getFocused().mouseDragged(mouseX, mouseY, button, dragX, dragY)) {
				return true;
			}
			
			return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
		}
		
		@Override
		public int getRowWidth() {
			return this.width;
		}
		
		@Override
		protected int getScrollbarPosition() {
			return this.x1 - 6;
		}
		
		private int itemHeight() {
			return this.itemHeight;
		}
	}
	
	private class WidgetEntry extends ContainerObjectSelectionList.Entry<WidgetEntry> {
		private final List<AbstractWidget> widgets = new ArrayList<> ();
		private final List<AnchoredWidget> anchored = new ArrayList<> ();
		private final List<DataBoundWidget<?>> dataBound = new ArrayList<> ();
		@Nullable
		private GuiEventListener focused;
		
		@Override
		public List<? extends GuiEventListener> children() {
			return this.widgets;
		}
		
		@Override
		public List<? extends NarratableEntry> narratables() {
			return this.widgets;
		}
		
		@Nullable
		@Override
		public GuiEventListener getFocused() {
			return this.focused;
		}
		
		@Override
		public void setFocused(@Nullable GuiEventListener listener) {
			if (this.focused != listener) {
				if (this.focused != null) this.focused.setFocused(false);
				if (listener != null) listener.setFocused(true);
			}
			
			this.focused = listener;
		}
		
		@Override
		public void render(GuiGraphics guiGraphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovering, float partialTick) {
			for (AbstractWidget widget : this.widgets) {
				widget.setY(top + WidgetTable.this.rows.itemHeight() / 2 - widget.getHeight() / 2);
				widget.render(guiGraphics, mouseX, mouseY, partialTick);
			}
		}
	}
}
