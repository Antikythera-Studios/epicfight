package yesman.epicfight.client.gui.datapack.widgets;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;

/// A button that draws itself with the datapack editor textures.
public class EditorButton extends Button {
	// Reads the builder's widened fields: vanilla has no Button(Builder) constructor nor
	// Builder#build(Function); those are NeoForge patches. Call sites use
	// new EditorButton(Button.builder(...)...) instead of .build(EditorButton::new).
	public EditorButton(Button.Builder builder) {
		super(builder.x, builder.y, builder.width, builder.height, builder.message, builder.onPress, builder.createNarration);
		this.setTooltip(builder.tooltip);
	}
	
	@Override
	public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
		EditorTextures.button(guiGraphics, this);
	}
}
