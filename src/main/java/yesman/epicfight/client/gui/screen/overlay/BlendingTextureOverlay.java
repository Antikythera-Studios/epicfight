package yesman.epicfight.client.gui.screen.overlay;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import yesman.epicfight.client.gui.CombatHudGraphics;

public class BlendingTextureOverlay extends OverlayManager.Overlay {
    public final Identifier texture;
    private boolean alive = true;

    public BlendingTextureOverlay(Identifier texture) {
        this.texture = texture;
    }

    public void remove() {
        this.alive = false;
    }

    @Override
    public boolean render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        if (this.alive && CombatHudGraphics.hasTexture(this.texture)) {
            graphics.blit(GuiPipeline.TEXTURED, this.texture, 0, 0, 0, 0,
                graphics.guiWidth(), graphics.guiHeight(), 1, 1, 1, 1);
        }

        return !this.alive;
    }
}
