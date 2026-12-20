package yesman.epicfight.client.gui.datapack.screen;

import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import org.apache.commons.lang3.StringUtils;

import com.google.common.collect.Maps;
import com.mojang.datafixers.util.Pair;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringUtil;
import net.minecraftforge.registries.IForgeRegistry;
import yesman.epicfight.api.utils.ParseUtil;
import yesman.epicfight.main.EpicFightMod;
import yesman.epicfight.client.gui.datapack.widgets.EditorTextures;
import yesman.epicfight.client.gui.datapack.widgets.EditorButton;
import yesman.epicfight.client.gui.datapack.widgets.ResizableEditBox;

public class SelectFromRegistryScreen<T> extends Screen {
	private final RegistryList registryList;
	private final Screen parentScreen;
	private final Consumer<T> onPressRow;
	private final BiConsumer<String, T> onAccept;
	private final BiConsumer<String, T> onCancel;
	
	public SelectFromRegistryScreen(Screen parentScreen, IForgeRegistry<T> registry, BiConsumer<String, T> onAccept, BiConsumer<String, T> onCancel, Predicate<T> filter) {
		this(parentScreen, registry, onAccept, onCancel, (select) -> {}, filter);
	}
	
	public SelectFromRegistryScreen(Screen parentScreen, IForgeRegistry<T> registry, BiConsumer<String, T> onAccept, BiConsumer<String, T> onCancel, Consumer<T> onPressRow, Predicate<T> filter) {
		super(Component.translatable("gui.epicfight.select", ParseUtil.snakeToSpacedCamel(registry.getRegistryName().getPath())));
		
		this.parentScreen = parentScreen;
		this.minecraft = parentScreen.getMinecraft();
		this.font = parentScreen.getMinecraft().font;
		
		final Map<ResourceLocation, T> filteredItems = Maps.newHashMap();
		registry.getValues().stream().filter(filter).forEach((value) -> filteredItems.put(registry.getKey(value), value));
		
		this.registryList = new RegistryList(parentScreen.getMinecraft(), this.width, this.height, 36, this.height - 16, 21, filteredItems);
		this.onPressRow = onPressRow;
		this.onAccept = onAccept;
		this.onCancel = onCancel;
	}
	
	public SelectFromRegistryScreen(Screen parentScreen, Set<Pair<ResourceLocation, T>> entries, String title, BiConsumer<String, T> onAccept, BiConsumer<String, T> onCancel, Consumer<T> onPressRow, Predicate<T> filter) {
		super(Component.translatable("gui.epicfight.select", ParseUtil.snakeToSpacedCamel(title)));
		
		this.parentScreen = parentScreen;
		this.minecraft = parentScreen.getMinecraft();
		this.font = parentScreen.getMinecraft().font;
		
		Map<ResourceLocation, T> filteredItems = entries.stream().filter((entry) -> filter.test(entry.getSecond())).reduce(Maps.newHashMap(), (map, element) -> {
			map.put(element.getFirst(), element.getSecond());
			return map;
		}, (map1, map2) -> {
			map1.putAll(map2);
			return map1;
		});
		
		this.registryList = new RegistryList(parentScreen.getMinecraft(), this.width, this.height, 36, this.height - 16, 21, filteredItems);
		this.onPressRow = onPressRow;
		this.onAccept = onAccept;
		this.onCancel = onCancel;
	}
	
