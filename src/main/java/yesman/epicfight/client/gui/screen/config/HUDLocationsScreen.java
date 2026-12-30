package yesman.epicfight.client.gui.screen.config;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import java.util.ArrayList;
import java.util.List;
import yesman.epicfight.api.utils.math.Vec2i;
import yesman.epicfight.client.gui.CombatHudGraphics;
import yesman.epicfight.client.gui.ScreenCalculations.AlignDirection;
import yesman.epicfight.client.gui.ScreenCalculations.HorizontalBasis;
import yesman.epicfight.client.gui.ScreenCalculations.VerticalBasis;
import yesman.epicfight.config.ClientConfig;
import yesman.epicfight.config.OptionHandler;
import yesman.epicfight.generated.LangKeys;
import yesman.epicfight.EpicFight;

public class HUDLocationsScreen extends Screen {
	protected final Screen parentScreen;
	private HUDComponent draggingButton;
    private AnchorPopup popup;

	public HUDLocationsScreen(Screen parentScreen) {
		super(Component.translatableWithFallback(LangKeys.GUI_TITLE_SETTINGS_UI_HUD_LOCATIONS, "HUD positions"));
		
		this.parentScreen = parentScreen;
	}

	@Override
	public void init() {
		this.clearWidgets();
        this.draggingButton = null;
        this.popup = null;
		
		int weaponInnateX = ClientConfig.weaponInnateBaseX.positionGetter.apply(this.width, ClientConfig.weaponInnateX);
		int weaponInnateY = ClientConfig.weaponInnateBaseY.positionGetter.apply(this.height, ClientConfig.weaponInnateY);
		
		OptionHandler<Integer> weaponInnateXHandler = OptionHandler.of(ClientConfig.weaponInnateX, (val) -> ClientConfig.weaponInnateX = val);
		OptionHandler<Integer> weaponInnateYHandler = OptionHandler.of(ClientConfig.weaponInnateY, (val) -> ClientConfig.weaponInnateY = val);
		OptionHandler<HorizontalBasis> weaponInnateBaseXHandler = OptionHandler.of(ClientConfig.weaponInnateBaseX, (val) -> ClientConfig.weaponInnateBaseX = val);
		OptionHandler<VerticalBasis> weaponInnateBaseYHandler = OptionHandler.of(ClientConfig.weaponInnateBaseY, (val) -> ClientConfig.weaponInnateBaseY = val);
		
		// Weapon innate icon
		this.addRenderableWidget(new HUDComponent(weaponInnateX, weaponInnateY, weaponInnateXHandler, weaponInnateYHandler, weaponInnateBaseXHandler, weaponInnateBaseYHandler,
			32, 32, 0, 0, 1, 1, 1, 1, 0, 163, 184, this, EpicFight.identifier("textures/gui/skills/weapon_innate/sweeping_edge.png")
		));
		
		int staminaX = ClientConfig.staminaBarBaseX.positionGetter.apply(this.width, ClientConfig.staminaBarX);
		int staminaY = ClientConfig.staminaBarBaseY.positionGetter.apply(this.height, ClientConfig.staminaBarY);
		OptionHandler<Integer> staminaBarXHandler = OptionHandler.of(ClientConfig.staminaBarX, (val) -> ClientConfig.staminaBarX = val);
		OptionHandler<Integer> staminaBarYHandler = OptionHandler.of(ClientConfig.staminaBarY, (val) -> ClientConfig.staminaBarY = val);
		OptionHandler<HorizontalBasis> staminaBarBaseXHandler = OptionHandler.of(ClientConfig.staminaBarBaseX, (val) -> ClientConfig.staminaBarBaseX = val);
		OptionHandler<VerticalBasis> staminaBarBaseYHandler = OptionHandler.of(ClientConfig.staminaBarBaseY, (val) -> ClientConfig.staminaBarBaseY = val);
		
		// Stamina bar
		this.addRenderableWidget(new HUDComponent(staminaX, staminaY, staminaBarXHandler, staminaBarYHandler, staminaBarBaseXHandler, staminaBarBaseYHandler,
			118, 4, 2, 38, 237, 9, 256, 256, 255, 128, 64, this, EpicFight.identifier("textures/gui/battle_icons.png")
		));
		
		int chargingBarX = ClientConfig.chargingBarBaseX.positionGetter.apply(this.width, ClientConfig.chargingBarX);
		int chargingBarY = ClientConfig.chargingBarBaseY.positionGetter.apply(this.height, ClientConfig.chargingBarY);
		OptionHandler<Integer> chargingBarXHandler = OptionHandler.of(ClientConfig.chargingBarX, (val) -> ClientConfig.chargingBarX = val);
		OptionHandler<Integer> chargingBarYHandler = OptionHandler.of(ClientConfig.chargingBarY, (val) -> ClientConfig.chargingBarY = val);
		OptionHandler<HorizontalBasis> chargingBarBaseXHandler = OptionHandler.of(ClientConfig.chargingBarBaseX, (val) -> ClientConfig.chargingBarBaseX = val);
		OptionHandler<VerticalBasis> chargingBarBaseYHandler = OptionHandler.of(ClientConfig.chargingBarBaseY, (val) -> ClientConfig.chargingBarBaseY = val);
		
		// Charging bar
		this.addRenderableWidget(new HUDComponent(chargingBarX, chargingBarY, chargingBarXHandler, chargingBarYHandler, chargingBarBaseXHandler, chargingBarBaseYHandler,
			238, 13, 1, 71, 237, 13, 256, 256, 255, 255, 255, this, EpicFight.identifier("textures/gui/battle_icons.png")
		));
		
		int passiveX = ClientConfig.passiveBaseX.positionGetter.apply(this.width, ClientConfig.passiveX);
		int passiveY = ClientConfig.passiveBaseY.positionGetter.apply(this.height, ClientConfig.passiveY);
		OptionHandler<Integer> passiveXHandler = OptionHandler.of(ClientConfig.passiveX, (val) -> ClientConfig.passiveX = val);
		OptionHandler<Integer> passiveYHandler = OptionHandler.of(ClientConfig.passiveY, (val) -> ClientConfig.passiveY = val);
		OptionHandler<HorizontalBasis> passiveBaseXHandler = OptionHandler.of(ClientConfig.passiveBaseX, (val) -> ClientConfig.passiveBaseX = val);
		OptionHandler<VerticalBasis> passiveBaseYHandler = OptionHandler.of(ClientConfig.passiveBaseY, (val) -> ClientConfig.passiveBaseY = val);
		OptionHandler<AlignDirection> passiveAlignDirectionHandler = OptionHandler.of(ClientConfig.passiveAlignDirection, (val) -> ClientConfig.passiveAlignDirection = val);
		
		// Passive skill icons
		this.addRenderableWidget(new PassiveUIComponent(passiveX, passiveY, passiveXHandler, passiveYHandler, passiveBaseXHandler, passiveBaseYHandler, passiveAlignDirectionHandler
			, 24, 24, 0, 0, 1, 1, 1, 1, 255, 255, 255, this, EpicFight.identifier("textures/gui/skills/guard/guard.png"), EpicFight.identifier("textures/gui/skills/passive/berserker.png")
		));
		
		this.addRenderableWidget(
			Button.builder(Component.literal("⟳"), button -> {
				ClientConfig.weaponInnateX = ClientConfig.WEAPON_INNATE_X.getDefault();
				ClientConfig.weaponInnateY = ClientConfig.WEAPON_INNATE_Y.getDefault();
				ClientConfig.weaponInnateBaseX = ClientConfig.WEAPON_INNATE_BASE_X.getDefault();
				ClientConfig.weaponInnateBaseY = ClientConfig.WEAPON_INNATE_BASE_Y.getDefault();
				ClientConfig.staminaBarX = ClientConfig.STAMINA_BAR_X.getDefault();
				ClientConfig.staminaBarY = ClientConfig.STAMINA_BAR_Y.getDefault();
				ClientConfig.staminaBarBaseX = ClientConfig.STAMINA_BAR_BASE_X.getDefault();
				ClientConfig.staminaBarBaseY = ClientConfig.STAMINA_BAR_BASE_Y.getDefault();
				ClientConfig.chargingBarX = ClientConfig.CHARGING_BAR_X.getDefault();
				ClientConfig.chargingBarY = ClientConfig.CHARGING_BAR_Y.getDefault();
				ClientConfig.chargingBarBaseX = ClientConfig.CHARGING_BAR_BASE_X.getDefault();
				ClientConfig.chargingBarBaseY = ClientConfig.CHARGING_BAR_BASE_Y.getDefault();
				ClientConfig.passiveX = ClientConfig.PASSIVE_X.getDefault();
				ClientConfig.passiveY = ClientConfig.PASSIVE_Y.getDefault();
				ClientConfig.passiveBaseX = ClientConfig.PASSIVE_BASE_X.getDefault();
				ClientConfig.passiveBaseY = ClientConfig.PASSIVE_BASE_Y.getDefault();
				ClientConfig.passiveAlignDirection = ClientConfig.PASSIVE_ALIGN_DIRECTION.getDefault();
				this.init();
			}).bounds(this.width-14, 0, 14, 14).build()
		);
	}

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.popup != null) {
            if (this.popup.mouseClicked(event, doubleClick)) {
                return true;
            }
            this.popup = null;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        super.extractRenderState(graphics);
        if (this.popup != null) {
            graphics.nextStratum();
            this.popup.extract(graphics, mouseX, mouseY, partialTick);
        }
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parentScreen);
    }

    private static class HUDComponent extends AbstractWidget {
        private final HUDLocationsScreen screen;
        private final Identifier texture;
        private final OptionHandler<Integer> xCoord;
        private final OptionHandler<Integer> yCoord;
        protected final OptionHandler<HorizontalBasis> horizontal;
        protected final OptionHandler<VerticalBasis> vertical;
        private final int texU;
        private final int texV;
        private final int regionWidth;
        private final int regionHeight;
        private final int textureWidth;
        private final int textureHeight;
        private final int tint;
        private double grabX;
        private double grabY;
        private boolean moved;

        HUDComponent(int x, int y, OptionHandler<Integer> xCoord, OptionHandler<Integer> yCoord,
                     OptionHandler<HorizontalBasis> horizontal, OptionHandler<VerticalBasis> vertical,
                     int width, int height, int texU, int texV, int regionWidth, int regionHeight,
                     int textureWidth, int textureHeight, int red, int green, int blue,
                     HUDLocationsScreen screen, Identifier texture) {
            super(x, y, width, height, Component.literal(texture.getPath()));
            this.screen = screen;
            this.texture = texture;
            this.xCoord = xCoord;
            this.yCoord = yCoord;
            this.horizontal = horizontal;
            this.vertical = vertical;
            this.texU = texU;
            this.texV = texV;
            this.regionWidth = regionWidth;
            this.regionHeight = regionHeight;
            this.textureWidth = textureWidth;
            this.textureHeight = textureHeight;
            this.tint = 0xFF000000 | red << 16 | green << 8 | blue;
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            this.screen.draggingButton = this;
            this.grabX = event.x() - this.getX();
            this.grabY = event.y() - this.getY();
            this.moved = false;
        }

        @Override
        protected void onDrag(MouseButtonEvent event, double dx, double dy) {
            if (this.screen.draggingButton != this) {
                return;
            }
            int x = Math.clamp((int) Math.round(event.x() - this.grabX), 0, Math.max(0, this.screen.width - this.width));
            int y = Math.clamp((int) Math.round(event.y() - this.grabY), 0, Math.max(0, this.screen.height - this.height));
            this.moved |= x != this.getX() || y != this.getY();
            this.setPosition(x, y);
        }

        @Override
        public void onRelease(MouseButtonEvent event) {
            if (this.screen.draggingButton != this) {
                return;
            }
            this.screen.draggingButton = null;
            this.saveCoordinates();
            if (!this.moved) {
                this.screen.popup = new AnchorPopup(this, (int) event.x(), (int) event.y(), this.alignment());
            }
        }

        protected OptionHandler<AlignDirection> alignment() {
            return null;
        }

        private void saveCoordinates() {
            this.xCoord.setValue(this.horizontal.getValue().saveCoordGetter.apply(this.screen.width, this.getX()));
            this.yCoord.setValue(this.vertical.getValue().saveCoordGetter.apply(this.screen.height, this.getY()));
        }

        private void setAnchor(HorizontalBasis x, VerticalBasis y) {
            this.horizontal.setValue(x);
            this.vertical.setValue(y);
            this.saveCoordinates();
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
            float partialTick = graphics.partialTicks();
            this.drawPreview(graphics);
            if (this.isHighlighted() || this.screen.draggingButton == this
                || this.screen.popup != null && this.screen.popup.owner == this) {
                this.drawOutline(graphics);
            }
        }

        protected void drawPreview(GuiGraphicsExtractor graphics) {
            this.drawTexture(graphics, this.texture, this.getX(), this.getY());
        }

        protected void drawTexture(GuiGraphicsExtractor graphics, Identifier icon, int x, int y) {
            if (this.height != this.width) {
                int fillV = this.texV == 38 ? 47 : 57;
                CombatHudGraphics.meter(graphics, icon, x, y, this.width, this.height, this.texU,
                    this.texV, fillV, this.regionWidth, this.regionHeight, .65F, this.tint);
            } else if (CombatHudGraphics.hasTexture(icon)) {
                graphics.blit(GuiPipeline.TEXTURED, icon, x, y, this.texU, this.texV, this.width, this.height,
                    this.regionWidth, this.regionHeight, this.textureWidth, this.textureHeight, this.tint);
            } else {
                CombatHudGraphics.skillIcon(graphics, icon, x, y, this.width, this.tint);
            }
        }

        private void drawOutline(GuiGraphicsExtractor graphics) {
            int color = 0xFF45A6F4;
            int x = this.getX(), y = this.getY();
            graphics.outline(x - 1, y - 1, this.width + 2, this.height + 2, color);
            int horizontalAnchor = switch (this.horizontal.getValue()) {
                case LEFT -> 0;
                case RIGHT -> this.screen.width - 1;
                case CENTER -> this.screen.width / 2;
            };
            int lineX = this.horizontal.getValue() == HorizontalBasis.CENTER ? x + this.width / 2 : x;
            int lineY = this.horizontal.getValue() == HorizontalBasis.CENTER ? y + this.height / 2 : y;
            graphics.horizontalLine(Math.min(lineX, horizontalAnchor), Math.max(lineX, horizontalAnchor), lineY, color);
            int verticalAnchor = switch (this.vertical.getValue()) {
                case TOP -> 0;
                case BOTTOM -> this.screen.height - 1;
                case CENTER -> this.screen.height / 2;
            };
            lineX = this.vertical.getValue() == VerticalBasis.CENTER ? x + this.width / 2 : x;
            lineY = this.vertical.getValue() == VerticalBasis.CENTER ? y + this.height / 2 : y;
            graphics.verticalLine(lineX, Math.min(lineY, verticalAnchor), Math.max(lineY, verticalAnchor), color);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    private static final class PassiveUIComponent extends HUDComponent {
        private final OptionHandler<AlignDirection> alignment;
        private final Identifier first;
        private final Identifier second;

        PassiveUIComponent(int x, int y, OptionHandler<Integer> xCoord, OptionHandler<Integer> yCoord,
                           OptionHandler<HorizontalBasis> horizontal, OptionHandler<VerticalBasis> vertical,
                           OptionHandler<AlignDirection> alignment, int width, int height, int texU, int texV,
                           int regionWidth, int regionHeight, int textureWidth, int textureHeight,
                           int red, int green, int blue, HUDLocationsScreen screen, Identifier first, Identifier second) {
            super(x, y, xCoord, yCoord, horizontal, vertical, width, height, texU, texV, regionWidth,
                regionHeight, textureWidth, textureHeight, red, green, blue, screen, first);
            this.alignment = alignment;
            this.first = first;
            this.second = second;
        }

        @Override
        protected OptionHandler<AlignDirection> alignment() {
            return this.alignment;
        }

        @Override
        protected void drawPreview(GuiGraphicsExtractor graphics) {
            AlignDirection direction = this.alignment.getValue();
            HorizontalBasis horizontal = this.horizontal.getValue();
            VerticalBasis vertical = this.vertical.getValue();
            Vec2i start = direction.startCoordGetter.get(this.getX(), this.getY(), this.width, this.height, 2, horizontal, vertical);
            Vec2i next = direction.nextPositionGetter.getNext(horizontal, vertical, start, this.width, this.height);
            this.drawTexture(graphics, this.first, start.x, start.y);
            this.drawTexture(graphics, this.second, next.x, next.y);
        }
    }

    private static final class AnchorPopup {
        private static final int WIDTH = 48;
        private final HUDComponent owner;
        private final List<Button> choices = new ArrayList<>();
        private final int x;
        private final int y;
        private final int height;

        AnchorPopup(HUDComponent owner, int x, int y, OptionHandler<AlignDirection> alignment) {
            this.owner = owner;
            this.height = alignment == null ? 48 : 64;
            this.x = Math.clamp(x, 1, Math.max(1, owner.screen.width - WIDTH - 1));
            this.y = Math.clamp(y, 1, Math.max(1, owner.screen.height - this.height - 1));

            this.add("↑", 16, 2, 16, () -> owner.setAnchor(owner.horizontal.getValue(), VerticalBasis.TOP));
            this.add("←", 2, 16, 14, () -> owner.setAnchor(HorizontalBasis.LEFT, owner.vertical.getValue()));
            this.add("•", 16, 16, 16, () -> owner.setAnchor(HorizontalBasis.CENTER, VerticalBasis.CENTER));
            this.add("→", 32, 16, 14, () -> owner.setAnchor(HorizontalBasis.RIGHT, owner.vertical.getValue()));
            this.add("↓", 16, 30, 16, () -> owner.setAnchor(owner.horizontal.getValue(), VerticalBasis.BOTTOM));

            if (alignment != null) {
                this.add(alignment.getValue() == AlignDirection.HORIZONTAL ? "↔" : "↕", 2, 47, 44, () -> alignment.setValue(
                    alignment.getValue() == AlignDirection.HORIZONTAL ? AlignDirection.VERTICAL : AlignDirection.HORIZONTAL));
            }
        }

        private void add(String label, int x, int y, int width, Runnable action) {
            this.choices.add(Button.builder(Component.literal(label), button -> {
                action.run();
                this.owner.screen.popup = null;
            }).bounds(this.x + x, this.y + y, width, 14).build());
        }

        boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            for (Button button : this.choices) {
                if (button.mouseClicked(event, doubleClick)) {
                    return true;
                }
            }
            return false;
        }

        void extract(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(this.x, this.y, this.x + WIDTH, this.y + this.height, 0xF0100010);
            graphics.outline(this.x, this.y, WIDTH, this.height, 0xFF45A6F4);
            for (Button button : this.choices) {
                button.extractRenderState(graphics);
            }
        }
    }
}
