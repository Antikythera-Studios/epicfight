package yesman.epicfight.client.gui.datapack.widgets;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/// A button that draws itself with the datapack editor textures.
@OnlyIn(Dist.CLIENT)
public class EditorButton extends Button {
	public EditorButton(Button.Builder builder) {
		super(builder);
	}
	
	@Override
	public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
		EditorTextures.button(guiGraphics, this);
	}
}
