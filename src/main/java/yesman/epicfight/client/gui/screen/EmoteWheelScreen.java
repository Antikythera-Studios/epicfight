package yesman.epicfight.client.gui.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import yesman.epicfight.api.client.input.InputManager;
import yesman.epicfight.api.client.input.action.EpicFightInputAction;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.client.gui.widgets.EmoteWheelButton;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.generated.LangKeys;

public class EmoteWheelScreen extends AbstractEmoteScreen {
	private static final int OPENING_TICKS = 6;
	
	private final boolean closeOnRelease;
	private int ticks;
	
	/// @param closeOnRelease plays the hovered emote once the emote key is released
	public EmoteWheelScreen(LocalPlayerPatch playerpatch, boolean closeOnRelease) {
		super(playerpatch, Component.translatable(LangKeys.KEY_EMOTE));
		this.closeOnRelease = closeOnRelease;
	}
	
	@Override
	public void added() {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.SPYGLASS_USE, 1.0F, 5.0F));
	}
	
	@Override
	protected void init() {
		super.init();
		
		this.addRenderableWidget(
			Button.builder(Component.translatable(LangKeys.GUI_MESSAGE_EMOTE_EDIT), button -> this.minecraft.setScreen(new EmoteEditScreen(this.playerpatch)))
				.bounds(this.width - MARGIN - 80, TOP, 80, 20)
				.build()
		);
	}
	
	@Override
	protected int getWheelCenterX() {
		return this.width / 2;
	}
	
	@Override
	protected void openPage(int page) {
		super.openPage(page);
		this.wheelButtons.forEach(button -> button.active = button.getEmote() != null);
	}
	
	@Override
	protected void onWheelButtonPress(EmoteWheelButton button) {
		if (!this.playerpatch.getEntityState().inaction()) {
			this.playerpatch.playAnimationInClientSide(button.getEmote().value().animation(), 0.0F);
		}
		
		this.onClose();
	}
	
	@Override
	public void tick() {
		super.tick();
		this.ticks++;
		
		// Checked every tick since the key can be released before the screen starts to receive key events
		if (this.closeOnRelease && !InputManager.isActionPhysicallyActive(EpicFightInputAction.OPEN_EMOTE_WHEEL_SCREEN)) {
			this.wheelButtons.stream().filter(button -> button.active && button.isHoveredOrFocused()).findFirst().ifPresentOrElse(this::onWheelButtonPress, this::onClose);
		}
	}
	
	@Override
	public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
		float progress = MathUtils.bezierCurve(Math.min(this.ticks + partialTick, OPENING_TICKS) / OPENING_TICKS);
		int shade = (int)(progress * this.height / 3);
		guiGraphics.fillGradient(0, 0, this.width, shade, 0xFF0A0A0A, 0x00000000);
		guiGraphics.fillGradient(0, this.height - shade, this.width, this.height, 0x00000000, 0xFF0A0A0A);
		
		guiGraphics.pose().pushPose();
		guiGraphics.pose().translate(this.getWheelCenterX(), this.getWheelCenterY(), 0.0F);
		guiGraphics.pose().scale(progress, progress, 1.0F);
		guiGraphics.pose().translate(-this.getWheelCenterX(), -this.getWheelCenterY(), 0.0F);
		super.render(guiGraphics, mouseX, mouseY, partialTick);
		guiGraphics.pose().popPose();
	}
}
