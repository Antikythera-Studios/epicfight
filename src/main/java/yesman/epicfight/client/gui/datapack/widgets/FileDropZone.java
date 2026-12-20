package yesman.epicfight.client.gui.datapack.widgets;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/// Marks a screen that accepts dropped files. Lights up while another window is in use, as when files are being dragged.
@OnlyIn(Dist.CLIENT)
public class FileDropZone extends AbstractWidget {
	public static final int HEIGHT = 28;
	
	private static final int ICON_SIZE = 11;
	private static final int PADDING = 8;
	
	/// Reads the texts from the lang key and its `.tooltip`.
	public FileDropZone(int x, int y, int width, String langKey) {
		super(x, y, width, HEIGHT, Component.translatable(langKey));
		
		this.active = false;
		this.setTooltip(Tooltip.create(Component.translatable(langKey + ".tooltip")));
	}
	
	@Override
	protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
		Minecraft minecraft = Minecraft.getInstance();
		Font font = minecraft.font;
		boolean highlighted = this.isHovered() || !minecraft.isWindowActive();
		int textX = this.getX() + PADDING + ICON_SIZE + 6;
		List<FormattedCharSequence> lines = font.split(this.getMessage(), this.getX() + this.width - PADDING - textX);
		int textY = this.getY() + (this.height - lines.size() * 10) / 2 + 1;
		
		EditorTextures.dropZone(guiGraphics, this.getX(), this.getY(), this.width, this.height, highlighted);
		EditorTextures.dropIcon(guiGraphics, this.getX() + PADDING, this.getY() + (this.height - ICON_SIZE) / 2, highlighted);
		
		for (FormattedCharSequence line : lines) {
			guiGraphics.drawString(font, line, textX, textY, highlighted ? 0xFFFFFF : 0xC8C8CE);
			textY += 10;
		}
	}
	
	@Override
	protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
		this.defaultButtonNarrationText(narrationElementOutput);
	}
}
