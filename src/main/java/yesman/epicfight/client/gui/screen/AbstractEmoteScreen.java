package yesman.epicfight.client.gui.screen;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import yesman.epicfight.client.gui.widgets.EmoteWheelButton;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.main.EpicFightMod;
import yesman.epicfight.world.capabilities.emote.PlayerEmoteSlots;

/// Shows the emotes of a player as a wheel with numbered pages
public abstract class AbstractEmoteScreen extends Screen {
	protected static final int MARGIN = 10;
	protected static final int TOP = 25;
	
	protected final LocalPlayerPatch playerpatch;
	protected final PlayerEmoteSlots emoteSlots = new PlayerEmoteSlots();
	protected final List<EmoteWheelButton> wheelButtons = new ArrayList<>();
	protected int page;
	
	protected AbstractEmoteScreen(LocalPlayerPatch playerpatch, Component title) {
		super(title);
		this.playerpatch = playerpatch;
		this.emoteSlots.copyFrom(playerpatch.getEmoteSlots());
	}
	
	protected abstract int getWheelCenterX();
	
	protected abstract void onWheelButtonPress(EmoteWheelButton button);
	
	protected int getWheelCenterY() {
		return this.height / 2;
	}
	
	@Override
	protected void init() {
		this.destroyWheelButtons();
		
		for (int i = 0; i < this.emoteSlots.tabs(); i++) {
			int tab = i;
			this.addRenderableWidget(new TabButton(i, Component.literal(String.valueOf(i + 1)), button -> this.openPage(tab)));
		}
		
		for (int i = 0; i < PlayerEmoteSlots.EMOTES_PER_PAGE; i++) {
			EmoteWheelButton button = new EmoteWheelButton(this.getWheelCenterX(), this.getWheelCenterY(), i, this.playerpatch.getOriginal(), this::onWheelButtonPress);
			this.wheelButtons.add(this.addRenderableWidget(button));
		}
		
		this.openPage(this.page);
	}
	
	protected void openPage(int page) {
		this.page = page;
		this.wheelButtons.forEach(button -> button.setEmote(this.emoteSlots.getEmote(page, button.getSlot())));
	}
	
	@Override
	public void tick() {
		this.wheelButtons.forEach(EmoteWheelButton::tick);
	}
	
	@Override
	public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
		super.render(guiGraphics, mouseX, mouseY, partialTick);
		
		this.wheelButtons.stream().filter(button -> button.active && button.isHoveredOrFocused()).findFirst().ifPresent(button ->
			guiGraphics.drawCenteredString(this.font, button.getMessage(), this.getWheelCenterX(), this.getWheelCenterY() - 4, 0xFFFFFFFF)
		);
	}
	
	@Override
	public void removed() {
		this.destroyWheelButtons();
	}
	
	@Override
	public boolean isPauseScreen() {
		return false;
	}
	
	private void destroyWheelButtons() {
		this.wheelButtons.forEach(EmoteWheelButton::destroy);
		this.wheelButtons.clear();
	}
	
	protected class TabButton extends Button {
		private static final int WIDTH = 15;
		private static final int HEIGHT = 12;
		
		private final int index;
		
		protected TabButton(int index, Component message, OnPress onPress) {
			super(MARGIN + index * (WIDTH + 2), TOP, WIDTH, HEIGHT, message, onPress, DEFAULT_NARRATION);
			this.index = index;
		}
		
		@Override
		protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
			String state = !this.active ? "_disabled" : this.isHoveredOrFocused() || this.index == page ? "_highlighted" : "";
			RenderSystem.enableBlend();
			guiGraphics.blit(EpicFightMod.identifier("textures/gui/widget/numbered_tab_button" + state + ".png"), this.getX(), this.getY(), 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
			RenderSystem.disableBlend();
			guiGraphics.drawString(font, this.getMessage(), this.getX() + (WIDTH - font.width(this.getMessage()) + 1) / 2, this.getY() + 2, this.active ? 0xFFFFFFFF : 0xFFB6B6B6, false);
		}
	}
}
