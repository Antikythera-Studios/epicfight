package yesman.epicfight.client.gui.datapack.widgets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.TabButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import yesman.epicfight.main.EpicFightMod;

/// Draws the datapack editor from its texture sheets.
@OnlyIn(Dist.CLIENT)
public final class EditorTextures {
	public static final ResourceLocation WIDGETS = EpicFightMod.identifier("textures/gui/datapack/widgets.png");
	public static final ResourceLocation BACKGROUND = EpicFightMod.identifier("textures/gui/datapack/background.png");
	
	public static final int ROW_NORMAL = 0;
	public static final int ROW_SELECTED = 1;
	public static final int ROW_HOVERED = 2;
	
	private EditorTextures() {
	}
	
	public static void background(GuiGraphics guiGraphics, int x, int y, int width, int height) {
		guiGraphics.blit(BACKGROUND, x, y, x, y, width, height, 32, 32);
	}
	
	/// Draws a header with a title, a body panel and a footer.
	public static void titledBackground(GuiGraphics guiGraphics, Screen screen, int top, int bottom) {
		background(guiGraphics, 0, 0, screen.width, screen.height);
		panel(guiGraphics, -3, top - 3, screen.width + 6, bottom - top + 6);
		guiGraphics.drawString(screen.getMinecraft().font, screen.getTitle(), 20, 12, 16777215);
	}
	
	public static void panel(GuiGraphics guiGraphics, int x, int y, int width, int height) {
		nineSliced(guiGraphics, x, y, width, height, 4, 32, 32, 0, 0);
	}
	
	/// Draws the inset box behind an input, one pixel larger than the input on each side.
	public static void field(GuiGraphics guiGraphics, int x, int y, int width, int height, boolean active, boolean focused) {
		nineSliced(guiGraphics, x - 1, y - 1, width + 2, height + 2, 2, 32, 32, focused ? 64 : active ? 32 : 96, 0);
	}
	
	public static void row(GuiGraphics guiGraphics, int x, int y, int width, int height, int state) {
		nineSliced(guiGraphics, x, y, width, height, 2, 64, 20, 64, 32 + 20 * state);
	}
	
	public static void button(GuiGraphics guiGraphics, AbstractButton button) {
		int v = !button.active ? 72 : button.isHoveredOrFocused() ? 52 : 32;
		
		nineSliced(guiGraphics, button.getX(), button.getY(), button.getWidth(), button.getHeight(), 3, 64, 20, 0, v);
		button.renderString(guiGraphics, Minecraft.getInstance().font, button.getFGColor() | 0xFF000000);
	}
	
	public static void checkBox(GuiGraphics guiGraphics, int x, int y, int size, boolean checked, boolean active, boolean focused) {
		guiGraphics.blit(WIDGETS, x, y, size, size, checked ? 154 : 144, !active ? 20 : focused ? 10 : 0, 10, 10, 256, 256);
	}
	
	public static void arrow(GuiGraphics guiGraphics, int x, int y, boolean active) {
		guiGraphics.blit(WIDGETS, x, y, active ? 168 : 176, 0, 7, 4);
	}
	
	public static void magnifier(GuiGraphics guiGraphics, int x, int y, boolean active) {
		guiGraphics.blit(WIDGETS, x, y, active ? 168 : 178, 8, 9, 9);
	}
	
	public static void dropZone(GuiGraphics guiGraphics, int x, int y, int width, int height, boolean highlighted) {
		nineSliced(guiGraphics, x, y, width, height, 4, 32, 32, highlighted ? 224 : 192, 0);
	}
	
	public static void dropIcon(GuiGraphics guiGraphics, int x, int y, boolean highlighted) {
		guiGraphics.blit(WIDGETS, x, y, highlighted ? 204 : 192, 32, 11, 11);
	}
	
	public static void separator(GuiGraphics guiGraphics, int x, int y, int width) {
		repeating(guiGraphics, x, y, width, 2, 32, 124, 32, 2);
	}
	
