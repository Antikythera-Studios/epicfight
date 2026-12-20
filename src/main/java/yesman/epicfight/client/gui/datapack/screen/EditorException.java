package yesman.epicfight.client.gui.datapack.screen;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.jetbrains.annotations.Nullable;

import com.google.gson.JsonParseException;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/// A problem in an edited datapack, with a hint on how to fix it.
@OnlyIn(Dist.CLIENT)
public class EditorException extends IllegalStateException {
	private static final String LANG_PREFIX = "datapack_edit.error.";
	private static final int MAX_LISTED_PLACES = 5;
	private static final Map<Pattern, String> KNOWN_MESSAGES = new LinkedHashMap<> ();
	
	static {
		know("character in (?:namespace|path) of location: (.*)", "name_invalid");
		know("Can't insert .* into list of", "list_mixed");
		know("Define weapon category", "category_undefined");
		know("Can't find weapon type: (.*)", "weapon_type_unknown");
		know("number of colliders must bigger", "collider_count");
		know("(size|center) list tag must consist", "collider_vector");
		know("size of the collider must be non-negative", "collider_size");
		know("Enum name (?:null)? ?does not exist in (.*)", "value_undefined");
		know("Enum name (.*) does not exist in (.*)", "value_unknown");
		know("condition error: Skill named (.*) does not exist", "skill_unknown");
		know("condition error: (.*) not specified", "parameter_undefined");
		know("condition error: the (.*) value must be an? (.*) format", "parameter_format");
		know("condition error: invalid enum for (.*): (.*)", "parameter_invalid");
		know("No (key|value) provided", "parameter_undefined");
		know("No condition named minecraft:$", "condition_undefined");
		know("No condition named (.*)", "condition_unknown");
		know("No predicate type: (.*)", "condition_unknown");
		know("No animation named (.*)", "animation_unknown");
		know("(Phase\\d+): (.*) not specified", "phase_undefined");
		know("Animation type is not defined", "animation_type_undefined");
		know("Invalid arguments for (.*?):", "animation_incomplete");
		know("No constructor information|Missing separator", "animation_not_exported");
		know("Initializer registry name (.*) is not matching with file path (.*)", "animation_moved");
		know("No enum constant .*ItemType", "item_type_undefined");
		know("Not a JSON (?:Object|Array)", "json_content");
	}
	
	private static void know(String regex, String key) {
		KNOWN_MESSAGES.put(Pattern.compile(regex), key);
	}
	
	private final String place;
	private final String problem;
	private final Component hint;
	
	private EditorException(String place, String problem, Component hint, Throwable cause) {
		super(place == null ? problem : place + ": " + problem, cause);
		
		this.place = place;
		this.problem = problem;
		this.hint = hint;
	}
	
	/// Reads the texts from `datapack_edit.error.<key>` and `datapack_edit.error.<key>.hint`.
	public static EditorException of(String key, Object... args) {
		return create(null, key, args);
	}
	
	/// Explains an exception thrown while reading or building a datapack entry.
	public static EditorException from(Throwable throwable) {
		if (throwable instanceof EditorException editorException) {
			return editorException;
		}
		
		String message = String.valueOf(throwable.getMessage());
		
		for (Map.Entry<Pattern, String> entry : KNOWN_MESSAGES.entrySet()) {
			Matcher matcher = entry.getKey().matcher(message);
			
			if (matcher.find()) {
				Object[] args = new Object[matcher.groupCount()];
				
				for (int i = 0; i < args.length; i++) {
					args[i] = matcher.group(i + 1);
				}
				
				return create(throwable, entry.getValue(), args);
			}
		}
		
		message = message.replaceFirst("^(?:[\\w.]+(?:Exception|Error): )+", "").replaceFirst(" path \\$.*$", "");
		
		if (throwable instanceof JsonParseException || throwable instanceof CommandSyntaxException) {
			return create(throwable, "json_invalid", message);
		} else if (throwable instanceof IOException) {
			return create(throwable, "file_unreadable", message);
		}
		
		return create(throwable, "unexpected", throwable.getMessage() == null ? throwable.getClass().getSimpleName() : message);
	}
	
	private static EditorException create(Throwable cause, String key, Object... args) {
		return new EditorException(null, Component.translatable(LANG_PREFIX + key, args).getString(), Component.translatable(LANG_PREFIX + key + ".hint", args), cause);
	}
	
	/// Names the entry or the row that has the problem.
	public EditorException at(Object place) {
		return new EditorException(this.place == null ? String.valueOf(place) : place + " > " + this.place, this.problem, this.hint, this);
	}
	
	public Component toComponent() {
		return Component.literal(this.getMessage()).append("\n\n").append(Component.translatable("datapack_edit.error.how_to_fix").withStyle(ChatFormatting.GOLD)).append(this.hint.copy().withStyle(ChatFormatting.GRAY));
	}
	
	/// Explains the first problem and lists the places of the others.
	public static Component toComponent(List<EditorException> problems, @Nullable String noteKey) {
		Component component = problems.get(0).toComponent();
		
		if (problems.size() > 1) {
			String others = problems.stream().skip(1).limit(MAX_LISTED_PLACES).map((problem) -> problem.place).collect(Collectors.joining(", "));
			component = component.copy().append("\n\n").append(Component.translatable("datapack_edit.error.others", problems.size() - 1, problems.size() - 1 > MAX_LISTED_PLACES ? others + ", ..." : others));
		}
		
		return noteKey == null ? component : component.copy().append("\n\n").append(Component.translatable(noteKey));
	}
}
