package dev.qwxon.bitsntracks.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainTextures;
import dev.qwxon.bitsntracks.content.suspension.BntBogieRenderer;
import dev.qwxon.bitsntracks.content.suspension.BntSuspensionPieceRenderer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterRenderBuffersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

public final class BntRenderTypes extends RenderType {
    private static final int BUFFER_SIZE = 262144;
    private static final Function<ResourceLocation, RenderType> TRACK = Util.memoize(texture -> create(
        "bits_n_tracks_track", DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, BUFFER_SIZE, false, false,
        CompositeState.builder()
            .setShaderState(RENDERTYPE_CUTOUT_MIPPED_SHADER)
            .setTextureState(new TextureStateShard(texture, false, true))
            .setTransparencyState(NO_TRANSPARENCY)
            .setWriteMaskState(COLOR_DEPTH_WRITE)
            .setLightmapState(LIGHTMAP)
            .setOverlayState(OVERLAY)
            .createCompositeState(false)));
    private static final RenderType SOLID = create(
        "bits_n_tracks_solid", DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, BUFFER_SIZE, true, false,
        CompositeState.builder()
            .setLightmapState(LIGHTMAP)
            .setShaderState(RENDERTYPE_SOLID_SHADER)
            .setTextureState(BLOCK_SHEET_MIPPED)
            .createCompositeState(true));
    private static final RenderType CUTOUT = create(
        "bits_n_tracks_cutout", DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, BUFFER_SIZE, true, false,
        CompositeState.builder()
            .setLightmapState(LIGHTMAP)
            .setShaderState(RENDERTYPE_CUTOUT_SHADER)
            .setTextureState(BLOCK_SHEET)
            .createCompositeState(true));
    private static final List<RenderType> FIXED = new ArrayList<>();
    private static final List<RenderType> PAINTED = new CopyOnWriteArrayList<>();

    private BntRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort,
        Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    public static RenderType track(ResourceLocation texture) {
        return TRACK.apply(texture);
    }

    static void painted(ResourceLocation texture) {
        PAINTED.add(track(texture));
    }

    public static RenderType solid() {
        return SOLID;
    }

    public static RenderType cutout() {
        return CUTOUT;
    }

    public static void register(RegisterRenderBuffersEvent event) {
        FIXED.clear();
        FIXED.add(SOLID);
        FIXED.add(CUTOUT);
        for (ResourceLocation texture : List.of(
            BntChainTextures.TRACK_BELT, BntChainTextures.TRACK_BELT_WIDE, BntChainTextures.INDUSTRIAL_BELT,
            BntChainTextures.INDUSTRIAL_BELT_WIDE, BntChainTextures.TANK_TREAD, BntChainTextures.TANK_TREAD_WIDE,
            BntChainTextures.GROUSER)) {
            FIXED.add(track(texture));
        }
        FIXED.add(RenderType.entityCutout(BntSuspensionPieceRenderer.TEXTURE));
        if (!BntBogieRenderer.TEXTURE.equals(BntSuspensionPieceRenderer.TEXTURE)) {
            FIXED.add(RenderType.entityCutout(BntBogieRenderer.TEXTURE));
        }
        FIXED.add(RenderType.entityCutout(BntBogieRenderer.LARGE_TEXTURE));
        for (RenderType type : FIXED) {
            event.registerRenderBuffer(type);
        }
    }

    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            return;
        }
        MultiBufferSource.BufferSource source = Minecraft.getInstance().renderBuffers().bufferSource();
        for (RenderType type : FIXED) {
            source.endBatch(type);
        }
        for (RenderType type : PAINTED) {
            source.endBatch(type);
        }
    }
}
