package yesman.epicfight.client.gui.datapack.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.datafixers.util.Pair;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.api.utils.ParseUtil;

public class SelectFromRegistryScreen<T> extends Screen {
    private final RegistryList registryList;
    private final Screen parentScreen;
    private final Consumer<T> onPressRow;
    private final BiConsumer<String, T> onAccept;
    private final BiConsumer<String, T> onCancel;
    private final EditBox search;

    public SelectFromRegistryScreen(Screen parent, Registry<T> registry, BiConsumer<String, T> onAccept,
                                    BiConsumer<String, T> onCancel, Predicate<T> filter) {
        this(parent, registry, onAccept, onCancel, value -> {}, filter);
    }

    public SelectFromRegistryScreen(Screen parent, Registry<T> registry, BiConsumer<String, T> onAccept,
                                    BiConsumer<String, T> onCancel, Consumer<T> onPressRow, Predicate<T> filter) {
        this(parent, registry.key().identifier().getPath(), filteredEntries(registry, filter), onAccept, onCancel, onPressRow);
    }

    public SelectFromRegistryScreen(Screen parent, Set<Pair<Identifier, T>> entries, String title,
                                    BiConsumer<String, T> onAccept, BiConsumer<String, T> onCancel,
                                    Consumer<T> onPressRow, Predicate<T> filter) {
        this(parent, title, filteredEntries(entries, filter), onAccept, onCancel, onPressRow);
    }

    private SelectFromRegistryScreen(Screen parent, String title, Map<Identifier, T> entries,
                                     BiConsumer<String, T> onAccept, BiConsumer<String, T> onCancel, Consumer<T> onPressRow) {
        super(Component.translatable("gui.epicfight.select", ParseUtil.snakeToSpacedCamel(title)));
        this.parentScreen = parent;
        this.onPressRow = onPressRow;
        this.onAccept = onAccept;
        this.onCancel = onCancel;
        this.registryList = new RegistryList(this.minecraft, entries);
        this.search = new EditBox(this.font, 0, 12, 1, 16, Component.translatable("datapack_edit.keyword"));
        this.search.setResponder(this.registryList::applyFilter);
    }

    private static <T> Map<Identifier, T> filteredEntries(Registry<T> registry, Predicate<T> filter) {
        var entries = new HashMap<Identifier, T>();
        for (var entry : registry.entrySet()) {
            if (filter.test(entry.getValue())) {
                entries.put(entry.getKey().identifier(), entry.getValue());
            }
        }
        return entries;
    }

    private static <T> Map<Identifier, T> filteredEntries(Set<Pair<Identifier, T>> source, Predicate<T> filter) {
        var entries = new HashMap<Identifier, T>();
        for (var entry : source) {
            if (filter.test(entry.getSecond())) {
                entries.put(entry.getFirst(), entry.getSecond());
            }
        }
        return entries;
    }

    @Override
    protected void init() {
        this.registryList.updateSizeAndPosition(this.width, Math.max(0, this.height - 68), 0, 36);

        this.search.setX(this.width / 2);
        this.search.setWidth(Math.max(0, this.width / 2 - 12));
        this.addRenderableWidget(this.registryList);
        this.addRenderableWidget(this.search);

        int buttonWidth = Math.min(160, Math.max(0, this.width / 2 - 6));
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_OK, button -> this.acceptSelection())
            .bounds(this.width / 2 - buttonWidth - 2, this.height - 28, buttonWidth, 21).build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> {
            this.onCancel.accept("", null);
            this.onClose();
        }).bounds(this.width / 2 + 2, this.height - 28, buttonWidth, 21).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        graphics.text(this.font, this.title, 20, 16, 0xFFFFFFFF);
        super.extractRenderState(graphics);
    }

    private void acceptSelection() {
        var selection = this.registryList.getSelected();
        if (selection == null) {
            this.minecraft.gui.setScreen(new MessageScreen<>("", "Select an item from the list", this,
                button -> this.minecraft.gui.setScreen(this), 180, 60));
            return;
        }
        try {
            this.onAccept.accept(selection.name, selection.item);
            this.onClose();
        } catch (Exception exception) {
            this.minecraft.gui.setScreen(new MessageScreen<>("", exception.getMessage(), this.parentScreen,
                button -> this.onClose(), 180, 70).autoCalculateHeight());
        }
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parentScreen);
    }

    private final class RegistryList extends ObjectSelectionList<RegistryList.RegistryEntry> {
        private final Map<Identifier, T> registry;

        RegistryList(Minecraft client, Map<Identifier, T> registry) {
            super(client, 0, 0, 36, 21);
            this.registry = registry;
            this.applyFilter("");
        }

        @Override
        public void setSelected(@Nullable RegistryEntry selection) {
            boolean changed = this.getSelected() != selection;
            super.setSelected(selection);
            if (changed && selection != null) {
                SelectFromRegistryScreen.this.onPressRow.accept(selection.item);
            }
        }

        @Override
        public int getRowLeft() {
            return this.getX() + 20;
        }

        @Override
        public int getRowWidth() {
            return Math.max(0, this.width - 40);
        }

        @Override
        protected int scrollBarX() {
            return this.getRight() - this.scrollbarWidth() - 4;
        }

        void applyFilter(String search) {
            this.setFocused(null);
            this.clearEntries();
            this.setScrollAmount(0);
            String query = search.toLowerCase(Locale.ROOT);
            this.registry.entrySet().stream()
                .filter(entry -> entry.getKey().toString().contains(query))
                .sorted(Comparator.comparing(entry -> entry.getKey().toString()))
                .map(entry -> new RegistryEntry(entry.getValue(), entry.getKey().toString()))
                .forEach(this::addEntry);
        }

        private final class RegistryEntry extends Entry<RegistryEntry> {
            private final T item;
            private final String name;

            RegistryEntry(T item, String name) {
                this.item = item;
                this.name = name;
            }

            @Override
            public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
                int x = graphics.mouseX(), y = graphics.mouseY();
                float partialTick = graphics.partialTicks();
                graphics.text(SelectFromRegistryScreen.this.font, this.name, this.getContentX() + 3,
                    this.getContentYMiddle() - 4, 0xFFFFFFFF, false);
            }

            @Override
            public Component getNarration() {
                return Component.translatable("narrator.select", this.name);
            }

            @Override
            public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
                if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
                    return false;
                }
                if (RegistryList.this.getSelected() == this) {
                    SelectFromRegistryScreen.this.acceptSelection();
                } else {
                    RegistryList.this.setSelected(this);
                }
                return true;
            }

            @Override
            public boolean keyPressed(KeyEvent event) {
                if (!event.isSelection()) {
                    return false;
                }
                RegistryList.this.setSelected(this);
                SelectFromRegistryScreen.this.acceptSelection();
                return true;
            }
        }
    }
}
