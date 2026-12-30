package yesman.epicfight.client.gui.datapack.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiPipeline;

final class DatapackEditorFrame {
    private DatapackEditorFrame() {}

    static void extractForm(GuiGraphicsExtractor graphics, int width, int height) {
        int header = 32;
        int footer = Math.max(header, height - 45);
        graphics.fill(0, header, width, footer, 0xCC111111);
        graphics.blit(GuiPipeline.TEXTURED, Screen.HEADER_SEPARATOR, 0, header, 0, 0, width, 2, 32, 2);
        graphics.blit(GuiPipeline.TEXTURED, Screen.FOOTER_SEPARATOR, 0, footer, 0, 0, width, 2, 32, 2);
    }
}
