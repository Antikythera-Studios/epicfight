package yesman.epicfight.client.gui.screen.config;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.tags.ItemTags;
import yesman.epicfight.api.utils.ParseUtil;
import yesman.epicfight.config.ClientConfig;
import yesman.epicfight.generated.LangKeys;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.WeaponCapability;
import yesman.epicfight.world.item.WeaponItem;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class ItemsPreferenceScreen extends Screen {
	private static final Set<Class<? extends Item>> WEAPON_CATEGORIZED_ITEM_CLASSES = new HashSet<> ();
	private static final Set<Class<? extends Item>> TOOL_CATEGORIZED_ITEM_CLASSES = new HashSet<> ();
	
	static {
		WEAPON_CATEGORIZED_ITEM_CLASSES.add(WeaponItem.class);
		WEAPON_CATEGORIZED_ITEM_CLASSES.add(BowItem.class);
		WEAPON_CATEGORIZED_ITEM_CLASSES.add(CrossbowItem.class);
		WEAPON_CATEGORIZED_ITEM_CLASSES.add(TridentItem.class);
		
	}
	
	@SafeVarargs
	public static void registerWeaponCategorizedItemClasses(Class<? extends Item>... weaponClasses) {
		WEAPON_CATEGORIZED_ITEM_CLASSES.addAll(Set.of(weaponClasses));
	}
	
	@SafeVarargs
	public static void registerToolCategorizedItemClasses(Class<? extends Item>... toolClasses) {
		TOOL_CATEGORIZED_ITEM_CLASSES.addAll(Set.of(toolClasses));
	}
	
	private static boolean judgeItemPreference(Item item) {
		boolean isWeapon = false;
		boolean foundMatchingClass = false;
		Class<?> itemClass = item.getClass();
		
		while (itemClass != Item.class) {
			if (WEAPON_CATEGORIZED_ITEM_CLASSES.contains(itemClass)) {
				isWeapon = true;
				foundMatchingClass = true;
				break;
			}
			
			if (TOOL_CATEGORIZED_ITEM_CLASSES.contains(itemClass)) {
				foundMatchingClass = true;
				break;
			}
			
			itemClass = itemClass.getSuperclass();
		}
		
        if (!foundMatchingClass) {
            var holder = item.builtInRegistryHolder();
            if (holder.is(ItemTags.SWORDS)) {
                return true;
            }
            if (holder.is(ItemTags.AXES) || holder.is(ItemTags.HOES)
                || holder.is(ItemTags.PICKAXES) || holder.is(ItemTags.SHOVELS)) {
                return false;
            }
			CapabilityItem itemCapability = EpicFightCapabilities.getItemStackCapability(item.getDefaultInstance());
			
			if (itemCapability instanceof WeaponCapability) {
				isWeapon = true;
			}
		}
		
		return isWeapon;
	}
	
    public static void initializeDefaults() {
        if (ClientConfig.combatCategorizedItems.isEmpty() && ClientConfig.miningCategorizedItems.isEmpty()) {
            resetItems();
        }
    }

	public static void resetItems() {
		categorizeDefaults(ClientConfig.combatCategorizedItems, ClientConfig.miningCategorizedItems);
	}

	private static void categorizeDefaults(Set<Item> combat, Set<Item> mining) {
		combat.clear();
		mining.clear();
		BuiltInRegistries.ITEM.forEach(item -> (judgeItemPreference(item) ? combat : mining).add(item));
	}
	
	public static void addWeaponCategorizedItemClass(Class<? extends Item> cls) {
		WEAPON_CATEGORIZED_ITEM_CLASSES.add(cls);
	}
	
	private static final Component SWAP_ALL = Component.translatable(LangKeys.GUI_MESSAGE_SETTINGS_CONTROLS_ITEM_CATEGORY_SWAP_BY_NAME);
	public static final Component GUI_FIND_WEAPONS = Component.translatable(LangKeys.GUI_MESSAGE_SETTINGS_CONTROLS_ITEM_CATEGORY_FIND_WEAPONS);
	
	protected final Screen parentScreen;
	private final Map<Item, String> itemNames = new HashMap<>();
	private final Set<Item> combatItems = new HashSet<>();
	private final Set<Item> miningItems = new HashSet<>();
	private final ItemList combatList;
	private final ItemList miningList;
	private final EditBox search;

	public ItemsPreferenceScreen(Screen parentScreen) {
		super(Component.translatable(LangKeys.GUI_TITLE_SETTINGS_CONTROL_ITEM_CATEGORY));
		this.parentScreen = parentScreen;
		BuiltInRegistries.ITEM.forEach(item -> {
			boolean useCombat = ClientConfig.combatCategorizedItems.contains(item)
				|| !ClientConfig.miningCategorizedItems.contains(item) && judgeItemPreference(item);
			(useCombat ? this.combatItems : this.miningItems).add(item);
		});

		this.combatList = new ItemList(this.combatItems, true);
		this.miningList = new ItemList(this.miningItems, false);
		this.search = new EditBox(this.font, 0, 0, 0, 16, Component.translatable("datapack_edit.keyword"));
		this.search.setResponder(ignored -> this.refreshLists(true));
		this.refreshLists(false);
	}

	@Override
	protected void init() {
		int panelWidth = Math.max(0, Math.min(200, this.width / 2 - 8));
		int listHeight = Math.max(0, this.height - 102);
		int center = this.width / 2;
		this.combatList.updateSizeAndPosition(panelWidth, listHeight, center - panelWidth - 4, 45);
		this.miningList.updateSizeAndPosition(panelWidth, listHeight, center + 4, 45);
		this.addRenderableWidget(this.combatList);
		this.addRenderableWidget(this.miningList);

		int searchWidth = Math.min(150, Math.max(0, this.width - 46));
		int searchY = this.height - 52;
		this.search.setPosition(center - searchWidth / 2, searchY);
		this.search.setWidth(searchWidth);
		this.addRenderableWidget(this.search);
		this.addRenderableWidget(Button.builder(Component.literal("<"), button -> this.transferMatches(this.miningList))
			.bounds(this.search.getX() - 18, searchY, 15, 16).tooltip(Tooltip.create(SWAP_ALL)).build());
		this.addRenderableWidget(Button.builder(Component.literal(">"), button -> this.transferMatches(this.combatList))
			.bounds(this.search.getRight() + 3, searchY, 15, 16).tooltip(Tooltip.create(SWAP_ALL)).build());

		int buttonWidth = Math.min(100, Math.max(0, this.width / 2 - 4));
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> {
			ClientConfig.combatCategorizedItems.clear();
			ClientConfig.miningCategorizedItems.clear();
			ClientConfig.combatCategorizedItems.addAll(this.combatItems);
			ClientConfig.miningCategorizedItems.addAll(this.miningItems);
			this.onClose();
		}).bounds(center - buttonWidth - 2, this.height - 28, buttonWidth, 20).build());
		this.addRenderableWidget(Button.builder(GUI_FIND_WEAPONS, button -> {
			categorizeDefaults(this.combatItems, this.miningItems);
			this.refreshLists(true);
		}).bounds(center + 2, this.height - 28, buttonWidth, 20)
			.tooltip(Tooltip.create(Component.translatable(LangKeys.GUI_TOOLTIP_SETTINGS_CONTROLS_ITEM_CATEGORY_FIND_WEAPONS))).build());
	}

	private void refreshLists(boolean resetScroll) {
		String query = ParseUtil.toLowerCase(this.search.getValue());
		this.combatList.refresh(query, resetScroll);
		this.miningList.refresh(query, resetScroll);
	}

	private String itemName(Item item) {
		return this.itemNames.computeIfAbsent(item, value -> Component.translatable(value.getDescriptionId()).getString());
	}

	private void transferMatches(ItemList source) {
		var matching = source.children().stream().map(row -> row.stack.getItem()).toList();
		if (!matching.isEmpty()) {
			var destination = source.combat ? this.miningList : this.combatList;
			source.items.removeAll(matching);
			destination.items.addAll(matching);
			this.refreshLists(false);
		}
	}

	private void transferItem(ItemList source, Item item) {
		if (source.items.remove(item)) {
			var destination = source.combat ? this.miningList : this.combatList;
			destination.items.add(item);
			this.refreshLists(false);
			destination.reveal(item);
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
	    int x = graphics.mouseX(), y = graphics.mouseY();
	    float partialTick = graphics.partialTicks();
		graphics.centeredText(this.font, this.title, this.width / 2, 16, 0xFFFFFFFF);
		super.extractRenderState(graphics);
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parentScreen);
	}

	private final class ItemList extends ObjectSelectionList<ItemList.ItemEntry> {
		private final Set<Item> items;
		private final boolean combat;
		private final Component title;
		private final Component tooltip;

		ItemList(Set<Item> items, boolean combat) {
			super(ItemsPreferenceScreen.this.minecraft, 200, 0, 45, 22);
			this.items = items;
			this.combat = combat;
			this.title = Component.translatable(combat ? LangKeys.GUI_WIDGET_SETTINGS_CONTROLS_ITEM_CATEGORY_COMBAT_CATEGORY
				: LangKeys.GUI_WIDGET_SETTINGS_CONTROLS_ITEM_CATEGORY_MINING_CATEGORY).withStyle(ChatFormatting.UNDERLINE);
			this.tooltip = Component.translatable(combat ? LangKeys.GUI_TOOLTIP_SETTINGS_CONTROLS_ITEM_CATEGORY_COMBAT_CATEGORY
				: LangKeys.GUI_TOOLTIP_SETTINGS_CONTROLS_ITEM_CATEGORY_MINING_CATEGORY);
		}

		@Override
		public int getRowLeft() {
			return this.getX();
		}

		@Override
		public int getRowWidth() {
			return Math.max(0, this.width - (this.maxScrollAmount() > 0 ? this.scrollbarWidth() : 0));
		}

		@Override
		protected int scrollBarX() {
			return this.getRight() - this.scrollbarWidth();
		}

		@Override
		public void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
		    int x = graphics.mouseX(), y = graphics.mouseY();
		    float partialTick = graphics.partialTicks();
			super.extractWidgetRenderState(graphics);
			int center = this.getX() + this.width / 2;
			int top = this.getY() - 11;
			graphics.centeredText(this.minecraft.font, this.title, center, top, 0xFFFFFFFF);
			int halfWidth = this.minecraft.font.width(this.title) / 2;
			if (x >= center - halfWidth && x <= center + halfWidth && y >= top && y < this.getY()) {
				graphics.setTooltipForNextFrame(this.tooltip, x, y);
			}
		}

		void refresh(String query, boolean resetScroll) {
			double oldScroll = this.scrollAmount();
			this.setFocused(null);
			this.clearEntries();
			this.setScrollAmount(0);
			this.items.stream()
				.filter(item -> ParseUtil.toLowerCase(ItemsPreferenceScreen.this.itemName(item)).contains(query)
					|| BuiltInRegistries.ITEM.getKey(item).toString().contains(query))
				.sorted(Comparator.comparing((Item item) -> ItemsPreferenceScreen.this.itemName(item))
					.thenComparing(item -> BuiltInRegistries.ITEM.getKey(item).toString()))
				.map(ItemEntry::new)
				.forEach(this::addEntry);
			this.setScrollAmount(resetScroll ? 0 : oldScroll);
		}

		void reveal(Item item) {
			for (var row : this.children()) {
				if (row.stack.is(item)) {
					this.scrollToEntry(row);
					this.setSelected(row);
					return;
				}
			}
		}

		private final class ItemEntry extends Entry<ItemEntry> {
			private final ItemStack stack;
			private final Button moveButton;

			ItemEntry(Item item) {
				this.stack = item.getDefaultInstance();
				this.moveButton = Button.builder(Component.literal(ItemList.this.combat ? ">" : "<"),
					button -> ItemsPreferenceScreen.this.transferItem(ItemList.this, item)).size(18, 18).build();
			}

			@Override
			public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
			    int x = graphics.mouseX(), y = graphics.mouseY();
			    float partialTick = graphics.partialTicks();
				graphics.item(this.stack, this.getContentX(), this.getContentYMiddle() - 8);
				this.moveButton.setPosition(this.getContentRight() - this.moveButton.getWidth(), this.getContentYMiddle() - 9);
				this.moveButton.extractRenderState(graphics);
				var font = ItemList.this.minecraft.font;
				int available = Math.max(0, this.moveButton.getX() - this.getContentX() - 24);
				String label = font.plainSubstrByWidth(this.stack.getHoverName().getString(), available);
				graphics.text(font, label, this.getContentX() + 22, this.getContentYMiddle() - 4, 0xFFFFFFFF, false);
			}

			@Override
			public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
				if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
					return false;
				}
				if (!this.moveButton.mouseClicked(event, doubleClick)) {
					ItemList.this.setSelected(this);
				}
				return true;
			}

			@Override
			public boolean keyPressed(KeyEvent event) {
				if (!event.isSelection()) {
					return false;
				}
				this.moveButton.onPress(event);
				return true;
			}

			@Override
			public boolean shouldTakeFocusAfterInteraction() {
				return ItemList.this.children().contains(this);
			}

			@Override
			public Component getNarration() {
				return Component.translatable("narrator.select", this.stack.getHoverName());
			}
		}
	}
}
