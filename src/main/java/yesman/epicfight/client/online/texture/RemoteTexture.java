package yesman.epicfight.client.online.texture;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.slf4j.Logger;

public final class RemoteTexture {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final java.util.Map<Identifier, TextureResources> uploaded = new java.util.HashMap<>();

    public static void shutdown(Minecraft client) {
        uploaded.forEach((id, resources) -> {
            client.getTextureManager().release(id);
            resources.close();
        });
        uploaded.clear();
    }

    private RemoteTexture() {}

    public static void download(Identifier location, String url) {
        var client = Minecraft.getInstance();
        Util.backgroundExecutor().execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) URI.create(url).toURL().openConnection(client.getProxy());
                int status = connection.getResponseCode();
                if (status / 100 != 2) {
                    LOGGER.warn("Remote texture {} returned HTTP {}", location, status);
                    return;
                }
                try (InputStream input = connection.getInputStream()) {
                    NativeImage image = NativeImage.read(input);
                    client.execute(() -> register(client, location, image));
                }
            } catch (IOException | IllegalArgumentException failure) {
                LOGGER.warn("Could not load remote texture {}", location, failure);
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    private static void register(Minecraft client, Identifier location, NativeImage image) {
        TextureResources texture;
        try (image) {
            texture = TextureResources.from2dImage(location::toString, image);
        } catch (RuntimeException failure) {
            LOGGER.warn("Could not upload remote texture {}", location, failure);
            return;
        }
        client.getTextureManager().registerProvider(location, new ExternalTextureProvider(texture));
        var old = uploaded.put(location, texture);
        if (old != null) old.close();
    }
}
