package yesman.epicfight.client.gui.datapack.screen;

import java.util.Locale;
import java.util.function.BiConsumer;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import yesman.epicfight.api.animation.types.datapack.EditorAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.utils.ParseUtil;
import yesman.epicfight.client.gui.datapack.widgets.EditorButton;
import yesman.epicfight.client.gui.datapack.widgets.EditorTextures;
import yesman.epicfight.client.gui.datapack.widgets.ModelPreviewer;
import yesman.epicfight.client.gui.datapack.widgets.ResizableComponent.HorizontalSizing;
import yesman.epicfight.client.gui.datapack.widgets.ResizableComponent.VerticalSizing;
import yesman.epicfight.client.gui.datapack.widgets.ResizableEditBox;
import yesman.epicfight.client.gui.datapack.widgets.Static;

/// Picks the part of an animation to keep and previews it.
@OnlyIn(Dist.CLIENT)
public class TrimAnimationScreen extends Screen {
	private final Screen parentScreen;
	private final EditorAnimation animation;
	private final BiConsumer<Float, Float> onTrim;
	private final float length;
	private final ModelPreviewer modelPreviewer;
	private final ResizableEditBox start;
	private final ResizableEditBox end;
	
	public TrimAnimationScreen(Screen parentScreen, EditorAnimation animation, AssetAccessor<? extends SkinnedMesh> mesh, BiConsumer<Float, Float> onTrim) {
		super(Component.translatable("datapack_edit.import_animation.trim"));
		
		this.parentScreen = parentScreen;
		this.minecraft = parentScreen.getMinecraft();
		this.font = this.minecraft.font;
		this.animation = animation;
		this.onTrim = onTrim;
		this.length = animation.getAnimationClip().getClipTime();
		this.modelPreviewer = new ModelPreviewer(170, 20, 46, 54, HorizontalSizing.LEFT_RIGHT, VerticalSizing.TOP_BOTTOM, animation.getArmature(), mesh);
		this.start = this.createTimeInput("start", 0.0F, 62);
		this.end = this.createTimeInput("end", this.length, 86);
		this.preview();
	}
	
	private ResizableEditBox createTimeInput(String name, float value, int y) {
		ResizableEditBox editBox = new ResizableEditBox(this.font, 90, 50, y, 15, Component.translatable("datapack_edit.import_animation.trim." + name), HorizontalSizing.LEFT_WIDTH, VerticalSizing.TOP_HEIGHT);
		
		editBox.setFilter((context) -> StringUtil.isNullOrEmpty(context) || ParseUtil.isParsable(context, Float::parseFloat));
		editBox.setValue(String.format(Locale.ROOT, "%.4f", value).replaceAll("0+$", "").replaceAll("\\.$", ""));
		editBox.setResponder((input) -> this.preview());
		
		return editBox;
	}
	
	private float getStart() {
		return ParseUtil.parseOrGet(this.start.getValue(), Float::valueOf, 0.0F);
	}
	
	private float getEnd() {
		return Math.min(ParseUtil.parseOrGet(this.end.getValue(), Float::valueOf, this.length), this.length);
	}
	
	private boolean isRangeValid() {
		return this.getStart() >= 0.0F && this.getEnd() - this.getStart() > 0.01F;
	}
	
	private void preview() {
		this.modelPreviewer.clearAnimations();
		
		if (this.isRangeValid()) {
			EditorAnimation trimmed = this.animation.deepCopy();
			trimmed.trim(this.getStart(), this.getEnd());
			this.modelPreviewer.addAnimationToPlay(trimmed);
		}
	}
	
	@Override
	protected void init() {
		ScreenRectangle screenRect = this.getRectangle();
		
		this.start.resize(screenRect);
		this.end.resize(screenRect);
		this.modelPreviewer.resize(screenRect);
		
		this.addRenderableWidget(new Static(this, 20, 64, 62, 15, HorizontalSizing.LEFT_WIDTH, null, "datapack_edit.import_animation.trim.start"));
		this.addRenderableWidget(this.start);
		this.addRenderableWidget(new Static(this, 20, 64, 86, 15, HorizontalSizing.LEFT_WIDTH, null, "datapack_edit.import_animation.trim.end"));
		this.addRenderableWidget(this.end);
		this.addRenderableWidget(new Static(this, 20, 140, 110, 15, HorizontalSizing.LEFT_WIDTH, null, Component.translatable("datapack_edit.import_animation.trim.length", String.format(Locale.ROOT, "%.2f", this.length))));
		this.addRenderableWidget(this.modelPreviewer);
		
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_OK, (button) -> {
			if (this.isRangeValid()) {
				this.onTrim.accept(this.getStart(), this.getEnd());
				this.onClose();
			} else {
				this.minecraft.setScreen(MessageScreen.error("datapack_edit.error.save_failed", EditorException.of("trim_range"), this, (button2) -> this.minecraft.setScreen(this)));
			}
		}).pos(this.width / 2 - 162, this.height - 32).size(160, 21).build(EditorButton::new));
		
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, (button) -> this.onClose()).pos(this.width / 2 + 2, this.height - 32).size(160, 21).build(EditorButton::new));
	}
	
	@Override
	public void tick() {
		this.modelPreviewer._tick();
	}
	
	@Override
	public void onClose() {
		this.minecraft.setScreen(this.parentScreen);
		this.modelPreviewer.onDestroy();
	}
	
	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
		return this.modelPreviewer.mouseDragged(mouseX, mouseY, button, dx, dy) || super.mouseDragged(mouseX, mouseY, button, dx, dy);
	}
	
	@Override
	public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
		EditorTextures.titledBackground(guiGraphics, this, 32, this.height - 45);
		super.render(guiGraphics, mouseX, mouseY, partialTick);
	}
	
	/// Left empty because [#render] draws the editor background
	@Override
	public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
	}
}
