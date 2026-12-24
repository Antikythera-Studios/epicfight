package yesman.epicfight.api.client.neoevent;

import net.neoforged.bus.api.Event;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/// Kept so addons made for older versions still work, new ones use [EpicFightClientEventHooks.Render#VALIDATE_PLAYER_MODEL_TO_RENDER].
@Deprecated
public class RenderEpicFightPlayerEvent extends Event {
	private final PlayerPatch<?> playerpatch;
	private final boolean shouldRenderOriginal;
	private boolean shouldRender;
	
	public RenderEpicFightPlayerEvent(PlayerPatch<?> playerpatch, boolean shouldRenderOriginal) {
		this.playerpatch = playerpatch;
		this.shouldRenderOriginal = shouldRenderOriginal;
		this.shouldRender = shouldRenderOriginal;
	}
	
	public boolean getShouldRenderOriginal() {
		return this.shouldRenderOriginal;
	}
	
	public boolean shouldRender() {
		return this.shouldRender;
	}
	
	public void setShouldRender(boolean shouldRender) {
		this.shouldRender = shouldRender;
	}
	
	public PlayerPatch<?> getPlayerPatch() {
		return this.playerpatch;
	}
}
