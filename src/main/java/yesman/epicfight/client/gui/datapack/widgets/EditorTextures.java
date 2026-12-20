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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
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
		guiGraphics.blitNineSliced(WIDGETS, x, y, width, height, 4, 32, 32, 0, 0);
	}
	
	/// Draws the inset box behind an input, one pixel larger than the input on each side.
	public static void field(GuiGraphics guiGraphics, int x, int y, int width, int height, boolean active, boolean focused) {
		guiGraphics.blitNineSliced(WIDGETS, x - 1, y - 1, width + 2, height + 2, 2, 32, 32, focused ? 64 : active ? 32 : 96, 0);
	}
	
	public static void row(GuiGraphics guiGraphics, int x, int y, int width, int height, int state) {
		guiGraphics.blitNineSliced(WIDGETS, x, y, width, height, 2, 64, 20, 64, 32 + 20 * state);
	}
	
	public static void button(GuiGraphics guiGraphics, AbstractButton button) {
		int v = !button.active ? 72 : button.isHoveredOrFocused() ? 52 : 32;
		
		guiGraphics.blitNineSliced(WIDGETS, button.getX(), button.getY(), button.getWidth(), button.getHeight(), 3, 64, 20, 0, v);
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
		guiGraphics.blitNineSliced(WIDGETS, x, y, width, height, 4, 32, 32, highlighted ? 224 : 192, 0);
	}
	
	public static void dropIcon(GuiGraphics guiGraphics, int x, int y, boolean highlighted) {
		guiGraphics.blit(WIDGETS, x, y, highlighted ? 204 : 192, 32, 11, 11);
	}
	
	public static void separator(GuiGraphics guiGraphics, int x, int y, int width) {
		guiGraphics.blitRepeating(WIDGETS, x, y, width, 2, 32, 124, 32, 2);
	}
	
	/// Draws a six pixels wide scroll bar at the place vanilla lists handle it.
	public static void scrollBar(GuiGraphics guiGraphics, int x, int top, int bottom, double scrollAmount, int maxScroll) {
		if (maxScroll <= 0) {
			return;
		}
		
		int height = bottom - top;
		int thumbHeight = Mth.clamp(height * height / (height + maxScroll), 32, height - 8);
		int thumbTop = Math.max((int)scrollAmount * (height - thumbHeight) / maxScroll + top, top);
		
		guiGraphics.blitNineSliced(WIDGETS, x, top, 6, height, 1, 6, 32, 128, 0);
		guiGraphics.blitNineSliced(WIDGETS, x, thumbTop, 6, thumbHeight, 2, 6, 32, 134, 0);
	}
	
	public static void tabs(GuiGraphics guiGraphics, TabNavigationBar tabNavigationBar, int width) {
		background(guiGraphics, 0, 0, width, 24);
		
		for (GuiEventListener listener : tabNavigationBar.children()) {
			if (listener instanceof TabButton tab) {
				int u = tab.isSelected() ? 64 : tab.isHoveredOrFocused() ? 128 : 0;
				
				guiGraphics.blitNineSliced(WIDGETS, tab.getX(), tab.getY(), tab.getWidth(), tab.getHeight(), 3, 6, 3, 1, 64, 24, u, 96);
				tab.renderString(guiGraphics, Minecraft.getInstance().font, tab.isSelected() ? -1 : 0xFFB0B0B8);
			}
		}
	}
}
