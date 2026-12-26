package dev.qwxon.bitsntracks.client;

import com.mojang.blaze3d.pipeline.RenderCall;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.qwxon.bitsntracks.content.BntPaint;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

public final class BntTrackPaintTexture extends AbstractTexture {
    private static final String FOLDER = "textures/block/";
    private static final Map<Key, ResourceLocation> TEXTURES = new ConcurrentHashMap<>();

    private final ResourceLocation track;
    private final ResourceLocation layer;
    private final int colour;

    private BntTrackPaintTexture(ResourceLocation track, int colour) {
        this.track = track;
        this.layer = track.withPath(path -> path.replace(FOLDER, FOLDER + "track_paint/"));
        this.colour = colour;
    }

    private record Key(ResourceLocation track, int colour) {
    }

    public static ResourceLocation of(ResourceLocation track, int colour) {
        return colour == BntPaint.NONE ? track : TEXTURES.computeIfAbsent(new Key(track, colour), BntTrackPaintTexture::register);
    }

    private static ResourceLocation register(Key key) {
        ResourceLocation location = key.track().withPath(path -> path.replace(".png", String.format("/%06x", key.colour())));
        RenderCall register = () -> Minecraft.getInstance().getTextureManager().register(location, new BntTrackPaintTexture(key.track(), key.colour()));
        if (RenderSystem.isOnRenderThread()) {
            register.execute();
        } else {
            RenderSystem.recordRenderCall(register);
        }
        BntRenderTypes.painted(location);
        return location;
    }

    @Override
    public void load(ResourceManager resources) throws IOException {
        try (NativeImage image = read(resources, this.track); NativeImage paint = read(resources, this.layer)) {
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int over = paint.getPixelRGBA(x * paint.getWidth() / image.getWidth(), y * paint.getHeight() / image.getHeight());
                    image.setPixelRGBA(x, y, this.mixed(image.getPixelRGBA(x, y), over));
                }
            }
            TextureUtil.prepareImage(this.getId(), 0, image.getWidth(), image.getHeight());
            image.upload(0, 0, 0, 0, 0, image.getWidth(), image.getHeight(), false, false, false, false);
        }
    }

    private int mixed(int under, int over) {
        int strength = over >>> 24;
        int mixed = under & 0xFF000000;
        for (int channel = 0; channel < 3; channel++) {
            int shift = channel * 8;
            int dye = this.colour >> 16 - shift & 0xFF;
            int painted = (over >> shift & 0xFF) * dye / 255;
            mixed |= ((under >> shift & 0xFF) * (255 - strength) + painted * strength) / 255 << shift;
        }
        return mixed;
    }

    private static NativeImage read(ResourceManager resources, ResourceLocation location) throws IOException {
        try (InputStream stream = resources.getResourceOrThrow(location).open()) {
            return NativeImage.read(stream);
        }
    }
}
