package dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain;

import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PathedCogwheelNode;
import dev.qwxon.bitsntracks.client.BntClientCompat;
import dev.qwxon.bitsntracks.content.BntCogwheelPairing;
import dev.qwxon.bitsntracks.physics.BntPhysicsTuning;
import dev.qwxon.bitsntracks.physics.BntPonderPhysics;
import dev.qwxon.bitsntracks.physics.BntRadiusProvider;
import dev.qwxon.bitsntracks.physics.CogwheelSizeHelper;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Vector3d;

public final class BntBeltDrape {
    private static final double PROBE_ABOVE = 1.25;
    private static final double PROBE_BELOW = 0.5;
    private static final double NO_SURFACE = -1.0E9;
    private static final int MAX_PROBES = 64;

    private BntBeltDrape() {
    }

    public static double[] surfaceKey(Level level, BlockPos origin) {
        if (level == null || origin == null || !BntPhysicsTuning.isBeltDrapeEnabled()
            || !(Sable.HELPER.getContaining(level, Vec3.atCenterOf(origin)) instanceof SubLevel subLevel)) {
            return new double[0];
        }
        Pose3dc pose = level.isClientSide ? BntClientCompat.drawnPose(subLevel) : subLevel.logicalPose();
        return new double[]{
            pose.position().x(), pose.position().y(), pose.position().z(),
            pose.orientation().x(), pose.orientation().y(), pose.orientation().z(), pose.orientation().w(),
            level.getGameTime() / 20L
        };
    }

    public static boolean canShapeRuns() {
        return BntPhysicsTuning.isBeltDrapeEnabled() || BntPhysicsTuning.getBeltMaxSag() > 0.0;
    }

    public static int probeCount(double span) {
        double spacing = BntPhysicsTuning.getBeltNodeSpacing();
        return Mth.clamp((int)Math.round(span / spacing), 2, MAX_PROBES);
    }

    public static Vec3 seamOffset(PathedCogwheelNode node) {
        Level level = BntRadiusProvider.level();
        BlockPos origin = BntRadiusProvider.origin();
        if (level == null || origin == null) {
            return Vec3.ZERO;
        }
        return BntCogwheelPairing.seamOffset(level.getBlockState(origin.offset(node.localPos())));
    }

    public static double[] profile(
        Vec3 runStart, Vec3 along, int probes, double sag, boolean underside
    ) {
        return profile(runStart, along, probes, sag, underside, true);
    }

    public static double[] profile(
        Vec3 runStart, Vec3 along, int probes, double sag, boolean underside, boolean clear
    ) {
        return profile(runStart, along, probes, sag, underside, clear, null);
    }

    public static double lean(Vec3 point) {
        Level level = BntRadiusProvider.level();
        BlockPos origin = BntRadiusProvider.origin();
        if (level == null || origin == null || BntPonderPhysics.stage(level) != null
            || !(Sable.HELPER.getContaining(level, Vec3.atLowerCornerOf(origin).add(point)) instanceof SubLevel subLevel)) {
            return 1.0;
        }
        Pose3dc pose = level.isClientSide ? BntClientCompat.drawnPose(subLevel) : subLevel.logicalPose();
        return pose.transformNormal(new Vector3d(0.0, 1.0, 0.0)).y;
    }

    public static double[] profile(
        Vec3 runStart, Vec3 along, int probes, double sag, boolean underside, boolean clear, double[] supports
    ) {
        return profile(runStart, along, probes, sag, underside, clear, supports, 1.0);
    }

