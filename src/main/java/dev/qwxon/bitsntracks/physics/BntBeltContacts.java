package dev.qwxon.bitsntracks.physics;

import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviour;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PathedCogwheelNode;
import com.kipti.bnb.content.kinetics.cogwheel_chain.types.CogwheelChainType;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.access.BntChainGeometryRefresh;
import dev.qwxon.bitsntracks.access.KineticBlockEntityPhysicsAccess;
import dev.qwxon.bitsntracks.content.BntCogwheelPairing;
import dev.qwxon.bitsntracks.content.BntCogwheelWidth;
import dev.qwxon.bitsntracks.content.BntCogwheels;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import dev.qwxon.bitsntracks.content.CogwheelSize;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltDrape;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltLinks;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltPath;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltSlack;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltTension;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainEngagement;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChains;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainGeometry;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntGrousers;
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
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

public final class BntBeltContacts {
    private static final double CAST_HEADROOM = 0.75;
    private static final double CAST_DROP = 2.0;
    private static final double ENGAGE = 1.0 / 64.0;
    private static final double WET_DEPTH = 0.25;
    private static final int EDGE_STEPS = 5;

    private BntBeltContacts() {
    }

    public static final class BntBeltContact {
        ServerSubLevel subLevel;
        Vector3d forcePoint;
        Vector3d normal;
        Vector3d velocity;
        double penetration;
        double normalMass;
        BntGround.Surface ground;
        double support;
        double length;
        double coverage = 1.0;
        Axis axis;
        BlockPos tread;
    }

    public record BntTread(
        boolean driven, double surfaceSpeed, double brake, @Nullable CogwheelChainType type, double width, boolean grousers,
        double stress, List<BntFlangedCogwheelBlockEntity> carriers
    ) {
    }

    public static final class BntBeltWeight {
        private KineticBlockEntityPhysicsAccess carrier;
        private ServerSubLevel subLevel;
        private Vector3d forcePoint;
        private double mass;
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
        ServerSubLevel subLevel, List<KineticBlockEntity> wheels, Level level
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
            double brake = level.getSignal(wheel.getBlockPos().above(), Direction.DOWN) / 15.0;
            brakes.merge(controllerPos, brake, Math::max);
            speeds.putIfAbsent(controllerPos, track.getSpeed());
        }

