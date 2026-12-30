package yesman.epicfight.data.conditions.itemstack;

import java.util.List;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.common.collect.Lists;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import yesman.epicfight.client.gui.datapack.widgets.ResizableEditBox;
import yesman.epicfight.data.conditions.Condition.ItemStackCondition;

/// Ported from Epic Fight 1.20.1 (tag_value condition was dropped upstream in 21.x but
/// datapacks written against it still ship it — e.g. simplyswords relic awakening).
///
/// In 1.21.1 items no longer carry a raw NBT tag — "tag" keys now resolve against the
/// item's data components. A key segment containing ':' (e.g.
/// `SimplySwordsComponents.simplyswords:awakening`) is resolved as a
/// [DataComponentType] id and its value is string-compared. Any other key walks the
/// `minecraft:custom_data` compound with the legacy dot/`[]` path syntax.
public class TagValueCondition extends ItemStackCondition {
	private String key;
	private String value;

	@Override
	public TagValueCondition read(CompoundTag tag) {
        this.key = tag.getString("key").orElseThrow(() -> new IllegalArgumentException("Missing tag value path"));
        Tag expected = tag.get("value");
        if (expected == null) {
            throw new IllegalArgumentException("Missing tag value");
        }
        this.value = stringValue(expected);

		return this;
	}

	@Override
	public CompoundTag serializePredicate() {
		CompoundTag tag = new CompoundTag();

		tag.putString("key", this.key);
		tag.putString("value", this.value);

		return tag;
	}

	@Override
	public boolean predicate(ItemStack itemstack) {
		// Component form: <holderClassPrefix>.<namespace:path> or bare <namespace:path>
		for (String segment : this.key.split("[.]")) {
			if (segment.indexOf(':') < 0) {
				continue;
			}

			Identifier componentId;
			try {
				componentId = Identifier.parse(segment);
			} catch (Exception e) {
				continue;
			}

			// DATA_COMPONENT_TYPE is a defaulted registry — get() on a missing id
			// silently yields minecraft:custom_data rather than null.
			if (!BuiltInRegistries.DATA_COMPONENT_TYPE.containsKey(componentId)) {
				continue;
			}

			DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(componentId);

			if (type == null) {
				continue;
			}

			Object componentValue = getComponent(itemstack, type);

			if (componentValue != null && componentValueEquals(itemstack, type, componentValue, this.value)) {
				return true;
			}
		}

		// Legacy NBT form: walk the custom_data compound with dot/[] path syntax
		String[] keys = this.key.split("[.]");
		List<Tag> visitTags = List.of(itemstack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag());

		for (String pathKey : keys) {
			visitTags = visitTags(pathKey, visitTags);
		}

		for (Tag tag : visitTags) {
			if (stringValue(tag).equals(this.value)) {
				return true;
			}
		}

		return false;
	}

	private static <T> Object getComponent(ItemStack stack, DataComponentType<T> type) {
		return stack.get(type);
	}

	/// Compares a component value against the datapack's expected string. Record-style
	/// components (e.g. simplyswords `AwakeningComponent[level]`) don't toString to the
	/// scalar the pack expects, so encode the component through its codec first — the
	/// JSON form matches what the NBT era produced (int -> "8", string -> "ns:path").
	private static <T> boolean componentValueEquals(ItemStack stack, DataComponentType<T> type, Object componentValue, String expected) {
		if (String.valueOf(componentValue).equals(expected)) {
			return true;
		}

		try {
			@SuppressWarnings("unchecked")
			T typed = (T) componentValue;
			JsonElement encoded = type.codec().encodeStart(JsonOps.INSTANCE, typed).result().orElse(null);

			if (encoded == null) {
				return false;
			}

			if (encoded.isJsonPrimitive()) {
				return encoded.getAsString().equals(expected);
			}
		} catch (RuntimeException ignored) {
		}

		return false;
	}

	@Override
	@Environment(EnvType.CLIENT)
	public List<ParameterEditor> getAcceptingParameters(Screen screen) {
		ResizableEditBox keyEditBox = new ResizableEditBox(net.minecraft.client.Minecraft.getInstance().font, 0, 0, 0, 0, Component.literal("key"), null, null);
		ResizableEditBox valueEditBox = new ResizableEditBox(net.minecraft.client.Minecraft.getInstance().font, 0, 0, 0, 0, Component.literal("value"), null, null);
		Function<Object, Tag> stringParser = (value) -> StringTag.valueOf(value.toString());
		Function<Tag, Object> stringGetter = (tag) -> tag == null ? "" : stringValue(tag);

		return List.of(ParameterEditor.of(stringParser, stringGetter, keyEditBox), ParameterEditor.of(stringParser, stringGetter, valueEditBox));
	}

    private static String stringValue(Tag value) {
        return value instanceof StringTag string ? string.value() : value.toString();
    }

    private static final Pattern LIST_INDEX = Pattern.compile("\\[([0-9]*)\\]$");

    private static List<Tag> visitTags(String segment, List<Tag> parents) {
        Matcher matcher = LIST_INDEX.matcher(segment);
        List<Tag> matches = Lists.newArrayList();
        if (!matcher.find()) {
            for (Tag parent : parents) {
                if (parent instanceof CompoundTag compound && compound.contains(segment)) {
                    matches.add(compound.get(segment));
                }
            }
            return matches;
        }

        String field = segment.substring(0, matcher.start());
        String selection = matcher.group(1);
        int index = -1;
        if (!selection.isEmpty()) {
            try {
                index = Integer.parseInt(selection);
            } catch (NumberFormatException exception) {
                return matches;
            }
        }

        for (Tag parent : parents) {
            if (parent instanceof CompoundTag compound && compound.get(field) instanceof ListTag list) {
                if (index == -1) {
                    matches.addAll(list);
                } else if (index < list.size()) {
                    matches.add(list.get(index));
                }
            }
        }
        return matches;
    }
}
