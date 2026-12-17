package dev.qwxon.bitsntracks.client;

import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.qwxon.bitsntracks.BntDebug;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

public final class BntFrameStats {
    private static final long SECOND = 1_000_000_000L;
    private static final double[] FRAMES = new double[4096];
    private static int count;
    private static long last;
    private static long windowStart;

    private BntFrameStats() {
    }

    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        long now = System.nanoTime();
        if (!BntDebug.FRAMES.on()) {
            last = 0L;
            count = 0;
            return;
        }
        if (last == 0L) {
            last = now;
            windowStart = now;
            return;
        }
        if (count < FRAMES.length) {
            FRAMES[count++] = (now - last) / 1.0e6;
        }
        last = now;
        if (now - windowStart < SECOND) {
            return;
        }
        double seconds = (now - windowStart) / 1.0e9;
        double[] sorted = Arrays.copyOf(FRAMES, count);
        Arrays.sort(sorted);
        double total = 0.0;
        for (double frame : sorted) {
            total += frame;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        boolean flywheel = minecraft.level != null && VisualizationManager.supportsVisualization(minecraft.level);
        BntDebug.FRAMES.log(String.format(Locale.ROOT, "fps %.1f mean %.2f ms p99 %.2f ms worst %.2f ms flywheel %s at %s",
            count / seconds,
            count > 0 ? total / count : 0.0,
            count > 0 ? sorted[Math.min(count - 1, (int) Math.floor(count * 0.99))] : 0.0,
            count > 0 ? sorted[count - 1] : 0.0,
            flywheel ? "on" : "off",
            player == null ? "-" : String.format(Locale.ROOT, "%.0f %.0f %.0f", player.getX(), player.getY(), player.getZ())));
        count = 0;
        windowStart = now;
    }
}
