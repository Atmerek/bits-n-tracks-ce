package dev.qwxon.bitsntracks.physics;

import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviour;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PathedCogwheelNode;
import com.kipti.bnb.content.kinetics.cogwheel_chain.types.CogwheelChainType;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.access.BntChainGeometryRefresh;
import dev.qwxon.bitsntracks.access.KineticBlockEntityPhysicsAccess;
import dev.qwxon.bitsntracks.compat.BntToolgun;
import dev.qwxon.bitsntracks.content.BntCogwheelPairing;
import dev.qwxon.bitsntracks.content.BntCogwheelWidth;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltDrape;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltLinks;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltPath;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltSlack;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltSolver;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltTension;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainEngagement;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChains;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainGeometry;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntGrousers;
import dev.qwxon.bitsntracks.content.suspension.BntSuspension;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.math.OrientedBoundingBox3d;
import dev.ryanhcode.sable.api.physics.force.ForceTotal;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Vec3i;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public final class BntBeltContacts {
    private static final double CAST_HEADROOM = 0.75;
    private static final double BURIED_HEADROOM = 2.0;
    private static final double WHEEL_SWEEP = Math.PI / 2.0;
    private static final double FLANGE_LIP = 1.0 / 16.0;
    private static final int SIDE_SPOKES = 6;
    private static final double SIDE_RING = 0.6;
    private static final double SIDE_FACING = 0.5;
    private static final double CAST_DROP = 2.0;
    private static final double ENGAGE = 1.0 / 64.0;
    private static final double WET_DEPTH = 0.25;
    private static final int EDGE_STEPS = 5;
    private static final double WALL_HEADROOM = 0.75;
    private static final double WALL_REACH = 0.25;
    private static final double REACH_LEAD = 1.5;
    private static final double RUN_PARALLEL = 0.95;
    private static final double ARC_FLOOR = 0.94;
    static final double STEP_HEIGHT = 1.125;
    private static final double STEP_CLEARANCE = 0.5;
    private static final double LEDGE_HEIGHT = 2.25;
    private static final double FACING_LEVEL = 0.5;
    private static final double MIN_ARC = 1.0E-3;
    private static final double TAU = Math.PI * 2.0;
    private static final double EDGE_REACH = 0.125;
    private static final double EDGE_DIVE = 1.0E-3;
    private static final double EDGE_PARALLEL = 0.05;

    private BntBeltContacts() {
    }

    public static final class BntBeltContact {
        ServerSubLevel subLevel;
        Vector3d forcePoint;
        Vector3d normal;
        Vector3d velocity;
        double approach;
        double penetration;
        double normalMass;
        BntGround.Surface ground;
        @Nullable
        SubLevel under;
        BlockPos groundPos;
        Direction groundFace;
        double support;
        double length;
        double coverage = 1.0;
        Axis axis;
        BlockPos tread;
        boolean wall;
        boolean flange;
        @Nullable
        Vector3d outward;
    }

    private static final class Stretch {
        @Nullable
        BntBeltContact edge;
        @Nullable
        BntBeltContact contact;
        double coverage;

        void next(DoubleFunction<BntBeltContact> probe, int sample, int samples) {
            double start = (double)sample / samples;
            double middle = (sample + 0.5) / samples;
            double end = (sample + 1.0) / samples;
            BntBeltContact atMiddle = probe.apply(middle);
            BntBeltContact atEnd = probe.apply(end);
            double[] covered = new double[2];
            cover(probe, start, this.edge != null, middle, atMiddle != null, covered);
            cover(probe, middle, atMiddle != null, end, atEnd != null, covered);
            this.edge = atEnd;
            this.coverage = Mth.clamp(covered[0] * samples, 0.0, 1.0);
            this.contact = null;
            if (this.coverage > 1.0E-6) {
                double centre = covered[1] / covered[0];
                BntBeltContact found = Math.abs(centre - middle) < 1.0E-9 && atMiddle != null ? atMiddle : probe.apply(centre);
                this.contact = found != null ? found : atMiddle != null ? atMiddle : atEnd;
            }
            if (this.contact == null) {
                this.coverage = 0.0;
            }
        }
    }

    public record BntTread(
        boolean driven, double surfaceSpeed, double brake, @Nullable CogwheelChainType type, double width, boolean grousers,
        BntPowerDrive.Meter power, List<BntFlangedCogwheelBlockEntity> carriers
    ) {
    }

    public static final class BntBeltWeight {
        private KineticBlockEntityPhysicsAccess carrier;
        private ServerSubLevel subLevel;
        private Vector3d forcePoint;
        private double mass;

        public ServerSubLevel subLevel() {
            return this.subLevel;
        }

        public Vector3dc forcePoint() {
            return this.forcePoint;
        }

        public double mass() {
            return this.mass;
        }
    }

    public static final class BntBeltPaddle {
        ServerSubLevel subLevel;
        final Vector3d forcePoint = new Vector3d();
        double wetLength;
        Axis axis;
        BlockPos tread;
        boolean centred;
    }

    public record BntBeltLoads(
        List<BntBeltContact> contacts, List<BntBeltWeight> weights, Map<BlockPos, BntTread> treads, Map<BlockPos, BntBeltPaddle> paddles
    ) {
        public boolean isEmpty() {
            return this.contacts.isEmpty() && this.weights.isEmpty() && this.paddles.isEmpty();
        }
    }

    public static BntBeltLoads build(
        ServerSubLevel subLevel, List<KineticBlockEntity> wheels, Level level, List<ServerSubLevel> assembly, double timeStep
    ) {
        BntBeltLoads loads = new BntBeltLoads(new ArrayList<>(), new ArrayList<>(), new HashMap<>(), new HashMap<>());
        if (wheels.isEmpty()) {
            return loads;
        }

        MassData massData = subLevel.getMassTracker();
        boolean valid = massData != null && !massData.isInvalid() && massData.getCenterOfMass() != null;
        boolean sampled = BntPhysicsTuning.isBeltCollisionEnabled() && valid;
        boolean paddling = BntPhysicsTuning.getWaterSpeed() > 0.0 && valid;

        Map<BlockPos, Double> brakes = new LinkedHashMap<>();
        Map<BlockPos, Float> speeds = new LinkedHashMap<>();
        for (KineticBlockEntity wheel : wheels) {
            KineticBlockEntity track = BntCogwheelPairing.beltTwin(wheel);
            BlockPos controllerPos = BntChains.controllerPos(track);
            if (controllerPos == null) {
                continue;
            }
            brakes.computeIfAbsent(controllerPos, ignored -> BntBrakes.track(level, track));
            speeds.putIfAbsent(controllerPos, track.getSpeed());
        }

        Pose3d pose = subLevel.logicalPose();
        double reach = sampled ? reach(level, wheels, timeStep) : WALL_REACH;
        for (Map.Entry<BlockPos, Double> entry : brakes.entrySet()) {
            BlockPos controllerPos = entry.getKey();
            CogwheelChain chain = BntChains.chainAt(level, controllerPos);
            if (chain == null) {
                continue;
            }

            List<PathedCogwheelNode> latched = chain instanceof BntChainGeometryRefresh refreshable
                ? refreshable.bnt$latchedBeltOrder()
                : List.of();
            try (BntRadiusProvider.Scope ignored = BntRadiusProvider.at(level, controllerPos)) {
                loads.treads().put(controllerPos,
                    tread(level, controllerPos, chain, BntChains.beltOrder(level, controllerPos), entry.getValue()));
                if ((sampled || paddling) && latched.size() >= 2) {
                    spans(loads, level, subLevel, pose, massData, controllerPos, latched, speeds.getOrDefault(controllerPos, 0.0F),
                        sampled, paddling, assembly, reach);
                }
            }
        }
        if (sampled) {
            for (KineticBlockEntity wheel : wheels) {
                wheelWalls(loads, level, subLevel, pose, massData, wheel, assembly, reach);
            }
        }
        return loads;
    }

    private static double reach(Level level, List<KineticBlockEntity> wheels, double timeStep) {
        double fastest = 0.0;
        for (KineticBlockEntity wheel : wheels) {
            fastest = Math.max(fastest, Sable.HELPER.getVelocity(level, JOMLConversion.atCenterOf(wheel.getBlockPos())).length());
        }
        return Math.max(WALL_REACH, fastest * timeStep * REACH_LEAD);
    }

    private static void wheelWalls(
        BntBeltLoads loads, Level level, ServerSubLevel subLevel, Pose3d pose, MassData massData, KineticBlockEntity wheel,
        List<ServerSubLevel> assembly, double reach
    ) {
        BlockState state = wheel.getBlockState();
        CogwheelChainBehaviour behaviour = BntCogwheelPairing.beltTwin(wheel).getBehaviour(CogwheelChainBehaviour.TYPE);
        if (behaviour != null && behaviour.isPartOfChain() || !state.hasProperty(BlockStateProperties.AXIS)) {
            return;
        }
        Axis axis = state.getValue(BlockStateProperties.AXIS);
        Direction up = BntSuspension.up(wheel);
        Vec3 centre = BntPhysicsEvents.wheelCentre(wheel);
        double radius = BntPhysicsEvents.wheelRadius(wheel);
        double support = BntTuning.SUPPORT.scale(wheel);
        if (up.getAxis() != axis) {
            Vec3 upward = BntSuspension.vector(up);
            double lift = up == Direction.UP ? liftRoom(wheel) : 0.0;
            double from = Math.atan2(BntChainGeometry.planarY(upward, axis), BntChainGeometry.planarX(upward, axis)) - WHEEL_SWEEP;
            double sweep = WHEEL_SWEEP * 2.0;
            double length = radius * sweep;
            double ledge = up == Direction.UP ? pose.transformPosition(centre).y - radius + STEP_HEIGHT : Double.NEGATIVE_INFINITY;
            DoubleFunction<BntBeltContact> probe = along -> {
                double angle = from + sweep * along;
                Vec3 outward = BntBeltPath.fromPlanar(Math.cos(angle), Math.sin(angle), 0.0, axis);
                return wallSample(level, subLevel, pose, massData, centre, centre.add(outward.scale(radius)), outward, assembly, false, lift,
                    ledge, reach);
            };
            faces(loads, probe, BntBeltDrape.probeCount(length), length, support, axis, wheel.getBlockPos());
        }
        double half = BntCogwheelWidth.trackPixels(BntCogwheelWidth.quarters(state)) / 32.0 + FLANGE_LIP;
        Vec3i step = Direction.get(Direction.AxisDirection.POSITIVE, axis).getNormal();
        Vec3 across = new Vec3(step.getX(), step.getY(), step.getZ());
        int points = SIDE_SPOKES + 1;
        for (int sign = -1; sign <= 1; sign += 2) {
            Vec3 outward = across.scale(sign);
            for (int spoke = 0; spoke < points; spoke++) {
                double angle = TAU * spoke / SIDE_SPOKES;
                Vec3 at = spoke == SIDE_SPOKES
                    ? centre
                    : centre.add(BntBeltPath.fromPlanar(Math.cos(angle), Math.sin(angle), 0.0, axis).scale(radius * SIDE_RING));
                BntBeltContact contact = sideSample(level, subLevel, pose, massData, at, at.add(outward.scale(half)), outward, assembly, reach);
                if (contact != null) {
                    contact.flange = true;
                    add(loads, contact, 1.0 / points, support * (BntCogwheelPairing.isWide(state) ? 0.5 : 1.0), radius * 2.0, axis,
                        wheel.getBlockPos());
                }
            }
        }
    }

    @Nullable
    private static BntBeltContact sideSample(
        Level level, ServerSubLevel subLevel, Pose3d pose, MassData massData, Vec3 from, Vec3 surface, Vec3 outward,
        List<ServerSubLevel> assembly, double reach
    ) {
        ClipContext clipContext = new ClipContext(
            pose.transformPosition(from), pose.transformPosition(surface.add(outward.scale(reach))),
            ClipContext.Block.COLLIDER, Fluid.NONE, CollisionContext.empty());
        ((ClipContextExtension)clipContext).sable$setSubLevelIgnoring(other -> other == subLevel || assembly.contains(other) || BntToolgun.passable(other));
        BlockHitResult hit = level.clip(clipContext);
        if (hit.getType() == Type.MISS || hit.isInside()) {
            return null;
        }
        SubLevel hitSubLevel = Sable.HELPER.getContaining(level, hit.getLocation());
        Vec3i face = hit.getDirection().getNormal();
        Vector3d normal = new Vector3d(face.getX(), face.getY(), face.getZ());
        if (hitSubLevel != null) {
            hitSubLevel.logicalPose().transformNormal(normal);
        }
        Vec3 worldOutward = pose.transformNormal(outward);
        double facing = -(normal.x * worldOutward.x + normal.y * worldOutward.y + normal.z * worldOutward.z);
        if (facing < SIDE_FACING) {
            return null;
        }
        Vec3 worldHit = hitSubLevel == null ? hit.getLocation() : hitSubLevel.logicalPose().transformPosition(hit.getLocation());
        Vec3 localHit = pose.transformPositionInverse(worldHit);
        double depth = surface.subtract(localHit).dot(outward);
        if (Math.abs(normal.y) < FACING_LEVEL) {
            normal.set(-worldOutward.x, -worldOutward.y, -worldOutward.z);
        } else {
            depth *= facing;
        }
        if (depth <= ENGAGE - reach) {
            return null;
        }
        return wallContact(level, subLevel, pose, massData, localHit, normal, depth, hit, outward);
    }

    private static BntTread tread(
        Level level, BlockPos controllerPos, CogwheelChain chain, List<PathedCogwheelNode> nodes, double brake
    ) {
        double lowest = Double.MAX_VALUE;
        double surfaceSpeed = 0.0;
        BntPowerDrive.Meter power = new BntPowerDrive.Meter();
        boolean turning = false;
        List<BntFlangedCogwheelBlockEntity> carriers = new ArrayList<>();
        for (PathedCogwheelNode node : nodes) {
            BlockPos nodePos = controllerPos.offset(node.localPos());
            if (!(level.getBlockEntity(nodePos) instanceof KineticBlockEntity kinetic)
                || !BntChainEngagement.isEngaged(kinetic.getBehaviour(CogwheelChainBehaviour.TYPE))) {
                continue;
            }
            power.add(kinetic);
            if (kinetic instanceof BntFlangedCogwheelBlockEntity cogwheel && cogwheel.bnt$isPhysicsEnabled()) {
                carriers.add(cogwheel);
            }
            turning |= kinetic.getSpeed() != 0.0F;
            double y = BntBeltLinks.drawnCentre(level, controllerPos, node).y + BntTrackFloor.at(level, kinetic);
            if (y < lowest) {
                lowest = y;
                surfaceSpeed = BntPhysicsEvents.surfaceSpeed(
                    CogwheelSizeHelper.getChainRadius(level.getBlockState(nodePos).getBlock()), kinetic.getSpeed());
            }
        }
        BlockEntity controller = level.getBlockEntity(controllerPos);
        int quarters = controller instanceof KineticBlockEntity kinetic
            ? BntCogwheelWidth.chainQuarters(kinetic)
            : BntCogwheelWidth.SINGLE;
        boolean rolls = controller instanceof BntFlangedCogwheelBlockEntity cogwheel && cogwheel.trackRolls();
        return new BntTread(lowest < Double.MAX_VALUE && (turning || !rolls), surfaceSpeed, brake, chain.getChainType(),
            BntCogwheelWidth.trackPixels(quarters) / 16.0, BntGrousers.accepts(chain) && BntGrousers.fitted(controller), power, carriers);
    }

    private static void spans(
        BntBeltLoads loads, Level level, ServerSubLevel subLevel, Pose3d pose, MassData massData,
        BlockPos controllerPos, List<PathedCogwheelNode> nodes, float speed, boolean probeGround, boolean paddling,
        List<ServerSubLevel> assembly, double reach
    ) {
        Axis axis = BntChainGeometry.sharedAxis(nodes);
        if (axis == null || axis == Axis.Y) {
            return;
        }

        int count = nodes.size();
        double[] planarU = new double[count];
        double[] planarV = new double[count];
        double[] alongAxis = new double[count];
        double[] radii = new double[count];
        int[] sides = new int[count];
        double[] support = new double[count];
        double[] room = new double[count];
        float tension = BntBeltTension.at(level, controllerPos);
        double averageY = 0.0;

        for (int i = 0; i < count; i++) {
            PathedCogwheelNode node = nodes.get(i);
            BlockPos nodePos = controllerPos.offset(node.localPos());
            BlockEntity nodeBe = level.getBlockEntity(nodePos);
            Vec3 centre = BntBeltLinks.drawnCentre(level, controllerPos, node)
                .add(0.0, nodeBe instanceof KineticBlockEntity wheel ? BntTrackFloor.at(level, wheel) : 0.0, 0.0);
            support[i] = BntTuning.SUPPORT.scale(nodeBe);
            room[i] = nodeBe instanceof KineticBlockEntity wheel ? liftRoom(wheel) : 0.0;
            planarU[i] = BntChainGeometry.planarX(centre, axis);
            planarV[i] = BntChainGeometry.planarY(centre, axis);
            alongAxis[i] = BntBeltPath.axisCoord(centre, axis);
            radii[i] = BntChainGeometry.trackRadius(node);
            sides[i] = node.side();
            averageY += centre.y;
        }
        averageY /= count;

        double[][] runs = new double[count][];
        double[] runLengths = new double[count];
        for (int i = 0; i < count; i++) {
            int next = (i + 1) % count;
            if (next == i) {
                continue;
            }
            runs[i] = BntBeltPath.tangent(
                planarU[i], planarV[i], sides[i] * radii[i],
                planarU[next], planarV[next], sides[next] * radii[next]);
            runLengths[i] = runs[i] == null ? 0.0 : runs[i][0];
        }

        int links = BntBeltLinks.resolve(level, controllerPos, tension);
        double surplus = BntBeltLinks.liveSurplus(level, controllerPos, links, tension,
            BntBeltLinks.drawnTautLength(level, controllerPos, nodes));
        double[] slack = BntBeltSlack.distribute(
            runLengths, surplus, BntBeltSlack.tightRun(nodes, speed), speed);
        double massPerBlock = BntPhysicsTuning.getBeltMassPerBlock();
        double scale = BntBeltTension.supportScale(tension);

        for (int i = 0; i < count; i++) {
            double[] run = runs[i];
            if (run == null || run[0] < 1.0E-4) {
                continue;
            }
            int next = (i + 1) % count;

            double startU = planarU[i] + run[1];
            double startV = planarV[i] + run[2];
            double endU = planarU[next] + run[3];
            double endV = planarV[next] + run[4];

            Vec3 midpoint = BntBeltPath.fromPlanar(
                (startU + endU) * 0.5, (startV + endV) * 0.5, (alongAxis[i] + alongAxis[next]) * 0.5, axis);
            boolean underside = midpoint.y <= averageY;

            int samples = BntBeltDrape.probeCount(run[0]);
            double runSupport = scale * (support[i] + support[next]) * 0.5;
            double sag = BntBeltTension.sagFromSurplus(run[0], slack[i]);
            double segmentMass = massPerBlock * run[0] / samples;
            double fromAxis = alongAxis[i];
            double toAxis = alongAxis[next];
            DoubleFunction<Vec3> chordAt = along -> BntBeltPath.fromPlanar(
                Mth.lerp(along, startU, endU),
                Mth.lerp(along, startV, endV),
                Mth.lerp(along, fromAxis, toAxis),
                axis);
            BntBeltDrape.Overhead overhead = new BntBeltDrape.Overhead(
                level, pose, subLevel, chordAt.apply(0.0), chordAt.apply(1.0), samples, sag);
            DoubleFunction<BntBeltContact> probe = along -> sample(level, subLevel, pose, massData,
                chordAt.apply(along).subtract(0.0, CogwheelSizeHelper.TRACK_HALF_THICKNESS, 0.0), BntBeltTension.droopAt(along, sag),
                overhead, along);
            Stretch stretch = new Stretch();
            stretch.edge = underside && probeGround ? probe.apply(0.0) : null;
            for (int sample = 0; sample < samples; sample++) {
                double middle = (sample + 0.5) / samples;
                double coverage = 0.0;
                if (underside && probeGround) {
                    stretch.next(probe, sample, samples);
                    if (stretch.contact != null) {
                        coverage = stretch.coverage;
                        add(loads, stretch.contact, coverage, runSupport, run[0] / samples, axis, controllerPos);
                    }
                }
                double hanging = segmentMass * (1.0 - coverage);
                if (probeGround && hanging > 0.0) {
                    Vec3 point = chordAt.apply(middle).subtract(0.0, BntBeltTension.droopAt(middle, sag), 0.0);
                    BntBeltWeight weight = new BntBeltWeight();
                    weight.subLevel = subLevel;
                    weight.forcePoint = new Vector3d(point.x, point.y, point.z);
                    weight.mass = hanging;
                    loads.weights().add(weight);
                }
                if (paddling && underside && coverage < 1.0) {
                    Vec3 point = chordAt.apply(middle)
                        .subtract(0.0, BntBeltTension.droopAt(middle, sag) + CogwheelSizeHelper.TRACK_HALF_THICKNESS, 0.0);
                    double wet = submersion(level, pose, point) * (1.0 - coverage) * run[0] / samples;
                    if (wet > 0.0) {
                        BntBeltPaddle paddle = loads.paddles().computeIfAbsent(controllerPos, ignored -> new BntBeltPaddle());
                        paddle.subLevel = subLevel;
                        paddle.axis = axis;
                        paddle.tread = controllerPos;
                        paddle.forcePoint.add(point.x * wet, point.y * wet, point.z * wet);
                        paddle.wetLength += wet;
                    }
                }
            }
        }
        BntBeltPaddle paddle = loads.paddles().get(controllerPos);
        if (paddle != null && paddle.wetLength > 0.0 && !paddle.centred) {
            paddle.forcePoint.div(paddle.wetLength);
            paddle.centred = true;
        }

        if (probeGround) {
            walls(loads, level, subLevel, pose, massData, controllerPos, axis, runs, planarU, planarV, alongAxis, radii, sides, support, room,
                scale, assembly, reach);
        }
    }

    private static double liftRoom(KineticBlockEntity wheel) {
        BntSuspension.Arm arm = BntSuspension.arm(wheel);
        return arm == null
            ? 0.0
            : Math.max(0.0, arm.upTravel(BntSuspension.travel(wheel)) + BntPhysicsEvents.getRawRenderExtension(wheel, 1.0F));
    }

    private static boolean swingsOver(Vec3 corner, Vec3 centre, Vector3d up, double radius, double room) {
        Vec3 toCentre = centre.subtract(corner);
        double below = toCentre.x * up.x + toCentre.y * up.y + toCentre.z * up.z;
        if (room <= 0.0 || below <= 0.0) {
            return false;
        }
        double ahead = toCentre.lengthSqr() - below * below;
        return Math.sqrt(Math.max(0.0, radius * radius - ahead)) - below <= room;
    }

    private static void walls(
        BntBeltLoads loads, Level level, ServerSubLevel subLevel, Pose3d pose, MassData massData, BlockPos controllerPos,
        Axis axis, double[][] runs, double[] planarU, double[] planarV, double[] alongAxis, double[] radii, int[] sides,
        double[] support, double[] room, double scale, List<ServerSubLevel> assembly, double reach
    ) {
        int count = runs.length;
        double area = 0.0;
        for (int i = 0; i < count; i++) {
            double[] run = runs[i];
            int next = (i + 1) % count;
            double[] following = runs[next];
            if (run == null || following == null) {
                continue;
            }
            double startU = planarU[i] + run[1];
            double startV = planarV[i] + run[2];
            double endU = planarU[next] + run[3];
            double endV = planarV[next] + run[4];
            double nextU = planarU[next] + following[1];
            double nextV = planarV[next] + following[2];
            area += startU * endV - endU * startV + endU * nextV - nextU * endV;
        }
        if (Math.abs(area) < 1.0E-6) {
            return;
        }
        int convexSide = area > 0.0 ? -1 : 1;
        double half = CogwheelSizeHelper.TRACK_HALF_THICKNESS;
        double bottom = Double.POSITIVE_INFINITY;
        for (int i = 0; i < count; i++) {
            Vec3 centre = pose.transformPosition(BntBeltPath.fromPlanar(planarU[i], planarV[i], alongAxis[i], axis));
            bottom = Math.min(bottom, centre.y - radii[i] - half);
        }
        double ledge = bottom + LEDGE_HEIGHT;

        for (int i = 0; i < count; i++) {
            double[] run = runs[i];
            double signed = sides[i] * radii[i];
            if (run == null || run[0] < 1.0E-4 || Math.abs(signed) < 1.0E-6) {
                continue;
            }
            int next = (i + 1) % count;
            Vec3 outward = BntBeltPath.fromPlanar(convexSide * run[1] / signed, convexSide * run[2] / signed, 0.0, axis);
            double startU = planarU[i] + run[1];
            double startV = planarV[i] + run[2];
            double endU = planarU[next] + run[3];
            double endV = planarV[next] + run[4];
            double fromAxis = alongAxis[i];
            double toAxis = alongAxis[next];
            double lift = Math.min(room[i], room[next]);
            DoubleFunction<BntBeltContact> probe = along -> {
                Vec3 surface = BntBeltPath.fromPlanar(
                    Mth.lerp(along, startU, endU), Mth.lerp(along, startV, endV), Mth.lerp(along, fromAxis, toAxis), axis)
                    .add(outward.scale(half));
                return wallSample(level, subLevel, pose, massData, surface.subtract(outward.scale(half + WALL_HEADROOM)), surface, outward,
                    assembly, true, lift, ledge, reach);
            };
            faces(loads, probe, BntBeltDrape.probeCount(run[0]), run[0], scale * (support[i] + support[next]) * 0.5, axis, controllerPos);
        }

        for (int i = 0; i < count; i++) {
            double[] incoming = runs[(i + count - 1) % count];
            double[] outgoing = runs[i];
            if (incoming == null || outgoing == null || sides[i] != convexSide) {
                continue;
            }
            double from = Math.atan2(incoming[4], incoming[3]);
            double turn = -sides[i];
            double sweep = BntBeltSolver.bend(sides[i], radii[i], incoming, outgoing);
            if (sweep < MIN_ARC) {
                continue;
            }
            double radius = radii[i] + half;
            double length = radius * sweep;
            double turned = turn * sweep;
            double lift = room[i];
            Vec3 centre = BntBeltPath.fromPlanar(planarU[i], planarV[i], alongAxis[i], axis);
            DoubleFunction<BntBeltContact> probe = along -> {
                double angle = from + turned * along;
                Vec3 outward = BntBeltPath.fromPlanar(Math.cos(angle), Math.sin(angle), 0.0, axis);
                return wallSample(level, subLevel, pose, massData, centre, centre.add(outward.scale(radius)), outward, assembly, false, lift,
                    ledge, reach);
            };
            faces(loads, probe, BntBeltDrape.probeCount(length), length, scale * support[i], axis, controllerPos);
        }
    }

    private static void faces(
        BntBeltLoads loads, DoubleFunction<BntBeltContact> probe, int samples, double length, double support, Axis axis, BlockPos controllerPos
    ) {
        Stretch stretch = new Stretch();
        stretch.edge = probe.apply(0.0);
        for (int sample = 0; sample < samples; sample++) {
            stretch.next(probe, sample, samples);
            if (stretch.contact != null) {
                add(loads, stretch.contact, stretch.coverage, support, length / samples, axis, controllerPos);
            }
        }
    }

    private static void add(
        BntBeltLoads loads, BntBeltContact contact, double coverage, double support, double length, Axis axis, BlockPos controllerPos
    ) {
        contact.coverage = coverage;
        contact.support = support * coverage;
        contact.length = length * coverage;
        contact.axis = axis;
        contact.tread = controllerPos;
        loads.contacts().add(contact);
    }

    @Nullable
    private static BntBeltContact wallSample(
        Level level, ServerSubLevel subLevel, Pose3d pose, MassData massData, Vec3 from, Vec3 surface, Vec3 outward,
        List<ServerSubLevel> assembly, boolean run, double room, double ledge, double reach
    ) {
        ClipContext clipContext = new ClipContext(
            pose.transformPosition(from), pose.transformPosition(surface.add(outward.scale(reach))),
            ClipContext.Block.COLLIDER, Fluid.NONE, CollisionContext.empty());
        ((ClipContextExtension)clipContext).sable$setSubLevelIgnoring(other -> other == subLevel || assembly.contains(other) || BntToolgun.passable(other));

        BlockHitResult hit = level.clip(clipContext);
        if (hit.getType() == Type.MISS || hit.isInside()) {
            return null;
        }
        Vector3d up = pose.transformNormal(new Vector3d(0.0, 1.0, 0.0));
        Vector3d normal = BntGround.sideFace(level, hit, up);
        if (normal == null && !run) {
            normal = BntGround.tiltedFace(level, hit, up, ARC_FLOOR);
        }
        if (normal == null) {
            return null;
        }
        Vec3 worldOutward = pose.transformNormal(outward);
        double facing = -(normal.x * worldOutward.x + normal.y * worldOutward.y + normal.z * worldOutward.z);
        if (facing <= 0.0) {
            return null;
        }

        SubLevel hitSubLevel = Sable.HELPER.getContaining(level, hit.getLocation());
        Vec3 worldHit = hitSubLevel == null ? hit.getLocation() : hitSubLevel.logicalPose().transformPosition(hit.getLocation());
        Vec3 localHit = pose.transformPositionInverse(worldHit);
        boolean upright = Double.isFinite(ledge) && up.y >= FACING_LEVEL;
        if (upright && Math.abs(normal.y) < FACING_LEVEL && worldHit.y <= ledge
            && stepTop(level, worldHit, normal, subLevel, assembly, CAST_HEADROOM) <= ledge) {
            return null;
        }
        if (!run) {
            Vec3 worldCentre = pose.transformPosition(from);
            Vec3 corner = corner(level, worldHit, normal, worldCentre, subLevel, assembly);
            if (corner != null) {
                if (upright && normal.y >= FACING_LEVEL) {
                    return null;
                }
                if (swingsOver(corner, worldCentre, up, surface.subtract(from).length(), room)) {
                    return null;
                }
                Vec3 toCentre = worldCentre.subtract(corner);
                double distance = toCentre.length();
                double depth = surface.subtract(from).length() - distance;
                if (distance < 1.0E-6 || depth <= ENGAGE - reach) {
                    return null;
                }
                Vec3 radial = toCentre.scale(1.0 / distance);
                Vec3 localRadial = pose.transformNormalInverse(radial);
                return wallContact(level, subLevel, pose, massData, pose.transformPositionInverse(corner),
                    new Vector3d(radial.x, radial.y, radial.z), depth, hit, localRadial.scale(-1.0));
            }
            double bottom = worldCentre.y - surface.subtract(from).length();
            if (Math.abs(normal.y) < FACING_LEVEL
                && stepTop(level, worldHit, normal, subLevel, assembly, STEP_HEIGHT + STEP_CLEARANCE) - bottom <= STEP_HEIGHT) {
                normal.add(0.0, 1.0, 0.0).normalize();
            }
        }
        boolean lying = true;
        if (run) {
            double face = edgeDistance(level, worldHit, normal, worldOutward, up, subLevel, assembly) / EDGE_REACH;
            if (face < 0.0) {
                return null;
            }
            if (facing < RUN_PARALLEL) {
                face = 0.0;
                lying = false;
            }
            normal.mul(face).sub(worldOutward.x * (1.0 - face), worldOutward.y * (1.0 - face), worldOutward.z * (1.0 - face)).normalize();
        }
        double depth = surface.subtract(localHit).dot(outward)
            * -(normal.x * worldOutward.x + normal.y * worldOutward.y + normal.z * worldOutward.z);
        if (depth <= (lying ? ENGAGE - reach : ENGAGE)) {
            return null;
        }
        double downward = -(up.x * worldOutward.x + up.y * worldOutward.y + up.z * worldOutward.z);
        if (!lying && downward > FACING_LEVEL && depth <= room * downward) {
            return null;
        }
        return wallContact(level, subLevel, pose, massData, localHit, normal, depth, hit, outward);
    }

    @Nullable
    private static BntBeltContact wallContact(
        Level level, ServerSubLevel subLevel, Pose3d pose, MassData massData, Vec3 localPoint, Vector3d worldNormal, double depth,
        BlockHitResult hit, Vec3 outward
    ) {
        Vector3d forcePoint = new Vector3d(localPoint.x, localPoint.y, localPoint.z);
        Vector3d normal = pose.transformNormalInverse(new Vector3d(worldNormal));
        double inverseNormalMass = massData.getInverseNormalMass(forcePoint, normal);
        if (!Double.isFinite(inverseNormalMass) || inverseNormalMass <= 0.0) {
            return null;
        }

        BntBeltContact contact = new BntBeltContact();
        contact.subLevel = subLevel;
        contact.forcePoint = forcePoint;
        contact.normal = normal;
        contact.penetration = depth - ENGAGE;
        contact.under = Sable.HELPER.getContaining(level, hit.getLocation());
        contact.velocity = Sable.HELPER.getVelocity(level, JOMLConversion.toJOML(localPoint))
            .sub(BntGround.carry(level, contact.under, pose.transformPosition(forcePoint, new Vector3d())));
        contact.approach = contact.velocity.dot(worldNormal);
        contact.normalMass = 1.0 / inverseNormalMass;
        contact.ground = BntGround.of(level, hit.getBlockPos());
        contact.groundPos = hit.getBlockPos();
        contact.groundFace = hit.getDirection();
        contact.wall = true;
        contact.outward = new Vector3d(outward.x, outward.y, outward.z);
        return contact;
    }

    @Nullable
    private static Vec3 corner(
        Level level, Vec3 hit, Vector3d normal, Vec3 centre, ServerSubLevel subLevel, List<ServerSubLevel> assembly
    ) {
        Vec3 face = new Vec3(normal.x, normal.y, normal.z);
        Vec3 toCentre = centre.subtract(hit);
        Vec3 along = toCentre.subtract(face.scale(face.dot(toCentre)));
        if (along.length() < EDGE_PARALLEL) {
            return null;
        }
        Vec3 inside = hit.subtract(face.scale(EDGE_DIVE));
        ClipContext clipContext = new ClipContext(inside.add(along), inside, ClipContext.Block.COLLIDER, Fluid.NONE, CollisionContext.empty());
        ((ClipContextExtension)clipContext).sable$setSubLevelIgnoring(other -> other == subLevel || assembly.contains(other) || BntToolgun.passable(other));
        BlockHitResult found = level.clip(clipContext);
        if (found.getType() == Type.MISS || found.isInside()) {
            return null;
        }
        SubLevel foundSubLevel = Sable.HELPER.getContaining(level, found.getLocation());
        Vec3 edge = foundSubLevel == null ? found.getLocation() : foundSubLevel.logicalPose().transformPosition(found.getLocation());
        return edge.add(face.scale(EDGE_DIVE));
    }

    private static double stepTop(
        Level level, Vec3 hit, Vector3d normal, ServerSubLevel subLevel, List<ServerSubLevel> assembly, double above
    ) {
        Vec3 inside = hit.subtract(normal.x * EDGE_DIVE, normal.y * EDGE_DIVE, normal.z * EDGE_DIVE);
        ClipContext clipContext = new ClipContext(inside.add(0.0, above, 0.0), inside,
            ClipContext.Block.COLLIDER, Fluid.NONE, CollisionContext.empty());
        ((ClipContextExtension)clipContext).sable$setSubLevelIgnoring(other -> other == subLevel || assembly.contains(other) || BntToolgun.passable(other));
        BlockHitResult found = level.clip(clipContext);
        if (found.getType() == Type.MISS || found.isInside() || BntGround.upwardFace(level, found) == null) {
            return Double.POSITIVE_INFINITY;
        }
        SubLevel foundSubLevel = Sable.HELPER.getContaining(level, found.getLocation());
        return foundSubLevel == null ? found.getLocation().y : foundSubLevel.logicalPose().transformPosition(found.getLocation()).y;
    }

    private static double edgeDistance(
        Level level, Vec3 hit, Vector3d normal, Vec3 outward, Vector3d up, ServerSubLevel subLevel, List<ServerSubLevel> assembly
    ) {
        Vec3 face = new Vec3(normal.x, normal.y, normal.z);
        Vec3 along = outward.scale(-1.0).subtract(face.scale(-face.dot(outward)));
        double length = along.length();
        if (length < EDGE_PARALLEL) {
            return EDGE_REACH;
        }
        Vec3 inside = hit.subtract(face.scale(EDGE_DIVE));
        Vec3 start = inside.add(along.scale(EDGE_REACH / length));
        ClipContext clipContext = new ClipContext(start, inside, ClipContext.Block.COLLIDER, Fluid.NONE, CollisionContext.empty());
        ((ClipContextExtension)clipContext).sable$setSubLevelIgnoring(other -> other == subLevel || assembly.contains(other) || BntToolgun.passable(other));
        BlockHitResult found = level.clip(clipContext);
        if (found.getType() == Type.MISS || found.isInside()) {
            return EDGE_REACH;
        }
        if (BntGround.upwardFace(level, found, up) != null) {
            return -1.0;
        }
        SubLevel foundSubLevel = Sable.HELPER.getContaining(level, found.getLocation());
        Vec3 at = foundSubLevel == null ? found.getLocation() : foundSubLevel.logicalPose().transformPosition(found.getLocation());
        return Mth.clamp(EDGE_REACH - at.distanceTo(start), 0.0, EDGE_REACH);
    }

    private static double submersion(Level level, Pose3d pose, Vec3 local) {
        Vec3 world = pose.transformPosition(local);
        BlockPos pos = BlockPos.containing(world);
        FluidState fluid = level.getFluidState(pos);
        if (!fluid.is(FluidTags.WATER)) {
            return 0.0;
        }
        if (level.getFluidState(pos.above()).is(FluidTags.WATER)) {
            return 1.0;
        }
        double surface = pos.getY() + fluid.getHeight(level, pos);
        return Mth.clamp((surface - world.y) / WET_DEPTH, 0.0, 1.0);
    }

    private static void cover(DoubleFunction<BntBeltContact> probe, double from, boolean fromHit, double to, boolean toHit, double[] covered) {
        if (!fromHit && !toHit) {
            return;
        }
        double lo = from;
        double hi = to;
        if (fromHit != toHit) {
            double hit = fromHit ? from : to;
            double miss = fromHit ? to : from;
            for (int step = 0; step < EDGE_STEPS; step++) {
                double half = (hit + miss) * 0.5;
                if (probe.apply(half) != null) {
                    hit = half;
                } else {
                    miss = half;
                }
            }
            double edge = (hit + miss) * 0.5;
            lo = fromHit ? from : edge;
            hi = fromHit ? edge : to;
        }
        covered[0] += hi - lo;
        covered[1] += (hi - lo) * (lo + hi) * 0.5;
    }

    private static BntBeltContact sample(
        Level level, ServerSubLevel subLevel, Pose3d pose, MassData massData, Vec3 chord, double droop,
        BntBeltDrape.Overhead overhead, double along
    ) {
        Vec3 localEnd = chord.subtract(0.0, droop + CAST_DROP, 0.0);
        double headroom = CAST_HEADROOM;
        BlockHitResult hit = floorCast(level, subLevel, pose, chord.add(0.0, headroom, 0.0), localEnd);
        Vector3d up = pose.transformNormal(new Vector3d(0.0, 1.0, 0.0));
        if (hit.getType() != Type.MISS && hit.isInside()
            && BntGround.embedded(level, pose.transformPosition(chord), up, other -> other == subLevel)) {
            headroom = BURIED_HEADROOM;
            hit = floorCast(level, subLevel, pose, chord.add(0.0, headroom, 0.0), localEnd);
        }
        double under = hit.getType() == Type.MISS
            ? Double.NaN
            : overhead.under(along, chord, localHit(level, pose, hit).y - chord.y, hit.isInside());
        while (!Double.isNaN(under)) {
            hit = floorCast(level, subLevel, pose, chord.add(0.0, under, 0.0), localEnd);
            under = hit.getType() == Type.MISS || hit.isInside()
                ? Double.NaN
                : overhead.under(along, chord, localHit(level, pose, hit).y - chord.y, false);
        }
        if (hit.getType() == Type.MISS || hit.isInside()) {
            return null;
        }
        Vector3d normal = BntGround.upwardFace(level, hit, up);
        if (normal == null) {
            return null;
        }

        SubLevel hitSubLevel = Sable.HELPER.getContaining(level, hit.getLocation());
        Vec3 localHit = localHit(level, pose, hit);

        double lift = localHit.y - chord.y;
        if (lift <= ENGAGE || lift > headroom) {
            return null;
        }

        Vector3d forcePoint = new Vector3d(chord.x, localHit.y, chord.z);
        double inverseNormalMass = massData.getInverseNormalMass(forcePoint, OrientedBoundingBox3d.UP);
        if (!Double.isFinite(inverseNormalMass) || inverseNormalMass <= 0.0) {
            return null;
        }

        pose.transformNormalInverse(normal);

        BntBeltContact contact = new BntBeltContact();
        contact.subLevel = subLevel;
        contact.forcePoint = forcePoint;
        contact.normal = normal;
        contact.penetration = lift - ENGAGE;
        contact.under = hitSubLevel;
        contact.velocity = Sable.HELPER.getVelocity(level, JOMLConversion.toJOML(new Vec3(chord.x, localHit.y, chord.z)))
            .sub(BntGround.carry(level, hitSubLevel, pose.transformPosition(forcePoint, new Vector3d())));
        contact.approach = contact.velocity.y;
        contact.normalMass = 1.0 / inverseNormalMass;
        contact.ground = BntGround.of(level, hit.getBlockPos());
        contact.groundPos = hit.getBlockPos();
        contact.groundFace = hit.getDirection();
        return contact;
    }

    private static Vec3 localHit(Level level, Pose3d pose, BlockHitResult hit) {
        SubLevel hitSubLevel = Sable.HELPER.getContaining(level, hit.getLocation());
        return pose.transformPositionInverse(
            hitSubLevel == null ? hit.getLocation() : hitSubLevel.logicalPose().transformPosition(hit.getLocation()));
    }

    private static BlockHitResult floorCast(Level level, ServerSubLevel subLevel, Pose3d pose, Vec3 localStart, Vec3 localEnd) {
        ClipContext clipContext = new ClipContext(
            pose.transformPosition(localStart), pose.transformPosition(localEnd),
            ClipContext.Block.COLLIDER, Fluid.NONE, CollisionContext.empty());
        ((ClipContextExtension)clipContext).sable$setSubLevelIgnoring(other -> other == subLevel || BntToolgun.passable(other));
        return level.clip(clipContext);
    }

    public static void assignCarrier(BntBeltWeight weight, KineticBlockEntityPhysicsAccess carrier) {
        weight.carrier = carrier;
    }

    public static void applyWeight(BntBeltWeight weight, Level level, double timeStep) {
        if (weight.carrier == null || weight.mass <= 0.0) {
            return;
        }

        Vector3d gravity = DimensionPhysicsData.getGravity(level);
        if (gravity == null || gravity.lengthSquared() < 1.0E-12) {
            return;
        }

        Vec3 worldImpulse = new Vec3(gravity.x, gravity.y, gravity.z).scale(weight.mass * timeStep);
        Vec3 localImpulse = weight.subLevel.logicalPose().transformNormalInverse(worldImpulse);

        ForceTotal forceTotal = weight.carrier.bnt$getForceTotal();
        forceTotal.applyImpulseAtPoint(
            weight.subLevel, weight.forcePoint,
            new Vector3d(localImpulse.x, localImpulse.y, localImpulse.z));
        weight.carrier.bnt$markQueuedForForceApplication();
    }

}
