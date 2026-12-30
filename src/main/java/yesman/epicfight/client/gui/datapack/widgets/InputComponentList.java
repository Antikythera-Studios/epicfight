package yesman.epicfight.client.gui.datapack.widgets;
import net.minecraft.client.Minecraft;

import com.google.common.collect.Lists;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/// We're refactoring UI codes, use [yesman.epicfight.client.gui.widgets.WidgetTable] instead
@Deprecated
public abstract class InputComponentList<T> extends ContainerObjectSelectionList<InputComponentList<T>.InputComponentEntry> {
	private final Screen owner;
	private final List<DataBindingComponent<?, ?>> dataBindingComponent = Lists.newArrayList();
	private InputComponentList<T>.InputComponentEntry lastEntry;
	
	public InputComponentList(Screen owner, int width, int height, int y, int itemHeight) {
		super(Minecraft.getInstance(), width, height, y, itemHeight);
		this.owner = owner;
	}
	
	@Override
    protected void extractListBackground(GuiGraphicsExtractor guiGraphics) {
    }

    @Override
    protected void extractListSeparators(GuiGraphicsExtractor guiGraphics) {
    }
	
	@Override
	public int getRowWidth() {
		return Math.max(0, this.width - (this.maxScrollAmount() > 0 ? this.scrollbarWidth() : 0));
	}
	
	@Override
	protected int scrollBarX() {
		return this.getRight() - this.scrollbarWidth();
	}
	
	public int nextStart(int spacing) {
		int xPos;
		
		if (this.lastEntry.children.size() == 0) {
			xPos = 0;
		} else {
			ResizableComponent lastWidget = this.lastEntry.children.get(this.lastEntry.children.size() - 1);
			xPos = lastWidget._getX() + lastWidget._getWidth();
		}
		
		return xPos + spacing;
	}
	
	public void addComponentCurrentRow(ResizableComponent inputWidget) {
		this.lastEntry.children.add(inputWidget);
		
		if (inputWidget instanceof DataBindingComponent<?, ?> dataBindingComponent) {
			this.dataBindingComponent.add(dataBindingComponent);
		}
	}
	
	@SuppressWarnings("unchecked")
	public void setDataBindingComponenets(Object[] values) {
		for (int i = 0; i < values.length; i++) {
			DataBindingComponent<Object, Object> dataBinder = (DataBindingComponent<Object, Object>)this.dataBindingComponent.get(i);
			
			Consumer<Object> consumer = dataBinder._getResponder();
			try {
				dataBinder._setResponder(null);
				dataBinder._setValue(values[i]);
			} catch (Exception e) {
				e.printStackTrace();
				throw new IllegalStateException("Could not bind component " + i + " [" + dataBinder._getMessage().getString() + "]", e);
			} finally {
				dataBinder._setResponder(consumer);
			}
		}
	}
	
	public void newRow() {
		this.lastEntry = new InputComponentEntry();
		this.addEntry(this.lastEntry);
	}
	
	public void clearComponents() {
		this.setFocused(null);
		this.clearEntries();
		this.setScrollAmount(0);
		this.lastEntry = null;
		this.dataBindingComponent.clear();
	}
	
	public void setComponentsActive(boolean active) {
		for (InputComponentList<T>.InputComponentEntry e : this.children()) {
			for (ResizableComponent componenet : e.children) {
				componenet._setActive(active);
			}
		}
	}
	
	public void resetComponents() {
		this.dataBindingComponent.forEach((dataBinder) -> dataBinder.reset());
	}
	
	@SuppressWarnings("unchecked")
	public <O extends ResizableComponent> O getComponent(int row, int column) {
		return (O)this.children().get(row).children.get(column);
	}
	
	public abstract void importTag(T tag);
	
	@Override
	public void updateSizeAndPosition(int width, int height, int x, int y) {
		super.updateSizeAndPosition(width, height, x, y);
		
		for (InputComponentList<T>.InputComponentEntry entry : this.children()) {
			for (ResizableComponent widget : entry.children()) {
				widget.resize(this.getRectangle());
			}
		}
	}
	
	@Override
	public void setX(int xPos) {
		super.setX(xPos);
		this.setScrollAmount(this.scrollAmount());
		
		for (InputComponentList<T>.InputComponentEntry entry : this.children()) {
			for (ResizableComponent widget : entry.children()) {
				widget.resize(this.getRectangle());
			}
		}
	}

	public void tick() {
		for (InputComponentList<T>.InputComponentEntry entry : this.children()) {
			for (ResizableComponent widget : entry.children()) {
				if (widget instanceof TickableComponent tickableComponent) {
					tickableComponent._tick();
				}
			}
		}
	}
	
	@Override
	public boolean isMouseOver(double x, double y) {
		return super.isMouseOver(x, y) || this.visible && this.isRowVisible(this.getFocused())
			&& this.getFocused().getChildAt(x, y).isPresent();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (!this.visible || !this.isActive()) {
			return false;
		}
		var focused = this.getFocused();
		if (this.isRowVisible(focused) && focused.mouseClicked(event, doubleClick)) {
			return true;
		}
		if (!super.isMouseOver(event.x(), event.y())) {
			return false;
		}
		if (this.updateScrolling(event)) {
			return true;
		}
		for (var entry : this.children()) {
			if (entry != focused && this.isRowVisible(entry) && entry.mouseClicked(event, doubleClick)) {
				this.setFocused(entry);
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
		if (!this.visible || !this.isActive()) {
			return false;
		}
		var focused = this.getFocused();
		if (this.isRowVisible(focused) && focused.mouseScrolled(x, y, horizontal, vertical)) {
			return true;
		}
		return super.isMouseOver(x, y) && super.mouseScrolled(x, y, horizontal, vertical);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		var focused = this.getFocused();
		var child = this.isRowVisible(focused) ? focused.getFocused() : null;
		return child != null && child.mouseDragged(event, dx, dy) || super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		var focused = this.getFocused();
		var child = focused == null ? null : focused.getFocused();
		boolean handled = child != null && child.mouseReleased(event);
		return super.mouseReleased(event) || handled;
	}

	private boolean isRowVisible(@Nullable InputComponentEntry entry) {
		return entry != null && entry.getY() < this.getBottom() && entry.getY() + entry.getHeight() > this.getY();
	}

	public class InputComponentEntry extends ContainerObjectSelectionList.Entry<InputComponentList<T>.InputComponentEntry> {
		final List<ResizableComponent> children = Lists.newArrayList();
		
		@Override
		public Optional<GuiEventListener> getChildAt(double x, double y) {
			for (GuiEventListener guieventlistener : this.children) {
				if (guieventlistener.isMouseOver(x, y)) {
					return Optional.of(guieventlistener);
				}
			}
			
			return Optional.empty();
		}
		
		@Override
		public void extractContent(GuiGraphicsExtractor guiGraphics, boolean hovered) {
		    int mouseX = guiGraphics.mouseX(), mouseY = guiGraphics.mouseY();
		    float partialTicks = guiGraphics.partialTicks();
			for (ResizableComponent widget : this.children) {
				widget.relocateY(InputComponentList.this.owner.getRectangle(), this.getY() + (this.getHeight() - widget._getHeight()) / 2);
				widget._renderWidget(guiGraphics, mouseX, mouseY, partialTicks);
			}
		}
		
		@Override
		public List<? extends ResizableComponent> children() {
			return this.children;
		}
		
		@Override
		public List<? extends ResizableComponent> narratables() {
			return this.children;
		}
	}
}
