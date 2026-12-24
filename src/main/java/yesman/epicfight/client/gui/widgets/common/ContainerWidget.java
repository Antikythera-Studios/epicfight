package yesman.epicfight.client.gui.widgets.common;

import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/// A widget that has other widgets in it.
public abstract class ContainerWidget extends AbstractWidget implements ContainerEventHandler {
	@Nullable
	private GuiEventListener focused;
	private boolean dragging;
	
	protected ContainerWidget(int x, int y, int width, int height, Component message) {
		super(x, y, width, height, message);
	}
	
	@Override
	public final boolean isDragging() {
		return this.dragging;
	}
	
	@Override
	public final void setDragging(boolean dragging) {
		this.dragging = dragging;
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
	
	@Nullable
	@Override
	public ComponentPath nextFocusPath(FocusNavigationEvent event) {
		return ContainerEventHandler.super.nextFocusPath(event);
	}
	
	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		return ContainerEventHandler.super.mouseClicked(mouseX, mouseY, button);
	}
	
	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		return ContainerEventHandler.super.mouseReleased(mouseX, mouseY, button);
	}
	
	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		return ContainerEventHandler.super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
	}
	
	@Override
	public boolean isFocused() {
		return ContainerEventHandler.super.isFocused();
	}
	
	@Override
	public void setFocused(boolean focused) {
		if (!focused) this.setFocused(null);
	}
}
