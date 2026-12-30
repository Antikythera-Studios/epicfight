package yesman.epicfight.world.capabilities.emote;
import yesman.epicfight.EpicFight;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.client.online.cosmetics.Emote;
import yesman.epicfight.registry.EpicFightRegistries;

import java.util.ArrayList;
import java.util.List;

public class PlayerEmoteSlots {
    private final List<EmoteTab> emoteTabs = new ArrayList<>();

    public void serialize(CompoundTag compoundTag) {
        ListTag listTag = new ListTag();

        for (EmoteTab emoteTab : this.emoteTabs) {
            ListTag page = new ListTag();

            for (Holder.Reference<Emote> emote : emoteTab.emotes) {
                page.add(StringTag.valueOf(emote != null ? emote.getRegisteredName() : ""));
            }

            listTag.add(page);
        }
        compoundTag.put("emotes", listTag);
    }

    public CompoundTag getSerialized() {
        CompoundTag compoundTag = new CompoundTag();
        this.serialize(compoundTag);
        return compoundTag;
    }

    public void deserialize(CompoundTag compoundTag, RegistryAccess registryAccess) {
        var registry = registryAccess.lookupOrThrow(EpicFightRegistries.Keys.EMOTE);
        ListTag pages = compoundTag.getListOrEmpty("emotes");
        this.emoteTabs.clear();

        for (int index = 0; index < pages.size(); index++) {
            ListTag savedPage = pages.getListOrEmpty(index);
            EmoteTab page = new EmoteTab();
            int slots = Math.min(savedPage.size(), page.emotes.length);

            for (int slot = 0; slot < slots; slot++) {
                String name = savedPage.getStringOr(slot, "");
                if (name.isEmpty()) {
                    continue;
                }

                Identifier id = Identifier.tryParse(name);
                var holder = id == null ? null : registry.get(ResourceKey.create(EpicFightRegistries.Keys.EMOTE, id)).orElse(null);
                if (holder == null) {
                    EpicFight.LOGGER.warn("Unknown emote: {}. Ignored.", name);
                    continue;
                }
                page.emotes[slot] = holder;
            }

            if (page.hasAny()) {
                this.emoteTabs.add(page);
            }
        }

        if (this.emoteTabs.isEmpty()) {
            EmoteTab defaultPage = new EmoteTab();
            var defaults = List.of(BuiltInEmotes.FRUSTRATED, BuiltInEmotes.HOPAK, BuiltInEmotes.LAUGH,
                BuiltInEmotes.SALUTE, BuiltInEmotes.SLIT_THROAT, BuiltInEmotes.WAVE_HAND);
            for (int slot = 0; slot < defaults.size(); slot++) {
                defaultPage.emotes[slot] = registry.get(defaults.get(slot)).orElse(null);
            }
            this.emoteTabs.add(defaultPage);
        }
    }

    public void copyFrom(PlayerEmoteSlots oldData) {
        this.emoteTabs.clear();
        this.emoteTabs.addAll(oldData.emoteTabs);
    }

    public void reset(int pages) {
        this.emoteTabs.clear();

        for (int i = 0; i < pages; i++) {
            this.emoteTabs.add(new EmoteTab());
        }
    }

    public void setEmote(int pageIndex, int slotIndex, @Nullable Holder.Reference<Emote> emote) {
        if (pageIndex < 0 || this.emoteTabs.size() <= pageIndex) {
            EpicFight.LOGGER.error("Emote page index {} is out of bound {}", pageIndex, this.emoteTabs.size());
            return;
        }

        if (slotIndex < 0 || slotIndex >= 6) {
            EpicFight.LOGGER.error("Emote slot {} is not a valid index (0–5)", slotIndex);
            return;
        }

        this.emoteTabs.get(pageIndex).emotes[slotIndex] = emote;
    }

    public int tabs() {
        return this.emoteTabs.size();
    }

    public void listEmotes(EmoteIterator task) {
        int pageIndex = 0;

        for (EmoteTab emoteTab : this.emoteTabs) {
            int wheelIndex = 0;

            for (Holder.Reference<Emote> emote : emoteTab.emotes) {
                task.doWork(pageIndex, wheelIndex, emote);
                wheelIndex++;
            }

            pageIndex++;
        }
    }

    private static class EmoteTab {
        public Holder.Reference<Emote>[] emotes = new Holder.Reference[6];

        boolean hasAny() {
            for (Holder.Reference<Emote> emote : this.emotes) {
                if (emote != null) return true;
            }

            return false;
        }
    }
}
