package yesman.epicfight.client.gui.screen;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import yesman.epicfight.client.gui.datapack.screen.MessageScreen;
import yesman.epicfight.client.gui.datapack.widgets.ModelPreviewer;
import yesman.epicfight.client.gui.widgets.EmoteWheelButton;
import yesman.epicfight.client.online.cosmetics.Emote;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.generated.LangKeys;
import yesman.epicfight.network.EpicFightNetworkManager;
import yesman.epicfight.network.client.CPSyncEmoteSlots;
import yesman.epicfight.world.capabilities.emote.PlayerEmoteSlots;

/// Lets players choose which emotes are in their emote wheel
public class EmoteEditScreen extends AbstractEmoteScreen {
	private static final int LIST_LEFT = 200;
	private static final int PREVIEW_WIDTH = 100;
	private static final int BOTTOM = 35;
	
	private ModelPreviewer preview;
	private int selectedSlot;
	private boolean edited;
	
	public EmoteEditScreen(LocalPlayerPatch playerpatch) {
		super(playerpatch, Component.translatable(LangKeys.GUI_TITLE_EMOTE_SETTINGS));
	}
	
	@Override
	protected void init() {
		super.init();
		
		this.addRenderableWidget(new TabButton(this.emoteSlots.tabs(), Component.literal("+"), button -> {
			this.emoteSlots.addPage();
			this.page = this.emoteSlots.tabs() - 1;
			this.edited = true;
			this.rebuildWidgets();
		})).active = this.emoteSlots.tabs() < PlayerEmoteSlots.MAX_PAGES;
		
		this.addRenderableWidget(new TabButton(this.emoteSlots.tabs() + 1, Component.literal("-"), button -> {
			this.emoteSlots.removePage(this.page);
			this.page = Math.min(this.page, this.emoteSlots.tabs() - 1);
			this.edited = true;
			this.rebuildWidgets();
		})).active = this.emoteSlots.tabs() > 1;
		
		this.destroyPreview();
		this.preview = EmoteWheelButton.createPreviewer(this.playerpatch.getOriginal(), this.width - MARGIN - PREVIEW_WIDTH, TOP, PREVIEW_WIDTH, this.height - TOP - BOTTOM);
		this.addRenderableWidget(this.preview);
		this.addRenderableWidget(new EmoteList());
		
		this.addRenderableWidget(Button.builder(Component.translatable(LangKeys.GUI_SAVE), button -> this.save()).bounds(this.width - 180, this.height - 28, 80, 20).build());
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> this.onClose()).bounds(this.width - 90, this.height - 28, 80, 20).build());
	}
	
	@Override
	protected int getWheelCenterX() {
		return MARGIN + (LIST_LEFT - MARGIN * 2) / 2;
	}
	
	@Override
	protected void onWheelButtonPress(EmoteWheelButton button) {
		this.selectedSlot = button.getSlot();
	}
	
	@Override
	public void tick() {
		super.tick();
		this.preview._tick();
	}
	
	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (keyCode == GLFW.GLFW_KEY_DELETE) {
			this.putEmote(null);
			return true;
		}
		
		return super.keyPressed(keyCode, scanCode, modifiers);
	}
	
	@Override
	public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
		this.renderBackground(guiGraphics);
		super.render(guiGraphics, mouseX, mouseY, partialTick);
		
		EmoteWheelButton selected = this.wheelButtons.get(this.selectedSlot);
		guiGraphics.renderOutline(selected.getX() - 2, selected.getY(), selected.getWidth() + 3, selected.getHeight() + 2, 0xFFFFFFFF);
		guiGraphics.drawString(this.font, this.title, MARGIN, 8, 0xFFFFFFFF);
	}
	
	@Override
	public void onClose() {
		if (this.edited) {
			this.minecraft.setScreen(new MessageScreen<>("", Component.translatable(LangKeys.GUI_MESSAGE_SETTINGS_DISCARD_CHANGES_NOTIFICATION), this, button -> {
				this.removed();
				this.openWheel();
			}, button -> this.minecraft.setScreen(this), 180, 60).autoCalculateHeight());
		} else {
			this.openWheel();
		}
	}
	
	@Override
	public void removed() {
		super.removed();
		this.destroyPreview();
	}
	
	private void destroyPreview() {
		if (this.preview != null) {
			this.preview.onDestroy();
			this.preview = null;
		}
	}
	
	private void save() {
		this.playerpatch.getEmoteSlots().copyFrom(this.emoteSlots);
		EpicFightNetworkManager.sendToServer(new CPSyncEmoteSlots(this.emoteSlots));
		this.openWheel();
	}
	
	private void openWheel() {
		this.minecraft.setScreen(new EmoteWheelScreen(this.playerpatch, false));
	}
	
	private void putEmote(@Nullable Holder.Reference<Emote> emote) {
		this.emoteSlots.setEmote(this.page, this.selectedSlot, emote);
		this.wheelButtons.get(this.selectedSlot).setEmote(emote);
		this.edited = true;
	}
	
	private class EmoteList extends ObjectSelectionList<EmoteList.Entry> {
		private EmoteList() {
			super(EmoteEditScreen.this.minecraft, EmoteEditScreen.this.width - LIST_LEFT - PREVIEW_WIDTH - MARGIN * 2, EmoteEditScreen.this.height, TOP, EmoteEditScreen.this.height - BOTTOM, 18);
			
			this.setLeftPos(LIST_LEFT);
			this.setRenderBackground(false);
			this.setRenderTopAndBottom(false);
			
			playerpatch.getOriginal().level().registryAccess().lookupOrThrow(Emote.REGISTRY_KEY).listElements()
				.filter(emote -> emote.value().animation() != null)
				.forEach(emote -> this.addEntry(new Entry(emote)));
		}
		
		@Override
		public int getRowWidth() {
			return this.width - 12;
		}
		
		@Override
		protected int getScrollbarPosition() {
			return this.getRight() - 6;
		}
		
		private class Entry extends ObjectSelectionList.Entry<Entry> {
			private final Holder.Reference<Emote> emote;
			
			private Entry(Holder.Reference<Emote> emote) {
				this.emote = emote;
			}
			
			@Override
			public boolean mouseClicked(double mouseX, double mouseY, int button) {
				this.pick();
				return true;
			}
			
			@Override
			public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
				if (CommonInputs.selected(keyCode)) {
					this.pick();
					return true;
				}
				
				return false;
			}
			
			private void pick() {
				putEmote(this.emote);
				EmoteWheelButton.preview(preview, this.emote.value());
			}
			
			@Override
			public Component getNarration() {
				return Component.translatable("narrator.select", Component.translatable(this.emote.value().title()));
			}
			
			@Override
			public void render(GuiGraphics guiGraphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovered, float partialTick) {
				guiGraphics.drawString(font, Component.translatable(this.emote.value().title()), left + 3, top + (height - font.lineHeight) / 2 + 1, hovered ? 0xFFFFFFA0 : 0xFFFFFFFF);
			}
		}
	}
}