	@Override
	protected void init() {
		this.registryList.updateSize(this.width, this.height, 36, this.height - 32);
		
		EditBox editBox = new ResizableEditBox(this.minecraft.font, this.width / 2, this.width / 2 - 12, 12, 16, Component.literal(EpicFightMod.prefix("")), null, null);
		editBox.setResponder(this.registryList::applyFilter);
		
		this.addRenderableWidget(this.registryList);
		this.addRenderableWidget(editBox);
		
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_OK, (button$1) -> {
			if (this.registryList.getSelected() == null) {
				this.minecraft.setScreen(MessageScreen.error("datapack_edit.error.nothing_selected_title", EditorException.of("nothing_selected"), this, (button$2) -> {
					this.minecraft.setScreen(this);
				}));
			} else {
				try {
					this.onAccept.accept(this.registryList.getSelected().name, this.registryList.getSelected().item);
					this.minecraft.setScreen(this.parentScreen);
				} catch (Exception e) {
					this.minecraft.setScreen(MessageScreen.error("datapack_edit.error.select_failed", EditorException.from(e), this.parentScreen, (button$2) -> this.minecraft.setScreen(this.parentScreen)));
				}
			}
		}).pos(this.width / 2 - 162, this.height - 28).size(160, 21).build(EditorButton::new));
		
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, (button) -> {
			this.onCancel.accept(StringUtils.EMPTY, null);
			this.minecraft.setScreen(this.parentScreen);
		}).pos(this.width / 2 + 2, this.height - 28).size(160, 21).build(EditorButton::new));
	}
	
	@Override
	public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
		EditorTextures.background(guiGraphics, 0, 0, this.width, this.height);
		guiGraphics.drawString(this.font, this.title, 20, 16, 16777215);
		super.render(guiGraphics, mouseX, mouseY, partialTick);
	}
	
	@Override
	public void onClose() {
		this.minecraft.setScreen(this.parentScreen);
	}
	
	protected void renderIcon(GuiGraphics guiGraphics, T item, int x, int y) {
	}
	
	class RegistryList extends ObjectSelectionList<RegistryList.RegistryEntry> {
		private final Map<ResourceLocation, T> registry;
		
		public RegistryList(Minecraft minecraft, int width, int height, int y0, int y1, int itemHeight, Map<ResourceLocation, T> registry) {
			super(minecraft, width, height, y0, y1, itemHeight);
			
			this.setRenderBackground(false);
			this.setRenderTopAndBottom(false);
			
			this.registry = registry;
			
			registry.entrySet().stream().sorted((entry1, entry2) -> entry1.getKey().toString().compareTo(entry2.getKey().toString())).forEach((entry) -> this.addEntry(new RegistryEntry(entry.getValue(), entry.getKey().toString())));
		}
		
		@Override
		public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
			EditorTextures.field(guiGraphics, this.x0, this.y0, this.width, this.y1 - this.y0, true, false);
			super.render(guiGraphics, mouseX, mouseY, partialTicks);
			EditorTextures.scrollBar(guiGraphics, this.getScrollbarPosition(), this.y0, this.y1, this.getScrollAmount(), this.getMaxScroll());
		}
		
		@Override
		protected void renderSelection(GuiGraphics guiGraphics, int top, int width, int height, int outerColor, int innerColor) {
			EditorTextures.row(guiGraphics, this.x0, top - 2, this.width, this.itemHeight, EditorTextures.ROW_SELECTED);
		}
		
		@Override
		public void setSelected(@Nullable RegistryEntry selEntry) {
			SelectFromRegistryScreen.this.onPressRow.accept(selEntry.item);
			super.setSelected(selEntry);
		}
		
		@Override
		public int getRowWidth() {
			return this.width;
		}
		
		@Override
		protected int getScrollbarPosition() {
			return this.x1 - 6;
		}
		
		public void applyFilter(String keyward) {
			this.setScrollAmount(0.0D);
			this.children().clear();
			
			this.registry.entrySet().stream().sorted((entry1, entry2) -> entry1.getKey().toString().compareTo(entry2.getKey().toString())).filter((entry) -> StringUtil.isNullOrEmpty(keyward) ? true : entry.getKey().toString().contains(keyward))
												.map((entry) -> new RegistryEntry(entry.getValue(), entry.getKey().toString())).forEach(this::addEntry);
		}
		
		class RegistryEntry extends ObjectSelectionList.Entry<RegistryList.RegistryEntry> {
			private final T item;
			private final String name;
			
			public RegistryEntry(T item, String name) {
				this.item = item;
				this.name = name;
			}
			
			@Override
			public void render(GuiGraphics guiGraphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean isMouseOver, float partialTicks) {
				if (isMouseOver && RegistryList.this.getSelected() != this) {
					EditorTextures.row(guiGraphics, RegistryList.this.x0, top - 2, RegistryList.this.width, RegistryList.this.itemHeight, EditorTextures.ROW_HOVERED);
				}
				
				SelectFromRegistryScreen.this.renderIcon(guiGraphics, this.item, left + 5, top);
				guiGraphics.drawString(SelectFromRegistryScreen.this.minecraft.font, this.name, left + 25, top + 5, 16777215, false);
			}
			
			@Override
			public Component getNarration() {
				return Component.translatable("narrator.select");
			}
			
			@Override
			public boolean mouseClicked(double mouseX, double mouseY, int button) {
				if (button == 0) {
					if (RegistryList.this.getSelected() == this) {
						try {
							SelectFromRegistryScreen.this.onAccept.accept(this.name, this.item);
							SelectFromRegistryScreen.this.minecraft.setScreen(SelectFromRegistryScreen.this.parentScreen);
						} catch (Exception e) {
							SelectFromRegistryScreen.this.minecraft.setScreen(MessageScreen.error("datapack_edit.error.select_failed", EditorException.from(e), SelectFromRegistryScreen.this.parentScreen, (button$2) -> SelectFromRegistryScreen.this.minecraft.setScreen(SelectFromRegistryScreen.this.parentScreen)));
						}
						
						return true;
					}
					
					RegistryList.this.setSelected(this);
					
					return true;
				} else {
					return false;
				}
			}
		}
	}
}