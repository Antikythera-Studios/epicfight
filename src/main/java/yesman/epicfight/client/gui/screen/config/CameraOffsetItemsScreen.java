package yesman.epicfight.client.gui.screen.config;

import java.util.Set;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import yesman.epicfight.config.ClientConfig;
import yesman.epicfight.generated.LangKeys;

/// Chooses the items that move the TPS camera to the side and those that keep it centered.
public class CameraOffsetItemsScreen extends ItemsPreferenceScreen {
	public CameraOffsetItemsScreen(Screen parentScreen) {
		super(
			parentScreen,
			Component.translatable(LangKeys.GUI_TITLE_SETTINGS_CAMERA_CAMERA_OFFSET_ITEMS),
			Component.translatable(LangKeys.GUI_WIDGET_SETTINGS_CAMERA_CAMERA_OFFSET_ITEMS_OFFSET),
			Component.translatable(LangKeys.GUI_TOOLTIP_SETTINGS_CAMERA_CAMERA_OFFSET_ITEMS_OFFSET),
			Component.translatable(LangKeys.GUI_WIDGET_SETTINGS_CAMERA_CAMERA_OFFSET_ITEMS_CENTERED),
			Component.translatable(LangKeys.GUI_TOOLTIP_SETTINGS_CAMERA_CAMERA_OFFSET_ITEMS_CENTERED)
		);
		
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
		return Component.translatable(LangKeys.GUI_WIDGET_SETTINGS_CAMERA_CAMERA_OFFSET_ITEMS_RESET);
	}
	
	@Override
	protected Component getResetTooltip() {
		return Component.translatable(LangKeys.GUI_TOOLTIP_SETTINGS_CAMERA_CAMERA_OFFSET_ITEMS_RESET);
	}
}
