package yesman.epicfight.world.capabilities.emote;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import yesman.epicfight.client.online.cosmetics.Emote;
import yesman.epicfight.main.EpicFightMod;

/// The emotes a player put in the emote wheel, in pages of six
public class PlayerEmoteSlots {
	public static final int EMOTES_PER_PAGE = 6;
	public static final int MAX_PAGES = 9;
	
	private static final List<ResourceKey<Emote>> DEFAULT_EMOTES = List.of(
		BuiltInEmotes.FRUSTRATED,
		BuiltInEmotes.HOPAK,
		BuiltInEmotes.LAUGH,
		BuiltInEmotes.SALUTE,
		BuiltInEmotes.SLIT_THROAT,
		BuiltInEmotes.WAVE_HAND
	);
	
	private final List<Holder.Reference<Emote>[]> pages = new ArrayList<>();
	
	public void serialize(CompoundTag compound) {
		ListTag pagesTag = new ListTag();
		
		for (Holder.Reference<Emote>[] page : this.pages) {
			ListTag pageTag = new ListTag();
			
			for (Holder.Reference<Emote> emote : page) {
				pageTag.add(StringTag.valueOf(emote == null ? "" : emote.key().location().toString()));
			}
			
			pagesTag.add(pageTag);
		}
		
		compound.put("emotes", pagesTag);
	}
	
	public CompoundTag getSerialized() {
		CompoundTag compound = new CompoundTag();
		this.serialize(compound);
		return compound;
	}
	
	/// Reads the pages and drops empty ones. Gives the default emotes when nothing is left.
	public void deserialize(CompoundTag compound, RegistryAccess registryAccess) {
		HolderLookup.RegistryLookup<Emote> emotes = registryAccess.lookupOrThrow(Emote.REGISTRY_KEY);
		ListTag pagesTag = compound.getList("emotes", Tag.TAG_LIST);
		this.pages.clear();
		
		for (int i = 0; i < Math.min(pagesTag.size(), MAX_PAGES); i++) {
			ListTag pageTag = pagesTag.getList(i);
			Holder.Reference<Emote>[] page = emptyPage();
			boolean hasEmote = false;
			
			for (int j = 0; j < Math.min(pageTag.size(), EMOTES_PER_PAGE); j++) {
				String name = pageTag.getString(j);
				ResourceLocation id = name.isEmpty() ? null : ResourceLocation.tryParse(name);
				page[j] = id == null ? null : emotes.get(ResourceKey.create(Emote.REGISTRY_KEY, id)).orElse(null);
				hasEmote |= page[j] != null;
				
				if (page[j] == null && !name.isEmpty()) {
					EpicFightMod.LOGGER.warn("Unknown emote {}, ignored", name);
				}
			}
			
			if (hasEmote) {
				this.pages.add(page);
			}
		}
		
		if (this.pages.isEmpty()) {
			this.addPage();
			
			for (int i = 0; i < EMOTES_PER_PAGE; i++) {
				this.setEmote(0, i, emotes.get(DEFAULT_EMOTES.get(i)).orElse(null));
			}
		}
	}
	
	public void copyFrom(PlayerEmoteSlots other) {
		this.pages.clear();
		other.pages.forEach(page -> this.pages.add(page.clone()));
	}
	
	public int tabs() {
		return this.pages.size();
	}
	
	@Nullable
	public Holder.Reference<Emote> getEmote(int page, int slot) {
		return this.pages.get(page)[slot];
	}
	
	public void setEmote(int page, int slot, @Nullable Holder.Reference<Emote> emote) {
		this.pages.get(page)[slot] = emote;
	}
	
	public void addPage() {
		this.pages.add(emptyPage());
	}
	
	public void removePage(int page) {
		this.pages.remove(page);
	}
	
	@SuppressWarnings("unchecked")
	private static Holder.Reference<Emote>[] emptyPage() {
		return new Holder.Reference[EMOTES_PER_PAGE];
	}
}