        Pose3d pose = subLevel.logicalPose();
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
                        sampled, paddling);
                }
            }
        }
        return loads;
    }

    private static BntTread tread(
        Level level, BlockPos controllerPos, CogwheelChain chain, List<PathedCogwheelNode> nodes, double brake
    ) {
        double lowest = Double.MAX_VALUE;
        double surfaceSpeed = 0.0;
        double stress = 0.0;
        boolean turning = false;
        List<BntFlangedCogwheelBlockEntity> carriers = new ArrayList<>();
        for (PathedCogwheelNode node : nodes) {
            BlockPos nodePos = controllerPos.offset(node.localPos());
            if (!(level.getBlockEntity(nodePos) instanceof KineticBlockEntity kinetic)
                || !BntChainEngagement.isEngaged(kinetic.getBehaviour(CogwheelChainBehaviour.TYPE))) {
                continue;
            }
            Block block = level.getBlockState(nodePos).getBlock();
            if (BntCogwheels.isOwnOrLegacyCogwheel(block)) {
                stress += BntPhysicsTuning.stressImpact(CogwheelSize.of(block));
            }
            if (kinetic instanceof BntFlangedCogwheelBlockEntity cogwheel && cogwheel.bnt$isPhysicsEnabled()) {
                stress += cogwheel.weightStress();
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
            BntCogwheelWidth.trackPixels(quarters) / 16.0, BntGrousers.accepts(chain) && BntGrousers.fitted(controller), stress, carriers);
    }

    private static void spans(
        BntBeltLoads loads, Level level, ServerSubLevel subLevel, Pose3d pose, MassData massData,
        BlockPos controllerPos, List<PathedCogwheelNode> nodes, float speed, boolean probeGround, boolean paddling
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
        float tension = BntBeltTension.at(level, controllerPos);
        double averageY = 0.0;

        for (int i = 0; i < count; i++) {
            PathedCogwheelNode node = nodes.get(i);
            BlockPos nodePos = controllerPos.offset(node.localPos());
            BlockEntity nodeBe = level.getBlockEntity(nodePos);
            Vec3 centre = BntBeltLinks.drawnCentre(level, controllerPos, node)
                .add(0.0, nodeBe instanceof KineticBlockEntity wheel ? BntTrackFloor.at(level, wheel) : 0.0, 0.0);
            support[i] = BntTuning.SUPPORT.scale(nodeBe);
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
        double surplus = BntBeltLinks.surplus(links, tension,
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
            DoubleFunction<BntBeltContact> probe = along -> sample(level, subLevel, pose, massData,
                chordAt.apply(along).subtract(0.0, CogwheelSizeHelper.TRACK_HALF_THICKNESS, 0.0), BntBeltTension.droopAt(along, sag));
            BntBeltContact previousEdge = underside && probeGround ? probe.apply(0.0) : null;
            for (int sample = 0; sample < samples; sample++) {
                double start = (double)sample / samples;
                double middle = (sample + 0.5) / samples;
                double end = (sample + 1.0) / samples;

                BntBeltContact contact = null;
                double coverage = 0.0;
                if (underside && probeGround) {
                    BntBeltContact atMiddle = probe.apply(middle);
                    BntBeltContact atEnd = probe.apply(end);
                    double[] covered = new double[2];
                    cover(probe, start, previousEdge != null, middle, atMiddle != null, covered);
                    cover(probe, middle, atMiddle != null, end, atEnd != null, covered);
                    previousEdge = atEnd;
                    coverage = Mth.clamp(covered[0] * samples, 0.0, 1.0);
                    if (coverage > 1.0E-6) {
                        double centre = covered[1] / covered[0];
                        contact = Math.abs(centre - middle) < 1.0E-9 && atMiddle != null ? atMiddle : probe.apply(centre);
                        if (contact == null) {
                            contact = atMiddle != null ? atMiddle : atEnd;
                        }
                    }
                }
                if (contact != null) {
                    contact.coverage = coverage;
                    contact.support = runSupport * coverage;
                    contact.length = run[0] / samples * coverage;
                    contact.axis = axis;
                    contact.tread = controllerPos;
                    loads.contacts().add(contact);
                } else {
                    coverage = 0.0;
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
        Level level, ServerSubLevel subLevel, Pose3d pose, MassData massData, Vec3 chord, double droop
    ) {
        Vec3 localStart = chord.add(0.0, CAST_HEADROOM, 0.0);
        Vec3 localEnd = chord.subtract(0.0, droop + CAST_DROP, 0.0);
        ClipContext clipContext = new ClipContext(
            pose.transformPosition(localStart), pose.transformPosition(localEnd),
            ClipContext.Block.COLLIDER, Fluid.NONE, CollisionContext.empty());
        ((ClipContextExtension)clipContext).sable$setSubLevelIgnoring(other -> other == subLevel);

        BlockHitResult hit = level.clip(clipContext);
        if (hit.getType() == Type.MISS || hit.isInside()) {
            return null;
        }
        Vector3d normal = BntGround.upwardFace(level, hit);
        if (normal == null) {
            return null;
        }

        SubLevel hitSubLevel = Sable.HELPER.getContaining(level, hit.getLocation());
        Vec3 localHit = pose.transformPositionInverse(
            hitSubLevel == null ? hit.getLocation() : hitSubLevel.logicalPose().transformPosition(hit.getLocation()));

        double lift = localHit.y - chord.y;
        if (lift <= ENGAGE || lift > CAST_HEADROOM) {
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
        contact.velocity = Sable.HELPER.getVelocity(level, JOMLConversion.toJOML(new Vec3(chord.x, localHit.y, chord.z)));
        contact.normalMass = 1.0 / inverseNormalMass;
        contact.ground = BntGround.of(level, hit.getBlockPos());
        return contact;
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
