package yesman.epicfight.client.gui.widgets;

import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.utils.math.Vec4f;
import yesman.epicfight.client.gui.datapack.widgets.ModelPreviewer;
import yesman.epicfight.client.gui.datapack.widgets.ResizableComponent.HorizontalSizing;
import yesman.epicfight.client.gui.datapack.widgets.ResizableComponent.VerticalSizing;
import yesman.epicfight.client.online.cosmetics.Emote;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.gameasset.EpicFightSounds;
import yesman.epicfight.main.EpicFightMod;

/// One of the six pieces of the emote wheel, previews its emote while hovered
public class EmoteWheelButton extends AbstractButton {
	public static final int WIDTH = 45;
	public static final int HEIGHT = 54;
	
	private static final int[] X_OFFSETS = { -51, 1, 53, 53, 1, -51 };
	private static final int[] Y_OFFSETS = { -29, -61, -29, 29, 61, 29 };
	private static final int TEXTURE_WIDTH = 61;
	private static final int TEXTURE_MARGIN = 9;
	
	private final ModelPreviewer modelPreviewer;
	private final Consumer<EmoteWheelButton> onPress;
	private final int slot;
	@Nullable
	private Holder.Reference<Emote> emote;
	private boolean wasHighlighted;
	
	public EmoteWheelButton(int centerX, int centerY, int slot, AbstractClientPlayer player, Consumer<EmoteWheelButton> onPress) {
		super(centerX + X_OFFSETS[slot] - WIDTH / 2, centerY + Y_OFFSETS[slot] - HEIGHT / 2, WIDTH, HEIGHT, Component.empty());
		
		this.slot = slot;
		this.onPress = onPress;
		this.modelPreviewer = createPreviewer(player, this.getX() - 2, this.getY(), WIDTH + 2, HEIGHT);
	}
	
	/// Creates a transparent previewer that shows the player
	public static ModelPreviewer createPreviewer(AbstractClientPlayer player, int x, int y, int width, int height) {
		ModelPreviewer modelPreviewer = new ModelPreviewer(x, width, y, height, HorizontalSizing.LEFT_WIDTH, VerticalSizing.TOP_HEIGHT, Armatures.BIPED, "slim".equals(player.getModelName()) ? Meshes.ALEX : Meshes.BIPED);
		modelPreviewer.setBackgroundClearColor(new Vec4f(0.0F, 0.0F, 0.0F, 0.0F));
		modelPreviewer.setFigureTexture(player.getSkinTextureLocation());
		return modelPreviewer;
	}
	
	/// Plays the emote in the previewer from the angle the emote defines
	public static void preview(ModelPreviewer modelPreviewer, Emote emote) {
		Emote.PreviewCameraTransform camera = emote.previewCameraTransform();
		modelPreviewer.setCameraTransform(camera.zoom(), camera.xRot(), camera.yRot(), camera.xMove(), camera.yMove());
		modelPreviewer.clearAnimations();
		modelPreviewer.addAnimationToPlay(emote.animation());
	}
	
	public int getSlot() {
		return this.slot;
	}
	
	@Nullable
	public Holder.Reference<Emote> getEmote() {
		return this.emote;
	}
	
	/// Emotes without an animation on this client are left out
	public void setEmote(@Nullable Holder.Reference<Emote> emote) {
		this.emote = emote != null && emote.value().animation() != null ? emote : null;
		this.setMessage(this.emote == null ? Component.empty() : Component.translatable(this.emote.value().title()));
		
		if (this.emote != null) {
			preview(this.modelPreviewer, this.emote.value());
			this.showSnapshot();
		}
	}
	
	public void tick() {
		if (this.emote != null && this.isHoveredOrFocused()) {
			this.modelPreviewer.getAnimator().setHardPause(false);
			this.modelPreviewer._tick();
		}
	}
	
	public void destroy() {
		this.modelPreviewer.onDestroy();
	}
	
	private void showSnapshot() {
		this.modelPreviewer.getAnimator().playAnimationInstantly(this.emote.value().animation());
		this.modelPreviewer.getAnimator().getPlayerFor(this.emote.value().animation()).setElapsedTime(this.emote.value().snapshotTimeStamp());
		this.modelPreviewer.getAnimator().setHardPause(true);
	}
	
	@Override
	protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
		boolean highlighted = this.active && this.isHoveredOrFocused();
		
		if (highlighted != this.wasHighlighted) {
			this.wasHighlighted = highlighted;
			
			if (highlighted) {
				Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(EpicFightSounds.HOVER_WIDGET.get(), 1.0F));
			} else if (this.emote != null) {
				this.showSnapshot();
			}
		}
		
		this.renderBackground(guiGraphics, highlighted);
		
		if (this.emote != null) {
			this.modelPreviewer.render(guiGraphics, mouseX, mouseY, partialTick);
		}
	}
	
	protected void renderBackground(GuiGraphics guiGraphics, boolean highlighted) {
		String texture = "textures/gui/widget/emote_wheel_" + (this.slot < 3 ? "up" : "down") + (highlighted ? "_highlighted" : "") + ".png";
		ResourceLocation location = EpicFightMod.identifier(texture);
		RenderSystem.enableBlend();
		guiGraphics.blit(location, this.getX() - TEXTURE_MARGIN, this.getY() + 1, 0, 0, TEXTURE_WIDTH, HEIGHT, TEXTURE_WIDTH, HEIGHT);
		RenderSystem.disableBlend();
	}
	
	@Override
	public void onPress() {
		this.onPress.accept(this);
	}
	
	@Override
	protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
		this.defaultButtonNarrationText(narrationElementOutput);
	}
}