	/// Draws a six pixels wide scroll bar at the place vanilla lists handle it.
	public static void scrollBar(GuiGraphics guiGraphics, int x, int top, int bottom, double scrollAmount, int maxScroll) {
		if (maxScroll <= 0) {
			return;
		}
		
		int height = bottom - top;
		int thumbHeight = Mth.clamp(height * height / (height + maxScroll), 32, height - 8);
		int thumbTop = Math.max((int)scrollAmount * (height - thumbHeight) / maxScroll + top, top);
		
		nineSliced(guiGraphics, x, top, 6, height, 1, 6, 32, 128, 0);
		nineSliced(guiGraphics, x, thumbTop, 6, thumbHeight, 2, 6, 32, 134, 0);
	}
	
	public static void tabs(GuiGraphics guiGraphics, TabNavigationBar tabNavigationBar, int width) {
		background(guiGraphics, 0, 0, width, 24);
		
		for (GuiEventListener listener : tabNavigationBar.children()) {
			if (listener instanceof TabButton tab) {
				int u = tab.isSelected() ? 64 : tab.isHoveredOrFocused() ? 128 : 0;
				
				nineSliced(guiGraphics, tab.getX(), tab.getY(), tab.getWidth(), tab.getHeight(), 3, 6, 3, 1, 64, 24, u, 96);
				tab.renderString(guiGraphics, Minecraft.getInstance().font, tab.isSelected() ? -1 : 0xFFB0B0B8);
			}
		}
	}
	
	private static void nineSliced(GuiGraphics guiGraphics, int x, int y, int width, int height, int slice, int uWidth, int vHeight, int u, int v) {
		nineSliced(guiGraphics, x, y, width, height, slice, slice, slice, slice, uWidth, vHeight, u, v);
	}
	
	/// Draws the corners as they are and tiles the edges and the center, so the borders keep their size at any size.
	private static void nineSliced(GuiGraphics guiGraphics, int x, int y, int width, int height, int left, int top, int right, int bottom, int uWidth, int vHeight, int u, int v) {
		left = Math.min(left, width / 2);
		right = Math.min(right, width / 2);
		top = Math.min(top, height / 2);
		bottom = Math.min(bottom, height / 2);
		int innerWidth = width - left - right;
		int innerHeight = height - top - bottom;
		int innerU = uWidth - left - right;
		int innerV = vHeight - top - bottom;
		
		guiGraphics.blit(WIDGETS, x, y, u, v, left, top);
		repeating(guiGraphics, x + left, y, innerWidth, top, u + left, v, innerU, top);
		guiGraphics.blit(WIDGETS, x + width - right, y, u + uWidth - right, v, right, top);
		
		repeating(guiGraphics, x, y + top, left, innerHeight, u, v + top, left, innerV);
		repeating(guiGraphics, x + left, y + top, innerWidth, innerHeight, u + left, v + top, innerU, innerV);
		repeating(guiGraphics, x + width - right, y + top, right, innerHeight, u + uWidth - right, v + top, right, innerV);
		
		guiGraphics.blit(WIDGETS, x, y + height - bottom, u, v + vHeight - bottom, left, bottom);
		repeating(guiGraphics, x + left, y + height - bottom, innerWidth, bottom, u + left, v + vHeight - bottom, innerU, bottom);
		guiGraphics.blit(WIDGETS, x + width - right, y + height - bottom, u + uWidth - right, v + vHeight - bottom, right, bottom);
	}
	
	/// Fills the area with copies of the texture region, cutting the last copy on each axis to fit.
	private static void repeating(GuiGraphics guiGraphics, int x, int y, int width, int height, int u, int v, int uWidth, int vHeight) {
		if (width <= 0 || height <= 0 || uWidth <= 0 || vHeight <= 0) {
			return;
		}
		
		for (int drawnX = 0; drawnX < width; drawnX += uWidth) {
			int sliceWidth = Math.min(uWidth, width - drawnX);
			
			for (int drawnY = 0; drawnY < height; drawnY += vHeight) {
				guiGraphics.blit(WIDGETS, x + drawnX, y + drawnY, u, v, sliceWidth, Math.min(vHeight, height - drawnY));
			}
		}
	}
}
