package yesman.epicfight.world.capabilities.item;
import yesman.epicfight.EpicFight;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import yesman.epicfight.api.utils.side.ClientOnly;
import yesman.epicfight.network.server.SPDatapackSync;

import java.io.IOException;
import java.io.Reader;
import java.util.*;
import java.util.stream.Stream;
import java.util.regex.Pattern;

public class ItemKeywordReloadListener extends SimplePreparableReloadListener<Map<Identifier, List<JsonElement>>> {
	private static final String DIRECTORY = "capabilities/weapons/item_keyword";
	private static final Gson GSON = new GsonBuilder().create();
	
	private static volatile Map<Identifier, ItemRegex> regexes = Map.of();
	private static List<CompoundTag> serverRules = List.of();
	
	public static void scanDirectory(ResourceManager pResourceManager, String pName, Gson pGson, Map<Identifier, List<JsonElement>> pOutput) {
		FileToIdConverter filetoidconverter = FileToIdConverter.json(pName);
		
		for (Map.Entry<Identifier, List<Resource>> entry : filetoidconverter.listMatchingResourceStacks(pResourceManager).entrySet()) {
			Identifier resourcelocation = entry.getKey();
			Identifier resourcelocation1 = filetoidconverter.fileToId(resourcelocation);
			
			for (Resource resource : entry.getValue()) {
				try (Reader reader = resource.openAsReader()) {
					JsonElement jsonelement = GsonHelper.fromJson(pGson, reader, JsonElement.class);
					List<JsonElement> list = pOutput.computeIfAbsent(resourcelocation1, k -> new ArrayList<> ());
					list.add(jsonelement);
				} catch (IllegalArgumentException | IOException | JsonParseException jsonparseexception) {
					EpicFight.LOGGER.error("Couldn't parse data file {} from {}", resourcelocation1, resourcelocation, jsonparseexception);
				}
			}
		}
	}
	
	@Override
	protected Map<Identifier, List<JsonElement>> prepare(ResourceManager pResourceManager, ProfilerFiller pProfiler) {
		Map<Identifier, List<JsonElement>> map = new HashMap<> ();
		scanDirectory(pResourceManager, DIRECTORY, GSON, map);
		return map;
	}
	
    private static final Codec<List<String>> PATTERNS = Codec.STRING.listOf().validate(patterns -> {
        try {
            patterns.forEach(Pattern::compile);
            return com.mojang.serialization.DataResult.success(patterns);
        } catch (java.util.regex.PatternSyntaxException exception) {
            return com.mojang.serialization.DataResult.error(exception::getDescription);
        }
    });

    @Override
    protected void apply(Map<Identifier, List<JsonElement>> resources, ResourceManager resourceManager, ProfilerFiller profiler) {
        var rules = new LinkedHashMap<Identifier, ItemRegex>();
        resources.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            List<String> combined = new ArrayList<>();
            for (JsonElement element : entry.getValue()) {
                if (!element.isJsonObject() || !element.getAsJsonObject().has("regexes")) {
                    EpicFight.LOGGER.warn("Missing regexes for item keyword {}", entry.getKey());
                    continue;
                }

                PATTERNS.parse(JsonOps.INSTANCE, element.getAsJsonObject().get("regexes"))
                    .resultOrPartial(error -> EpicFight.LOGGER.warn("Invalid item keyword {}: {}", entry.getKey(), error))
                    .ifPresent(combined::addAll);
            }

            if (!combined.isEmpty()) {
                rules.put(entry.getKey(), new ItemRegex(combined));
            }
        });

        serverRules = rules.entrySet().stream().map(entry -> {
            var tag = new CompoundTag();
            tag.putString("registry_name", entry.getKey().toString());
            var patterns = new ListTag();
            entry.getValue().regexes().stream().map(StringTag::valueOf).forEach(patterns::add);
            tag.put("regexes", patterns);
            return tag;
        }).toList();
        regexes = Collections.unmodifiableMap(rules);
    }

    public static Map<Identifier, ItemRegex> getRegexes() {
        return regexes;
    }

    public static Stream<CompoundTag> getCompounds() {
        return serverRules.stream().map(CompoundTag::copy);
    }

    @ClientOnly
    public static void handleClientBoundSyncPacket(SPDatapackSync packet) {
        if (packet.packetType() != SPDatapackSync.PacketType.ITEM_KEYWORD) {
            return;
        }

        var rules = new LinkedHashMap<Identifier, ItemRegex>();
        for (CompoundTag tag : packet.tags()) {
            Identifier id = tag.getString("registry_name").map(Identifier::tryParse).orElse(null);
            if (id == null) {
                continue;
            }

            try {
                rules.put(id, ItemRegex.deserialize(tag));
            } catch (IllegalArgumentException exception) {
                EpicFight.LOGGER.warn("Invalid item keyword {}: {}", id, exception.getMessage());
            }
        }
        regexes = Collections.unmodifiableMap(rules);
    }

    @ClientOnly
    public static void resetClientRules() {
        regexes = Map.of();
    }

    public record ItemRegex(List<String> regexes) {
        public ItemRegex {
            regexes = List.copyOf(regexes);
        }

        public static ItemRegex deserialize(CompoundTag compound) {
            var patterns = compound.getList("regexes")
                .orElseThrow(() -> new IllegalArgumentException("No regexes provided"));
            return new ItemRegex(PATTERNS.parse(NbtOps.INSTANCE, patterns).getOrThrow(IllegalArgumentException::new));
        }

        public boolean matchesAny(String itemName) {
            return this.regexes.stream().anyMatch(itemName::matches);
        }
    }
}
