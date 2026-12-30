package yesman.epicfight.client.gui.datapack;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.util.InclusiveRange;

public final class EditorPackMetadata {
    private EditorPackMetadata() {}

    public static JsonObject create(String description) {
        var version = SharedConstants.getCurrentVersion();
        var data = version.packVersion(PackType.SERVER_DATA);
        var assets = version.packVersion(PackType.CLIENT_RESOURCES);
        var range = data.compareTo(assets) <= 0 ? new InclusiveRange<>(data, assets) : new InclusiveRange<>(assets, data);
        var metadata = new PackMetadataSection(Component.literal(description), range);
        var pack = new JsonObject();
        var section = PackMetadataSection.forPackType(PackType.SERVER_DATA);
        pack.add(section.name(), section.codec().encodeStart(JsonOps.INSTANCE, metadata).getOrThrow());
        return pack;
    }
}
