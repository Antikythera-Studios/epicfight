package yesman.epicfight.client.gui.screen.config;

import java.util.Set;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import yesman.epicfight.config.ClientConfig;
import yesman.epicfight.main.EpicFightMod;

/// Chooses the items that move the TPS camera to the side and those that keep it centered.
public class CameraOffsetItemsScreen extends ItemsPreferenceScreen {
	private static final Component RESET = Component.translatable(EpicFightMod.format("gui.%s.camera_offset_items.reset"));
	private static final Component RESET_TOOLTIP = Component.translatable(EpicFightMod.format("gui.%s.camera_offset_items.reset.tooltip"));
	
	public CameraOffsetItemsScreen(Screen parentScreen) {
		super(parentScreen, "configuration.camera_offset_items", "camera_offset", "camera_centered");
		
		this.sortItems(item -> !ClientConfig.centeredCameraItems.contains(item));
	}
	
	@Override
	protected void save(Set<Item> leftItems, Set<Item> rightItems) {
		ClientConfig.centeredCameraItems = Set.copyOf(rightItems);
	}
	
	@Override
	protected void reset() {
		this.sortItems(item -> true);
	}
	
	@Override
	protected Component getResetLabel() {
		return RESET;
	}
	
	@Override
	protected Component getResetTooltip() {
		return RESET_TOOLTIP;
	}
}
