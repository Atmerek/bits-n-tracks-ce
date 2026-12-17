package dev.qwxon.bitsntracks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Matrix3f;

public final class BntCogwheelCache {
    private static final long REFRESH_TICKS = 20L;
    private static final float TURN_TOLERANCE = 1.0E-4F;
    private static final ThreadLocal<Map<BlockEntity, BntCogwheelCache>> CACHES = ThreadLocal.withInitial(WeakHashMap::new);

    private final BntRecordedMesh mesh = new BntRecordedMesh();
    private final Matrix3f turn = new Matrix3f();
    private Object key;
    private boolean built;
    private long builtTick;

    public interface Draw {
        void draw(PoseStack ms, MultiBufferSource buffer);
    }

    public static void draw(BlockEntity be, Object key, PoseStack ms, MultiBufferSource buffer, Draw draw) {
        Level level = be.getLevel();
        if (key == null || level == null || level != Minecraft.getInstance().level || KineticBlockEntityRenderer.rainbowMode) {
            draw.draw(ms, buffer);
            return;
        }
        boolean shadow = BntShaderHand.shadowPass();
        Map<BlockEntity, BntCogwheelCache> caches = CACHES.get();
        BntCogwheelCache cache = shadow ? caches.get(be) : caches.computeIfAbsent(be, ignored -> new BntCogwheelCache());
        if (cache == null) {
            draw.draw(ms, buffer);
            return;
        }

        Matrix3f normal = ms.last().normal();
        long tick = level.getGameTime();
        if (!key.equals(cache.key) || !close(normal, cache.turn) || cache.built && tick - cache.builtTick >= REFRESH_TICKS) {
            if (!shadow) {
                cache.key = key;
                cache.turn.set(normal);
                cache.built = false;
            }
            draw.draw(ms, buffer);
            return;
        }
        if (!cache.built) {
            if (shadow) {
                draw.draw(ms, buffer);
                return;
            }
            PoseStack recording = new PoseStack();
            recording.last().normal().set(normal);
            cache.mesh.clear();
            draw.draw(recording, cache.mesh);
            cache.mesh.finish();
            cache.built = true;
            cache.builtTick = tick;
        }
        cache.mesh.replay(ms.last(), false, buffer, 0.0F);
    }

    private static boolean close(Matrix3f a, Matrix3f b) {
        return Math.abs(a.m00() - b.m00()) < TURN_TOLERANCE && Math.abs(a.m01() - b.m01()) < TURN_TOLERANCE
            && Math.abs(a.m02() - b.m02()) < TURN_TOLERANCE && Math.abs(a.m10() - b.m10()) < TURN_TOLERANCE
            && Math.abs(a.m11() - b.m11()) < TURN_TOLERANCE && Math.abs(a.m12() - b.m12()) < TURN_TOLERANCE
            && Math.abs(a.m20() - b.m20()) < TURN_TOLERANCE && Math.abs(a.m21() - b.m21()) < TURN_TOLERANCE
            && Math.abs(a.m22() - b.m22()) < TURN_TOLERANCE;
    }
}