    public static double[] profile(
        Vec3 runStart, Vec3 along, int probes, double sag, boolean underside, boolean clear, double[] supports, double lean
    ) {
        double[] ground = new double[probes + 1];
        Arrays.fill(ground, NO_SURFACE);

        Level level = BntRadiusProvider.level();
        BlockPos origin = BntRadiusProvider.origin();
        if (underside && level != null && origin != null && BntPhysicsTuning.isBeltDrapeEnabled()) {
            Vec3 base = Vec3.atLowerCornerOf(origin);
            BntPonderPhysics.Stage stage = BntPonderPhysics.stage(level);
            SubLevel subLevel = stage != null ? null : Sable.HELPER.getContaining(level, base.add(runStart));
            if (stage != null || subLevel != null) {
                Pose3dc pose = subLevel == null ? null
                    : level.isClientSide ? BntClientCompat.drawnPose(subLevel) : subLevel.logicalPose();
                double clearance = clear ? BntPhysicsTuning.getBeltSurfaceClearance() : 0.0;
                for (int probe = 1; probe < probes; probe++) {
                    Vec3 chord = runStart.add(along.scale((double)probe / probes));
                    double surface = stage != null
                        ? stagedSurfaceOffset(stage, base.add(chord), sag)
                        : surfaceOffset(level, base, pose, subLevel, chord, sag);
                    if (surface <= NO_SURFACE) {
                        continue;
                    }
                    double raw = surface + CogwheelSizeHelper.TRACK_HALF_THICKNESS;
                    ground[probe] = raw <= 0.0 ? raw : raw + Math.min(raw, clearance);
                }
            }
        }

        double[] anchored = ground.clone();
        anchored[0] = 0.0;
        anchored[probes] = 0.0;
        double[] taut = upperHull(anchored);

        double[] offsets = new double[probes + 1];
        for (int probe = 1; probe < probes; probe++) {
            double hanging = taut[probe] - lean * BntBeltTension.droopAt((double)probe / probes, sag, supports);
            offsets[probe] = Math.max(hanging, ground[probe]);
        }
        return offsets;
    }

    private static double surfaceOffset(
        Level level, Vec3 base, Pose3dc pose, SubLevel subLevel, Vec3 chord, double sag
    ) {
        double top = PROBE_ABOVE;
        double bottom = -(sag + PROBE_BELOW);
        Vec3 worldTop = pose.transformPosition(base.add(chord).add(0.0, top, 0.0));
        Vec3 worldBottom = pose.transformPosition(base.add(chord).add(0.0, bottom, 0.0));

        double reach = worldTop.distanceTo(worldBottom);
        if (reach < 1.0E-9) {
            return NO_SURFACE;
        }

        ClipContext clipContext = new ClipContext(
            worldTop, worldBottom, Block.COLLIDER, Fluid.NONE, CollisionContext.empty());
        ((ClipContextExtension)clipContext).sable$setSubLevelIgnoring(other -> other == subLevel);

        BlockHitResult hit = level.clip(clipContext);
        if (hit.getType() == Type.MISS) {
            return NO_SURFACE;
        }
        Vec3 location = hit.getLocation();
        SubLevel hitSubLevel = Sable.HELPER.getContaining(level, location);
        if (hitSubLevel != null) {
            location = (level.isClientSide ? BntClientCompat.drawnPose(hitSubLevel) : hitSubLevel.logicalPose()).transformPosition(location);
        }
        return top + (bottom - top) * (location.distanceTo(worldTop) / reach);
    }

    private static double stagedSurfaceOffset(BntPonderPhysics.Stage stage, Vec3 point, double sag) {
        double top = PROBE_ABOVE;
        double bottom = -(sag + PROBE_BELOW);
        Vec3 worldTop = stage.toWorld(point.add(0.0, top, 0.0));
        Vec3 worldBottom = stage.toWorld(point.add(0.0, bottom, 0.0));
        double reach = worldTop.y - worldBottom.y;
        double ground = stage.groundAt((worldTop.x + worldBottom.x) * 0.5, (worldTop.z + worldBottom.z) * 0.5);
        if (reach < 1.0E-9 || Double.isNaN(ground) || ground < worldBottom.y) {
            return NO_SURFACE;
        }
        double along = Mth.clamp((worldTop.y - ground) / reach, 0.0, 1.0);
        return top + (bottom - top) * along;
    }

    private static double[] upperHull(double[] heights) {
        int count = heights.length;
        int[] stack = new int[count];
        int size = 0;

        for (int i = 0; i < count; i++) {
            if (heights[i] <= NO_SURFACE) {
                continue;
            }
            while (size >= 2 && turnsUpward(stack[size - 2], stack[size - 1], i, heights)) {
                size--;
            }
            stack[size++] = i;
        }

        double[] hull = new double[count];
        for (int segment = 0; segment + 1 < size; segment++) {
            int from = stack[segment];
            int to = stack[segment + 1];
            for (int i = from; i <= to; i++) {
                hull[i] = heights[from] + (heights[to] - heights[from]) * ((double)(i - from) / (to - from));
            }
        }
        return hull;
    }

    private static boolean turnsUpward(int a, int b, int c, double[] heights) {
        return (b - a) * (heights[c] - heights[a]) - (heights[b] - heights[a]) * (c - a) >= 0.0;
    }
}
