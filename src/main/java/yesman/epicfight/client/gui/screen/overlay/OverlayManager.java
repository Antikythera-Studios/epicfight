package yesman.epicfight.client.gui.screen.overlay;

import java.util.Map;

import com.google.common.collect.Maps;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class OverlayManager {
	private Map<String, OverlayManager.Overlay> overlays = Maps.newHashMap();
	private float modifiedGamma;
	private boolean isGammaChanged;

	public void renderTick(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		this.isGammaChanged = false;
		this.overlays.entrySet().removeIf((entry) -> entry.getValue().render(graphics, delta));
	}
	
	public void remove(String overlayId) {
		this.overlays.remove(overlayId);
	}
	
	public void setModifiedGamma(float gamma) {
        this.isGammaChanged = true;
        this.modifiedGamma = gamma;
    }

    public float effectGamma(float baseGamma) {
        return this.isGammaChanged ? this.modifiedGamma : baseGamma;
    }

	public boolean isGammaChanged() {
		return this.isGammaChanged;
	}

	public void blendingTexture(String overlayId, Identifier texture) {
		if (!Minecraft.getInstance().gui.hud.isHidden()) {
			this.overlays.put(overlayId, new BlendingTextureOverlay(texture));
		}
	}
	
	public void flickering(String overlayId, float deltaTime, float strength) {
		if (!Minecraft.getInstance().gui.hud.isHidden()) {
			this.overlays.put(overlayId, new FlickeringOverlay(deltaTime, strength));
		}
	}
	
	public abstract static class Overlay {
		public abstract boolean render(GuiGraphicsExtractor graphics, DeltaTracker delta);
	}
}
