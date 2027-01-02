package dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain;

import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PathedCogwheelNode;
import dev.qwxon.bitsntracks.client.BntClientCompat;
import dev.qwxon.bitsntracks.compat.BntToolgun;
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
    private static final double OVERHEAD = 0.25;
    private static final double UNDERSIDE_STEP = 0.25;
    private static final double UNDERSIDE_GAP = 1.0E-3;
    private static final double SAME_GROUND = 0.3;
    private static final double FACING_DOWN = -0.5;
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
                double[] surfaces = stage != null
                    ? stagedSurfaces(stage, base.add(runStart), along, probes, sag)
                    : surfaces(level, pose, subLevel, base.add(runStart), along, probes, sag);
                for (int probe = 1; probe < probes; probe++) {
                    double surface = surfaces[probe];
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

    private record Hit(double offset, boolean inside, boolean underside) {
    }

    private static double[] stagedSurfaces(BntPonderPhysics.Stage stage, Vec3 start, Vec3 along, int probes, double sag) {
        double[] surfaces = new double[probes + 1];
        Arrays.fill(surfaces, NO_SURFACE);
        for (int probe = 1; probe < probes; probe++) {
            surfaces[probe] = stagedSurfaceOffset(stage, start.add(along.scale((double)probe / probes)), sag);
        }
        return surfaces;
    }

    private static double[] surfaces(
        Level level, Pose3dc pose, SubLevel subLevel, Vec3 start, Vec3 along, int probes, double sag
    ) {
        double bottom = -(sag + PROBE_BELOW);
        double[] surfaces = new double[probes + 1];
        double[] overhead = new double[probes + 1];
        Arrays.fill(surfaces, NO_SURFACE);
        Arrays.fill(overhead, NO_SURFACE);
        boolean covered = false;
        for (int probe = 1; probe < probes; probe++) {
            Vec3 chord = start.add(along.scale((double)probe / probes));
            Hit hit = cast(level, pose, subLevel, chord, PROBE_ABOVE, bottom);
            while (hit != null && hit.offset() > OVERHEAD) {
                double underside = underside(level, pose, subLevel, chord, hit.offset(), bottom);
                if (Double.isNaN(underside)) {
                    break;
                }
                if (!hit.inside() && overhead[probe] <= NO_SURFACE) {
                    overhead[probe] = hit.offset();
                    covered = true;
                }
                hit = cast(level, pose, subLevel, chord, underside - UNDERSIDE_GAP, bottom);
                if (hit != null && hit.inside()) {
                    hit = null;
                }
            }
            if (hit != null) {
                surfaces[probe] = hit.offset();
            }
        }
        if (covered) {
            for (int probe = 2; probe < probes; probe++) {
                continueGround(pose, start, along, probes, surfaces, overhead, probe - 1, probe);
            }
            for (int probe = probes - 2; probe > 0; probe--) {
                continueGround(pose, start, along, probes, surfaces, overhead, probe + 1, probe);
            }
        }
        return surfaces;
    }

    private static void continueGround(
        Pose3dc pose, Vec3 start, Vec3 along, int probes, double[] surfaces, double[] overhead, int from, int to
    ) {
        if (overhead[to] <= NO_SURFACE || surfaces[from] <= NO_SURFACE) {
            return;
        }
        double known = pose.transformPosition(start.add(along.scale((double)from / probes)).add(0.0, surfaces[from], 0.0)).y;
        double next = pose.transformPosition(start.add(along.scale((double)to / probes)).add(0.0, overhead[to], 0.0)).y;
        if (Math.abs(next - known) <= SAME_GROUND) {
            surfaces[to] = overhead[to];
            overhead[to] = NO_SURFACE;
        }
    }

    private static double underside(Level level, Pose3dc pose, SubLevel subLevel, Vec3 chord, double surface, double bottom) {
        double lowest = Math.max(bottom, -surface - UNDERSIDE_STEP);
        for (double from = surface - UNDERSIDE_STEP; from >= lowest; from -= UNDERSIDE_STEP) {
            Hit hit = cast(level, pose, subLevel, chord, from, surface);
            if (hit != null && !hit.inside()) {
                return hit.underside() && hit.offset() > -surface ? hit.offset() : Double.NaN;
            }
        }
        return Double.NaN;
    }

    public static final class Overhead {
        private final Level level;
        private final Pose3dc pose;
        private final SubLevel subLevel;
        private final Vec3 start;
        private final Vec3 along;
        private final int probes;
        private final double sag;
        private double[] surfaces;

        public Overhead(Level level, Pose3dc pose, SubLevel subLevel, Vec3 start, Vec3 end, int probes, double sag) {
            this.level = level;
            this.pose = pose;
            this.subLevel = subLevel;
            this.start = start;
            this.along = end.subtract(start);
            this.probes = probes;
            this.sag = sag;
        }

        public double under(double at, Vec3 chord, double surface, boolean inside) {
            if (surface <= OVERHEAD) {
                return Double.NaN;
            }
            double underside = underside(level, pose, subLevel, chord, surface, -(sag + PROBE_BELOW));
            return Double.isNaN(underside) || !inside && continuesGround(at, pose.transformPosition(chord.add(0.0, surface, 0.0)).y)
                ? Double.NaN
                : underside - UNDERSIDE_GAP;
        }

        private boolean continuesGround(double at, double height) {
            if (surfaces == null) {
                surfaces = surfaces(level, pose, subLevel, start, along, probes, sag);
            }
            int before = Mth.floor(at * probes);
            for (int probe = Math.max(1, before); probe <= Math.min(probes - 1, before + 1); probe++) {
                if (surfaces[probe] > NO_SURFACE
                    && Math.abs(pose.transformPosition(start.add(along.scale((double)probe / probes)).add(0.0, surfaces[probe], 0.0)).y - height)
                        <= SAME_GROUND) {
                    return true;
                }
            }
            return false;
        }
    }

    private static Hit cast(Level level, Pose3dc pose, SubLevel subLevel, Vec3 chord, double from, double to) {
        Vec3 worldFrom = pose.transformPosition(chord.add(0.0, from, 0.0));
        Vec3 worldTo = pose.transformPosition(chord.add(0.0, to, 0.0));
        double reach = worldFrom.distanceTo(worldTo);
        if (reach < 1.0E-9) {
            return null;
        }

        ClipContext clipContext = new ClipContext(
            worldFrom, worldTo, Block.COLLIDER, Fluid.NONE, CollisionContext.empty());
        ((ClipContextExtension)clipContext).sable$setSubLevelIgnoring(other -> other == subLevel || BntToolgun.passable(other));

        BlockHitResult hit = level.clip(clipContext);
        if (hit.getType() == Type.MISS) {
            return null;
        }
        Vec3 location = hit.getLocation();
        Vector3d face = new Vector3d(hit.getDirection().getStepX(), hit.getDirection().getStepY(), hit.getDirection().getStepZ());
        SubLevel hitSubLevel = Sable.HELPER.getContaining(level, location);
        if (hitSubLevel != null) {
            Pose3dc hitPose = level.isClientSide ? BntClientCompat.drawnPose(hitSubLevel) : hitSubLevel.logicalPose();
            location = hitPose.transformPosition(location);
            hitPose.transformNormal(face);
        }
        double facing = face.dot(pose.transformNormal(new Vector3d(0.0, 1.0, 0.0)));
        return new Hit(from + (to - from) * (location.distanceTo(worldFrom) / reach), hit.isInside(), facing <= FACING_DOWN);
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
