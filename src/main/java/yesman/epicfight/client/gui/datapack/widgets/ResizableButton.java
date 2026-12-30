package yesman.epicfight.client.gui.datapack.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiGraphicsExtractor.HoveredTextEffects;
import net.minecraft.network.chat.Component;

/// We're refactoring UI codes, use [yesman.epicfight.client.gui.widgets.common.AnchoredWidget] instead
@Deprecated
public class ResizableButton extends Button implements ResizableComponent {
	public ResizableButton(ResizableButton.Builder builder) {
		super(builder.positionX, builder.positionY, builder.initialWidth, builder.initialHeight, builder.title, builder.action, Button.DEFAULT_NARRATION);
		
		this.x1 = builder.x1;
		this.x2 = builder.x2;
		this.y1 = builder.y1;
		this.y2 = builder.y2;
		this.horizontalSizingOption = builder.horizontalSizing;
		this.verticalSizingOption = builder.verticalSizing;
	}
	
    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        this.extractDefaultSprite(graphics);
        this.extractDefaultLabel(graphics.textRendererForWidget(this, HoveredTextEffects.NONE));
    }

	public static ResizableButton.Builder builder(Component title, Button.OnPress onPress) {
		return new ResizableButton.Builder(title, onPress);
	}
	
	
	/*******************************************************************
	 * @ResizableComponent variables                                   *
	 *******************************************************************/
	private int x1;
	private int x2;
	private int y1;
	private int y2;
	private final HorizontalSizing horizontalSizingOption;
	private final VerticalSizing verticalSizingOption;
	
	@Override
	public void setX1(int x1) {
		this.x1 = x1;
	}

	@Override
	public void setX2(int x2) {
		this.x2 = x2;
	}

	@Override
	public void setY1(int y1) {
		this.y1 = y1;
	}

	@Override
	public void setY2(int y2) {
		this.y2 = y2;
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
	public HorizontalSizing getHorizontalSizingOption() {
		return this.horizontalSizingOption;
	}

	@Override
	public VerticalSizing getVerticalSizingOption() {
		return this.verticalSizingOption;
	}
	
	@Override
	public void _setActive(boolean active) {
		this.active = active;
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

	public static class Builder extends Button.Builder {
		private final Component title;
		private final Button.OnPress action;
		private int positionX;
		private int positionY;
		private int initialWidth = Button.DEFAULT_WIDTH;
		private int initialHeight = Button.DEFAULT_HEIGHT;
		private int x1;
		private int x2;
		private int y1;
		private int y2;
		private HorizontalSizing horizontalSizing = HorizontalSizing.LEFT_WIDTH;
		private VerticalSizing verticalSizing = null;
		
		public Builder(Component title, Button.OnPress onPress) {
			super(title, onPress);
			this.title = title;
			this.action = onPress;
		}

		public Builder x1(int x1) {
			this.x1 = x1;
			return this;
		}
		
		public Builder x2(int x2) {
			this.x2 = x2;
			return this;
		}
		
		public Builder y1(int y1) {
			this.y1 = y1;
			return this;
		}
		
		public Builder y2(int y2) {
			this.y2 = y2;
			return this;
		}
		
		public Builder horizontalSizing(HorizontalSizing horizontalSizing) {
			this.horizontalSizing = horizontalSizing;
			return this;
		}
		
		public Builder verticalSizing(VerticalSizing verticalSizing) {
			this.verticalSizing = verticalSizing;
			return this;
		}
		
		@Override
		public ResizableButton.Builder pos(int x, int y) {
			super.pos(x, y);
			this.positionX = x;
			this.positionY = y;
			this.x1 = x;
			this.y1 = y;
			
			return this;
		}
		
		@Override
		public ResizableButton.Builder width(int width) {
			super.width(width);
			this.initialWidth = width;
			this.x2 = width;
			
			return this;
		}
		
		@Override
		public ResizableButton.Builder size(int width, int height) {
			super.size(width, height);
			this.initialWidth = width;
			this.initialHeight = height;
			this.x2 = width;
			this.y2 = height;
			
			return this;
		}
		
		@Override
		public ResizableButton.Builder bounds(int x, int y, int width, int height) {
			return this.pos(x, y).size(width, height);
		}
		
		@Override
		public ResizableButton build() {
			return new ResizableButton(this);
		}
	}
}
