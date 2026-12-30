package yesman.epicfight.epicskins.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import yesman.epicfight.client.gui.datapack.screen.MessageScreen;

public class AwaitIconMessageScreen extends MessageScreen<Object> {
	int tickCount;
	
	public AwaitIconMessageScreen(String title, String message, Screen parentScreen, int width, int height) {
		super(title, message, parentScreen, null, width, height);
	}
	
	@Override
	public void extractRenderState(GuiGraphicsExtractor guiGraphics) {
	    int mouseX = guiGraphics.mouseX(), mouseY = guiGraphics.mouseY();
	    float partialTick = guiGraphics.partialTicks();
		super.extractRenderState(guiGraphics);
		
		guiGraphics.pose().pushMatrix();
		
		guiGraphics.pose().translate(this.width / 2, this.height / 2 + 8);
		
		for (int i = 0; i < 12; i++) {
			int mod = (i * 21 + this.tickCount) % 256;
			int color = ((mod << 16) | (mod << 8) | (mod << 0)) | 254 << 24;
			
			guiGraphics.pose().pushMatrix();
			guiGraphics.pose().rotate((float) (-Math.PI * i / 6));
			guiGraphics.pose().translate(-1, 0);
			guiGraphics.fill(0, 11, 2, 18, color);
			guiGraphics.pose().popMatrix();
		}
		
		guiGraphics.pose().popMatrix();
		this.tickCount+=3;
	}
}
