package dev.qwxon.bitsntracks.physics;

import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviour;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.BntDebug;
import dev.qwxon.bitsntracks.access.KineticBlockEntityPhysicsAccess;
import dev.qwxon.bitsntracks.compat.BntToolgun;
import dev.qwxon.bitsntracks.content.BntCogwheelPairing;
import dev.qwxon.bitsntracks.content.BntCogwheelWidth;
import dev.qwxon.bitsntracks.content.BntCogwheels;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import dev.qwxon.bitsntracks.content.CogwheelSize;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainEngagement;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChains;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntTires;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.types.BntCogwheelChainTypes;
import dev.qwxon.bitsntracks.content.suspension.BntSuspension;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.math.OrientedBoundingBox3d;
import dev.ryanhcode.sable.api.physics.force.ForceTotal;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import dev.ryanhcode.sable.platform.SableEventPlatform;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.createmod.catnip.data.WorldAttached;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3dc;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public final class BntPhysicsEvents {
    private static final double NO_GROUND = 5.0;
    private static final double CAST_HEADROOM = 0.0625;
    private static final double BLOCKS_PER_SECOND_PER_RPM_RADIUS = Math.PI * 2.0 / 60.0;
    private static final int TRACTION_ITERATIONS = 8;
    private static final double MAX_COMMANDED_YAW_RATE = 20.0;
    private static final int SUPPORT_ITERATIONS = 8;
    private static final double CONTACT_REACH = 1.0 / 16.0;
    private static final double REFERENCE_STEP = 0.05 / 2.0;
    private static final double LEVEL_FOUR_DENOMINATOR = 1.0
        + BntPhysicsTuning.SUSPENSION_GAIN * BntPhysicsTuning.SPRING_SCALE * BntPhysicsTuning.WHEEL_SPRING
            * REFERENCE_STEP * REFERENCE_STEP
        + BntPhysicsTuning.SUSPENSION_GAIN * BntPhysicsTuning.DAMPING_SCALE * BntPhysicsTuning.WHEEL_DAMPING * REFERENCE_STEP;
    private static final double DAMPING_CALIBRATION = 1.0 / Math.sqrt(LEVEL_FOUR_DENOMINATOR);
    private static final double CONTACT_GAP = 1.0 / 32.0;
    private static final double EDGE_RISE = 1.0 / 16.0;
    private static final double SETTLE_FACING = 1.0E-3;
    private static final double FLOOR_FACING = 0.5;
    private static final int HOLD_PASSES = 2;
    private static final double CORNER_FACING = 0.5;
    private static final double BARE_ROLLING_SHARE = 1.0 / 3.0;
    private static final double SETTLE_BURIED = 0.25;
    private static final double SETTLE_LEVEL = 0.999;
    private static final int EDGE_STEPS = 5;
    private static final double OVERHEAD_LAP = 0.125;
    private static final double SWING_RATE = 0.05;
    private static final double SWING_DEADBAND = 0.1;
    private static final double STOP_STIFFNESS = 8.0;
    private static final double RIGID_SLOP = 0.005;
    private static final double RIGID_BIAS = 0.2;
    private static final double WALL_RECOVERY = 0.5;
    private static final double WALL_PULL = 1.25;
    private static final double ARM_SPRING_RATE = 0.15;
    private static final double SHARE_MEMORY = 3.0;
    private static final double SHARE_LANDED = 0.5;
    private static final double SHARE_SETTLE = 0.125;
    private static final double WAKE_SHARE = 0.05;
    private static final double GRIP_MEMORY = 0.1;
    private static final double SLIP_GRIP = 0.25;
    private static final double SLIP_SLIDE = 1.0;
    private static final double DRIVE_EPSILON = 1.0E-3;
    private static final double STRAIGHT_YAW_RATE = 0.3;
    private static final long TREAD_SWEEP = 200L;
    private static final double CLIMB_CREEP = 0.25;
    private static final Map<ServerSubLevel, Long> REPORTED = new WeakHashMap<>();
    private static final Map<ServerSubLevel, double[]> SHARES = new WeakHashMap<>();
    private static final Map<ServerSubLevel, Parked> PARKED = new WeakHashMap<>();
    private static final WorldAttached<Map<ServerSubLevel, Footing>> FOOTINGS = new WorldAttached<>(ignored -> new IdentityHashMap<>());
    private static final Map<KineticBlockEntity, double[]> CLIMB = new WeakHashMap<>();
    private static final Map<KineticBlockEntity, Double> SWING = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<KineticBlockEntity, Double> SETTLED = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<ServerLevel, long[]> STEPS = new WeakHashMap<>();
    private static final Map<Level, Map<BlockPos, double[]>> TREAD_LOADS = new WeakHashMap<>();
    private static final long PARKED_REFRESH = 20L;
    private static final double CHARGE_RADIUS = CogwheelSize.SMALL.chainRadius();
    private static final double PARKED_DRIFT = 1.0E-4;
    private static final double PARKED_TURN = 1.0E-5;
    private static final double JOINT_LOCKED = 1.0E-6;
    private static final double JOINED_SOFTNESS = 0.2;

    private BntPhysicsEvents() {
    }

    public static void register() {
        SableEventPlatform.INSTANCE.onPhysicsTick(BntPhysicsEvents::onPhysicsTick);
    }

    private static boolean driven(List<ServerSubLevel> assembly, Map<ServerSubLevel, List<KineticBlockEntity>> wheelsByBody) {
        for (ServerSubLevel subLevel : assembly) {
            for (KineticBlockEntity wheel : wheelsByBody.getOrDefault(subLevel, List.of())) {
                if (wheel.getSpeed() != 0.0F && BntChains.controllerPos(wheel) != null) {
                    return true;
                }
            }
        }
        return false;
    }

    private static long physicsStep(ServerLevel level) {
        long[] steps = STEPS.get(level);
        return steps == null ? Long.MIN_VALUE : steps[0];
    }

    public static void onPhysicsTick(SubLevelPhysicsSystem physicsSystem, double timeStep) {
        ServerLevel level = physicsSystem.getLevel();
        BntBeltRoller.lift(physicsSystem, level, timeStep);
        long step = ++STEPS.computeIfAbsent(level, ignored -> new long[1])[0];
        Map<BlockPos, double[]> treadLoads = TREAD_LOADS.get(level);
        if (step % TREAD_SWEEP == 0L && treadLoads != null) {
            treadLoads.values().removeIf(last -> (long)last[0] < step - 1L);
        }
        Map<ServerSubLevel, List<KineticBlockEntity>> wheelsByBody = new Reference2ObjectOpenHashMap<>();

        Iterator<KineticBlockEntity> iterator = BntPhysicsRegistry.getEnabled(level).iterator();

        while (iterator.hasNext()) {
            KineticBlockEntity kbe = iterator.next();
            if (kbe.isRemoved()) {
                iterator.remove();
            } else {
                KineticBlockEntityPhysicsAccess mixin = (KineticBlockEntityPhysicsAccess)kbe;
                if (mixin.bnt$isPhysicsEnabled() && Sable.HELPER.getContaining(kbe) instanceof ServerSubLevel subLevel && !subLevel.isRemoved()) {
                    if (level.getGameTime() % 20L == 0L) {
                        BntChainEngagement.clearPhantomDrive(level, kbe);
                    }

                    wheelsByBody.computeIfAbsent(subLevel, ignored -> new ArrayList<>()).add(kbe);
                }
            }
        }

        Map<ServerSubLevel, Footing> footings = FOOTINGS.get(level);
        Map<ServerSubLevel, Footing> kept = new IdentityHashMap<>();
        for (List<ServerSubLevel> assembly : BntSubLevelLinks.assemblies(level, physicsSystem.getPipeline(), wheelsByBody.keySet())) {
            for (ServerSubLevel body : assembly) {
                BntStepMotion.sample(body, step, timeStep, DimensionPhysicsData.getGravity(level));
            }
            ServerSubLevel frame = assembly.size() == 1 ? assembly.get(0) : BntAssemblyMass.heaviest(assembly);
            MassData massData = frame == null ? null : BntAssemblyMass.of(frame, assembly);
            BntArticulation articulation = frame == null ? null
                : BntArticulation.of(level, physicsSystem.getPipeline(), frame, assembly, massData);
            Map<ServerSubLevel, Integer> signatures = new HashMap<>();
            Footing footing = footings.get(assembly.get(0));
            long now = level.getGameTime();
            boolean parked = parked(level, assembly, wheelsByBody, timeStep, signatures)
                && footing != null && footing.beltMoved() < now && footing.frame() == frame && footing.assembly().equals(assembly)
                && firm(level, footing);
            if (parked) {
                refresh(level, footing, wheelsByBody);
            } else {
                for (ServerSubLevel subLevel : assembly) {
                    park(level, subLevel, signature(level, subLevel, wheelsByBody, signatures), timeStep);
                }
                footing = stand(level, physicsSystem.getPipeline(), assembly, wheelsByBody, frame, massData, step, timeStep,
                    footing == null ? Long.MIN_VALUE : footing.beltMoved());
                aimWeightStress(level, assembly, wheelsByBody, footing.bodies(), massData);
            }
            kept.put(assembly.get(0), footing);
            for (BodyLoads body : footing.bodies()) {
                if (body.wet()) {
                    BntBuoyancy.apply(level, body.subLevel(), wheelsByBody.get(body.subLevel()), timeStep);
                }
            }
            List<BntPhysicsEvents.WheelContact> contacts = articulation == null ? ashore(footing.contacts()) : footing.contacts();
            List<BodyLoads> bodies = footing.bodies();
            Map<BlockPos, Double> pulls = assignPull(level, bodies, contacts, step);

            if (!parked && !contacts.isEmpty() && driven(assembly, wheelsByBody)) {
                boolean muddy = muddy(level, bodies);
                for (ServerSubLevel subLevel : assembly) {
                    BntDrivingDistance.moving(subLevel, level.getGameTime());
                    if (muddy) {
                        BntDrivingDistance.muddy(subLevel, level.getGameTime());
                    }
                }
            }
            if (!contacts.isEmpty()) {
                Kick kick = new Kick();
                if (frame != null
                    && solveSupport(level, frame.logicalPose(), massData, contacts, bodies, footing.share(), footing.beltShare(), footing.wallShare(),
                        timeStep, articulation, kick)) {
                    for (ServerSubLevel subLevel : assembly) {
                        physicsSystem.getPipeline().wakeUp(subLevel);
                    }
                }
                if (frame != null) {
                    for (BntPhysicsEvents.WheelContact contact : contacts) {
                        Vector3d lead = BntStepMotion.lead(contact.subLevel, contact.ownPoint());
                        Vector3d unseen = BntStepMotion.unseen(contact.subLevel, contact.ownPoint());
                        if (contact.under instanceof ServerSubLevel under && !under.isRemoved()) {
                            BntStepMotion.sample(under, step, timeStep, DimensionPhysicsData.getGravity(level));
                            Vector3d spot = under.logicalPose().transformPositionInverse(contact.worldPoint());
                            Vector3d swing = BntStepMotion.swing(under, spot).sub(BntStepMotion.swing(contact.subLevel, contact.ownPoint()));
                            lead.sub(BntStepMotion.lead(under, spot)).fma(0.5, swing);
                            unseen.sub(BntStepMotion.change(under, spot)).sub(swing);
                        }
                        contact.lead = frame.logicalPose().transformNormalInverse(lead);
                        contact.unseen = frame.logicalPose().transformNormalInverse(unseen);
                    }
                }
                solveTraction(level, assembly, frame, massData, contacts, timeStep, step, articulation, kick,
                    settled(assembly) && !driven(assembly, wheelsByBody));
                reportWalls(level, contacts, massData == null ? 0.0 : massData.getMass());
                for (BntPhysicsEvents.WheelContact contact : contacts) {
                    applyContactForces(level, contact);
                    if (!contact.belt) {
                        contact.mixin.bnt$setSpringImpulse(contact.push);
                    }
                }
            }
            paddle(level, frame == null ? null : frame.logicalPose(), massData, bodies, contacts, pulls, timeStep);

            for (BodyLoads body : bodies) {
                for (BntBeltContacts.BntBeltWeight weight : body.belt().weights()) {
                    BntBeltContacts.assignCarrier(weight, body.carrier());
                    BntBeltContacts.applyWeight(weight, level, timeStep);
                }
                report(level, body.subLevel(), body.wheels(), body.nearGround(), body.contacts(),
                    assembly.size(), articulation == null ? 0 : articulation.freeAxes(), massData == null ? 0.0 : massData.getMass());
            }
        }

        footings.clear();
        footings.putAll(kept);
        BntDeckLoads.apply(level, timeStep);
        applyAllBatchedForces(level);
    }

    private static Footing stand(
        ServerLevel level, PhysicsPipeline pipeline, List<ServerSubLevel> assembly, Map<ServerSubLevel, List<KineticBlockEntity>> wheelsByBody,
        @Nullable ServerSubLevel frame, @Nullable MassData massData, long step, double timeStep, long beltMoved
    ) {
        List<BntPhysicsEvents.WheelContact> contacts = new ArrayList<>();
        List<BodyLoads> bodies = new ArrayList<>();
        List<Aboard> decks = new ArrayList<>();
        boolean grounded = false;
        double share = 0.0;
        double beltShare = 0.0;
        double wallShare = 0.0;

        for (ServerSubLevel subLevel : assembly) {
            List<KineticBlockEntity> wheels = wheelsByBody.get(subLevel);
            if (wheels == null) {
                continue;
            }

            double[] holds = new double[wheels.size()];
            for (int i = 0; i < holds.length; i++) {
                holds[i] = BntBeltHold.last(wheels.get(i));
            }
            List<BntPhysicsEvents.WheelContact> nearGround = new ArrayList<>();
            for (KineticBlockEntity wheel : wheels) {
                BntPhysicsEvents.WheelContact contact = resolveContact(wheel, (KineticBlockEntityPhysicsAccess)wheel, subLevel);
                if (contact != null) {
                    if (contact.arm) {
                        contact.climbRate = climbRate(wheel, contact, step, timeStep);
                    }
                    nearGround.add(contact);
                }
            }
            for (int i = 0; i < holds.length; i++) {
                if (Math.abs(BntBeltHold.last(wheels.get(i)) - holds[i]) > PARKED_DRIFT) {
                    beltMoved = level.getGameTime();
                }
            }
            BntBeltContacts.BntBeltLoads belt = BntBeltContacts.build(subLevel, wheels, level, assembly, timeStep);
            KineticBlockEntityPhysicsAccess carrier = (KineticBlockEntityPhysicsAccess)wheels.get(0);

            List<BntPhysicsEvents.WheelContact> bodyContacts = new ArrayList<>();
            for (BntPhysicsEvents.WheelContact contact : nearGround) {
                if (contact.loaded) {
                    contact.previousPush = contact.mixin.bnt$getSpringImpulse();
                    bodyContacts.add(contact);
                }
            }
            for (KineticBlockEntity wheel : wheels) {
                ((KineticBlockEntityPhysicsAccess)wheel).bnt$setSpringImpulse(0.0);
            }
            for (BntBeltContacts.BntBeltContact beltContact : belt.contacts()) {
                bodyContacts.add(fromBelt(beltContact, carrier));
            }
            for (BntPhysicsEvents.WheelContact contact : bodyContacts) {
                joinTread(contact, belt.treads());
            }
            if (massData != null && assembly.size() > 1) {
                for (BntPhysicsEvents.WheelContact contact : nearGround) {
                    contact.aboard = aboard(level, pipeline, assembly, frame, contact, decks);
                }
                for (BntPhysicsEvents.WheelContact contact : bodyContacts) {
                    if (contact.belt) {
                        contact.aboard = aboard(level, pipeline, assembly, frame, contact, decks);
                    }
                }
            }

            if (massData != null && subLevel != frame) {
                for (BntPhysicsEvents.WheelContact contact : bodyContacts) {
                    toFrame(contact, frame.logicalPose(), contact.aboard == null ? massData : contact.aboard.joined());
                }
            } else if (massData != null && assembly.size() > 1) {
                for (BntPhysicsEvents.WheelContact contact : bodyContacts) {
                    assemblyMass(contact, OrientedBoundingBox3d.UP, contact.aboard == null ? massData : contact.aboard.joined());
                }
            }
            for (BntPhysicsEvents.WheelContact contact : bodyContacts) {
                contact.groundState = contact.groundPos == null ? null : level.getBlockState(contact.groundPos);
                contact.settle();
                contact.follow(level);
            }
            contacts.addAll(bodyContacts);
            grounded |= !nearGround.isEmpty();
            bodies.add(new BodyLoads(subLevel, wheels.size(), carrier, belt, nearGround, bodyContacts, BntBuoyancy.wet(level, subLevel, wheels)));
        }
        for (BodyLoads body : bodies) {
            double standing = 0.0;
            for (BntPhysicsEvents.WheelContact contact : body.nearGround()) {
                standing += contact.standing;
            }
            double held = wheelShare(body.subLevel(), body.nearGround().size(), standing, grounded, timeStep);
            double ashore = held;
            for (BntPhysicsEvents.WheelContact contact : body.nearGround()) {
                if (contact.aboard != null && standing > 0.0) {
                    double part = held * contact.standing / standing;
                    contact.aboard.share += part;
                    ashore -= part;
                }
            }
            share += Math.max(ashore, 0.0);
            for (BntPhysicsEvents.WheelContact contact : body.contacts()) {
                if (!contact.belt) {
                    continue;
                }
                if (contact.aboard != null) {
                    contact.aboard.cover(contact);
                } else if (contact.wall) {
                    wallShare += contact.coverage;
                } else {
                    beltShare += contact.coverage;
                }
            }
        }
        return new Footing(assembly, frame, contacts, bodies, Math.max(share, 1.0), beltShare, wallShare, beltMoved);
    }

    @Nullable
    private static Aboard aboard(
        ServerLevel level, PhysicsPipeline pipeline, List<ServerSubLevel> assembly, ServerSubLevel frame,
        BntPhysicsEvents.WheelContact contact, List<Aboard> decks
    ) {
        if (!(contact.under instanceof ServerSubLevel deck) || deck == contact.subLevel || !assembly.contains(deck)) {
            return null;
        }
        for (Aboard known : decks) {
            if (known.deck == deck && known.riders.contains(contact.subLevel)) {
                return known;
            }
        }
        List<ServerSubLevel> riders = BntSubLevelLinks.beyond(level, pipeline, assembly, contact.subLevel, deck);
        Aboard aboard = new Aboard(deck, riders,
            riders.size() == 1 ? contact.subLevel.getMassTracker() : BntAssemblyMass.of(frame, riders));
        decks.add(aboard);
        return aboard;
    }

    private static List<BntPhysicsEvents.WheelContact> ashore(List<BntPhysicsEvents.WheelContact> contacts) {
        List<BntPhysicsEvents.WheelContact> ashore = new ArrayList<>(contacts.size());
        for (BntPhysicsEvents.WheelContact contact : contacts) {
            if (contact.aboard == null) {
                ashore.add(contact);
            } else {
                contact.push = 0.0;
            }
        }
        return ashore;
    }

    private static boolean firm(ServerLevel level, Footing footing) {
        for (BodyLoads body : footing.bodies()) {
            for (BntPhysicsEvents.WheelContact contact : body.contacts()) {
                if (contact.under != null && contact.under.isRemoved()
                    || contact.groundState != null && level.getBlockState(contact.groundPos) != contact.groundState) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void refresh(ServerLevel level, Footing footing, Map<ServerSubLevel, List<KineticBlockEntity>> wheelsByBody) {
        for (BodyLoads body : footing.bodies()) {
            for (KineticBlockEntity wheel : wheelsByBody.get(body.subLevel())) {
                BntBeltHold.keep(level, wheel);
            }
            for (BntPhysicsEvents.WheelContact contact : body.contacts()) {
                Vector3d velocity = Sable.HELPER.getVelocity(level, contact.subLevel, contact.ownPoint(), new Vector3d())
                    .sub(BntGround.carry(level, contact.under, contact.worldPoint()));
                contact.localVelocity = (contact.framePose == null ? contact.pose : contact.framePose)
                    .transformNormalInverse(new Vector3d(velocity));
                contact.verticalSpeed = contact.wall ? contact.localVelocity.dot(contact.normal) : velocity.y;
                contact.settle();
                contact.follow(level);
                contact.climbRate = 0.0;
                contact.longitudinalImpulse = 0.0;
                contact.lateralImpulse = 0.0;
                if (!contact.belt) {
                    contact.previousPush = contact.mixin.bnt$getSpringImpulse();
                }
            }
        }
    }

    private static void paddle(
        Level level, @Nullable Pose3dc frame, @Nullable MassData massData, List<BodyLoads> bodies,
        List<BntPhysicsEvents.WheelContact> contacts, Map<BlockPos, Double> pulls, double timeStep
    ) {
        double share = BntPhysicsTuning.getWaterSpeed();
        double grip = BntPhysicsTuning.getWaterGrip();
        if (share <= 0.0 || grip <= 0.0 || frame == null
            || massData == null || massData.isInvalid() || massData.getCenterOfMass() == null) {
            return;
        }
        double inverseMass = massData.getInverseMass();
        Matrix3dc inverseInertia = massData.getInverseInertiaTensor();
        if (!Double.isFinite(inverseMass) || inverseMass <= 0.0 || inverseInertia == null) {
            return;
        }
        Map<BlockPos, Double> spent = new HashMap<>();
        for (BntPhysicsEvents.WheelContact contact : contacts) {
            if (contact.hasTraction && contact.tread != null) {
                spent.merge(contact.tread, contact.isDriven ? drivingImpulse(contact) : 0.0, Double::sum);
            }
        }
        List<Stroke> strokes = new ArrayList<>();
        for (BodyLoads body : bodies) {
            for (BntBeltContacts.BntBeltPaddle paddle : body.belt().paddles().values()) {
                if (!paddles(body, paddle)) {
                    continue;
                }
                BntBeltContacts.BntTread tread = body.belt().treads().get(paddle.tread);
                double goal = share * tread.surfaceSpeed();
                double pull = Math.max(0.0, pulls.getOrDefault(paddle.tread, 0.0) * timeStep - spent.getOrDefault(paddle.tread, 0.0));
                double cap = Math.min(grip * paddle.wetLength * tread.width() * timeStep, pull);
                if (cap < 1.0E-9) {
                    continue;
                }
                double low = goal < 0.0 ? -cap : 0.0;
                double high = goal > 0.0 ? cap : 0.0;
                Pose3dc own = paddle.subLevel.logicalPose();
                Vector3dc travel = getTravelDirection(paddle.axis);
                Vector3d direction = frame.transformNormalInverse(own.transformNormal(travel, new Vector3d()));
                Vector3d lever = frame.transformPositionInverse(own.transformPosition(paddle.forcePoint, new Vector3d()))
                    .sub(massData.getCenterOfMass());
                Vector3d angular = lever.cross(direction, new Vector3d());
                Vector3d turn = inverseInertia.transform(angular, new Vector3d());
                double along = inverseMass + angular.dot(turn);
                if (!Double.isFinite(along) || along <= 0.0) {
                    continue;
                }
                Vector3d velocity = own.transformNormalInverse(new Vector3d(Sable.HELPER.getVelocity(level, new Vector3d(paddle.forcePoint))));
                strokes.add(new Stroke(body.carrier(), paddle, travel, direction, lever, turn, along, velocity.dot(travel), goal, low, high));
            }
        }

        Vector3d deltaVelocity = new Vector3d();
        Vector3d deltaAngularVelocity = new Vector3d();
        Vector3d pointVelocity = new Vector3d();
        for (int iteration = 0; iteration < TRACTION_ITERATIONS; iteration++) {
            for (Stroke stroke : strokes) {
                deltaAngularVelocity.cross(stroke.lever, pointVelocity).add(deltaVelocity);
                double speed = stroke.speed + pointVelocity.dot(stroke.direction);
                double next = Mth.clamp(stroke.impulse + (stroke.goal - speed) / stroke.along, stroke.low, stroke.high);
                double applied = next - stroke.impulse;
                stroke.impulse = next;
                deltaVelocity.fma(applied * inverseMass, stroke.direction);
                deltaAngularVelocity.fma(applied, stroke.turn);
            }
        }
        for (Stroke stroke : strokes) {
            if (Math.abs(stroke.impulse) < 1.0E-9) {
                continue;
            }
            stroke.carrier.bnt$getForceTotal()
                .applyImpulseAtPoint(stroke.paddle.subLevel, stroke.paddle.forcePoint, new Vector3d(stroke.travel).mul(stroke.impulse));
            stroke.carrier.bnt$markQueuedForForceApplication();
        }
    }

    private static final class Stroke {
        private final KineticBlockEntityPhysicsAccess carrier;
        private final BntBeltContacts.BntBeltPaddle paddle;
        private final Vector3dc travel;
        private final Vector3dc direction;
        private final Vector3dc lever;
        private final Vector3dc turn;
        private final double along;
        private final double speed;
        private final double goal;
        private final double low;
        private final double high;
        private double impulse;

        private Stroke(
            KineticBlockEntityPhysicsAccess carrier, BntBeltContacts.BntBeltPaddle paddle, Vector3dc travel, Vector3dc direction,
            Vector3dc lever, Vector3dc turn, double along, double speed, double goal, double low, double high
        ) {
            this.carrier = carrier;
            this.paddle = paddle;
            this.travel = travel;
            this.direction = direction;
            this.lever = lever;
            this.turn = turn;
            this.along = along;
            this.speed = speed;
            this.goal = goal;
            this.low = low;
            this.high = high;
        }
    }

    private static boolean paddles(BodyLoads body, BntBeltContacts.BntBeltPaddle paddle) {
        BntBeltContacts.BntTread tread = body.belt().treads().get(paddle.tread);
        return tread != null && Math.abs(tread.surfaceSpeed()) > DRIVE_EPSILON && paddle.wetLength > 0.0;
    }

    private static void aimWeightStress(
        Level level, List<ServerSubLevel> assembly, Map<ServerSubLevel, List<KineticBlockEntity>> wheelsByBody,
        List<BodyLoads> bodies, @Nullable MassData massData
    ) {
        if (massData == null || massData.isInvalid()) {
            return;
        }
        long now = level.getGameTime();
        List<BntFlangedCogwheelBlockEntity> bare = new ArrayList<>();
        for (ServerSubLevel body : assembly) {
            for (KineticBlockEntity wheel : wheelsByBody.getOrDefault(body, List.of())) {
                if (wheel instanceof BntFlangedCogwheelBlockEntity cogwheel) {
                    cogwheel.aimWeightStress(0.0, now);
                    if (drivesBare(cogwheel)) {
                        bare.add(cogwheel);
                    }
                }
            }
        }
        Map<ServerSubLevel, Aboard> riding = new IdentityHashMap<>();
        Map<Aboard, Integer> tracks = new IdentityHashMap<>();
        for (BodyLoads body : bodies) {
            Aboard aboard = body.aboard();
            riding.put(body.subLevel(), aboard);
            for (BntBeltContacts.BntTread tread : body.belt().treads().values()) {
                if (!tread.carriers().isEmpty()) {
                    tracks.merge(aboard, 1, Integer::sum);
                }
            }
        }
        for (BntFlangedCogwheelBlockEntity cogwheel : bare) {
            tracks.merge(riding.get(Sable.HELPER.getContaining(cogwheel)), 1, Integer::sum);
        }
        for (BodyLoads body : bodies) {
            double perTrack = weightPerTrack(body.aboard(), massData, tracks);
            for (BntBeltContacts.BntTread tread : body.belt().treads().values()) {
                for (BntFlangedCogwheelBlockEntity cogwheel : tread.carriers()) {
                    double scale = CogwheelSize.of(cogwheel.getBlockState().getBlock()).chainRadius() / CHARGE_RADIUS;
                    cogwheel.aimWeightStress(perTrack / tread.carriers().size() * scale, now);
                }
            }
        }
        for (BntFlangedCogwheelBlockEntity cogwheel : bare) {
            Block block = cogwheel.getBlockState().getBlock();
            double radius = BntTires.wrapped(level, cogwheel.getBlockPos()) ? BntTires.radius(block) : CogwheelSize.of(block).rollingRadius();
            double perTrack = weightPerTrack(riding.get(Sable.HELPER.getContaining(cogwheel)), massData, tracks);
            cogwheel.aimWeightStress(perTrack * radius / CHARGE_RADIUS, now);
        }
    }

    private static double weightPerTrack(@Nullable Aboard aboard, MassData massData, Map<Aboard, Integer> tracks) {
        double weight = aboard == null ? massData.getMass() : aboard.weight();
        return weight * BntPhysicsTuning.getWeightStressImpact() / Math.max(1, tracks.getOrDefault(aboard, 1));
    }

    private static boolean drivesBare(KineticBlockEntity wheel) {
        if (wheel.getSpeed() == 0.0F && !wheel.hasSource()) {
            return false;
        }
        CogwheelChainBehaviour behaviour = BntCogwheelPairing.beltTwin(wheel).getBehaviour(CogwheelChainBehaviour.TYPE);
        return (behaviour == null || !behaviour.isPartOfChain())
            && (BntPhysicsTuning.getBareDriveGrip() > 0.0 || BntTires.wrapped(wheel.getLevel(), wheel.getBlockPos()));
    }

    private static double climbRate(KineticBlockEntity wheel, BntPhysicsEvents.WheelContact contact, long step, double timeStep) {
        double[] last = CLIMB.get(wheel);
        double owed = 0.0;
        if (last != null && (long)last[0] == step - 1L) {
            double climb = contact.rise - last[1] + contact.localVelocity.dot(contact.normal) * timeStep;
            owed = Math.max(0.0, last[2] + (Math.abs(climb) < CONTACT_GAP ? 0.0 : climb));
        }
        double approach = contact.localVelocity.dot(contact.normal);
        double crossing = contact.localVelocity.sub(contact.normal.x * approach, contact.normal.y * approach,
            contact.normal.z * approach, new Vector3d()).length();
        if (crossing < CLIMB_CREEP) {
            owed = 0.0;
        }
        double rate = Math.min(owed / timeStep, crossing);
        CLIMB.put(wheel, new double[]{step, contact.rise, owed - rate * timeStep});
        return rate;
    }

    private static boolean muddy(ServerLevel level, List<BodyLoads> bodies) {
        if (!level.isRaining()) {
            return false;
        }
        for (BodyLoads body : bodies) {
            Vector3dc position = body.subLevel().logicalPose().position();
            if (!level.isRainingAt(BlockPos.containing(position.x(), position.y(), position.z()))) {
                continue;
            }
            for (BntPhysicsEvents.WheelContact contact : body.contacts()) {
                BntBeltContacts.BntTread tread = contact.tread == null ? null : body.belt().treads().get(contact.tread);
                boolean bites = tread != null && (tread.grousers() || tread.type() == BntCogwheelChainTypes.TANK_TREAD_CHAIN.get());
                if (bites && tread.driven() && contact.ground.soft()) {
                    return true;
                }
            }
        }
        return false;
    }

    private record BodyLoads(
        ServerSubLevel subLevel, int wheels, KineticBlockEntityPhysicsAccess carrier, BntBeltContacts.BntBeltLoads belt,
        List<BntPhysicsEvents.WheelContact> nearGround, List<BntPhysicsEvents.WheelContact> contacts, boolean wet
    ) {
        @Nullable
        Aboard aboard() {
            for (BntPhysicsEvents.WheelContact contact : this.contacts) {
                if (contact.aboard != null) {
                    return contact.aboard;
                }
            }
            return null;
        }
    }

    private record Footing(
        List<ServerSubLevel> assembly, @Nullable ServerSubLevel frame, List<BntPhysicsEvents.WheelContact> contacts, List<BodyLoads> bodies,
        double share, double beltShare, double wallShare, long beltMoved
    ) {
    }

    private static void toFrame(BntPhysicsEvents.WheelContact contact, Pose3dc frame, @Nullable MassData massData) {
        Pose3dc own = contact.pose;
        contact.framePose = frame;
        contact.ownPoint = contact.forcePoint;
        contact.forcePoint = frame.transformPositionInverse(own.transformPosition(contact.forcePoint, new Vector3d()));
        contact.normal = frame.transformNormalInverse(own.transformNormal(contact.normal, new Vector3d()));
        contact.normalD = frame.transformNormalInverse(own.transformNormal(contact.normalD, new Vector3d()));
        contact.sideD = frame.transformNormalInverse(own.transformNormal(contact.sideD, new Vector3d()));
        contact.localVelocity = frame.transformNormalInverse(own.transformNormal(contact.localVelocity, new Vector3d()));
        assemblyMass(contact, frame.transformNormalInverse(own.transformNormal(OrientedBoundingBox3d.UP, new Vector3d())), massData);
    }

    private static void assemblyMass(BntPhysicsEvents.WheelContact contact, Vector3dc up, @Nullable MassData massData) {
        if (contact.belt && massData != null) {
            double inverseNormalMass = massData.getInverseNormalMass(contact.forcePoint, contact.wall ? contact.normal : up);
            if (Double.isFinite(inverseNormalMass) && inverseNormalMass > 0.0) {
                contact.normalMass = 1.0 / inverseNormalMass;
            }
        }
    }

    private static int signature(ServerLevel level, ServerSubLevel subLevel, Map<ServerSubLevel, List<KineticBlockEntity>> wheelsByBody,
                                 Map<ServerSubLevel, Integer> signatures) {
        return signatures.computeIfAbsent(subLevel, body -> {
            List<KineticBlockEntity> wheels = wheelsByBody.get(body);
            return wheels == null ? 0 : signature(level, wheels);
        });
    }

    private static boolean parked(
        ServerLevel level, List<ServerSubLevel> assembly, Map<ServerSubLevel, List<KineticBlockEntity>> wheelsByBody, double timeStep,
        Map<ServerSubLevel, Integer> signatures
    ) {
        for (ServerSubLevel subLevel : assembly) {
            if (!parked(level, subLevel, signature(level, subLevel, wheelsByBody, signatures), timeStep)) {
                return false;
            }
        }
        return true;
    }

    private static boolean settled(List<ServerSubLevel> assembly) {
        for (ServerSubLevel subLevel : assembly) {
            Parked last = PARKED.get(subLevel);
            if (last == null || !last.settled()) {
                return false;
            }
        }
        return true;
    }

    private record Parked(
        double x, double y, double z, double qx, double qy, double qz, double qw, int signature, double timeStep, long since, boolean settled
    ) {
    }

    private static int signature(ServerLevel level, List<KineticBlockEntity> wheels) {
        int hash = wheels.size();
        Map<BlockPos, Double> brakes = new HashMap<>();
        for (KineticBlockEntity wheel : wheels) {
            KineticBlockEntity track = BntCogwheelPairing.beltTwin(wheel);
            BlockPos controller = BntChains.controllerPos(track);
            double brake = controller == null
                ? BntBrakes.bare(level, wheel.getBlockPos())
                : brakes.computeIfAbsent(controller, ignored -> BntBrakes.track(level, track));
            hash = 31 * hash + System.identityHashCode(wheel);
            hash = 31 * hash + Float.hashCode(wheel.getSpeed());
            hash = 31 * hash + Double.hashCode(brake);
        }
        return hash;
    }

    private static boolean parked(ServerLevel level, ServerSubLevel subLevel, int signature, double timeStep) {
        Parked last = PARKED.get(subLevel);
        if (last == null || !last.settled() || last.signature() != signature || last.timeStep() != timeStep
            || level.getGameTime() - last.since() >= PARKED_REFRESH) {
            return false;
        }
        return still(last, subLevel.logicalPose());
    }

    private static boolean still(Parked last, Pose3d pose) {
        Vector3dc position = pose.position();
        Quaterniondc orientation = pose.orientation();
        return Math.abs(position.x() - last.x()) < PARKED_DRIFT
            && Math.abs(position.y() - last.y()) < PARKED_DRIFT
            && Math.abs(position.z() - last.z()) < PARKED_DRIFT
            && Math.abs(orientation.x() - last.qx()) < PARKED_TURN
            && Math.abs(orientation.y() - last.qy()) < PARKED_TURN
            && Math.abs(orientation.z() - last.qz()) < PARKED_TURN
            && Math.abs(orientation.w() - last.qw()) < PARKED_TURN;
    }

    private static void park(ServerLevel level, ServerSubLevel subLevel, int signature, double timeStep) {
        Pose3d pose = subLevel.logicalPose();
        Vector3dc position = pose.position();
        Quaterniondc orientation = pose.orientation();
        Parked last = PARKED.get(subLevel);
        boolean settled = last != null && last.signature() == signature && last.timeStep() == timeStep && still(last, pose);
        PARKED.put(subLevel, new Parked(position.x(), position.y(), position.z(),
            orientation.x(), orientation.y(), orientation.z(), orientation.w(), signature, timeStep, level.getGameTime(), settled));
    }

    public static void updateClientRollingSpeed(KineticBlockEntity kbe, KineticBlockEntityPhysicsAccess mixin, SubLevel subLevel) {
        Level level = kbe.getLevel();
        BlockState state = kbe.getBlockState();
        if (level != null && state != null && state.hasProperty(BlockStateProperties.AXIS)) {
            Axis axis = state.getValue(BlockStateProperties.AXIS);
            Vec3 localPos = getWheelCenter(kbe, state);
            Pose3dc pose = subLevel.logicalPose();
            Vector3d velocity = Sable.HELPER.getVelocity(level, new Vector3d(localPos.x, localPos.y, localPos.z));
            Vector3d localVelocity = pose.transformNormalInverse(new Vector3d(velocity)).div(20.0);
            double translation = localVelocity.dot(travelDirection(axis, pressUp(kbe)));
            double wheelRadius = BntTires.wrapped(level, kbe.getBlockPos())
                ? BntTires.radius(state.getBlock())
                : CogwheelSizeHelper.getChainRadius(state.getBlock());
            double angularVelocity = translation / wheelRadius;
            if (axis == Axis.Z) {
                angularVelocity = -angularVelocity;
            }

            mixin.bnt$setPhysicalSpeed((float)angularVelocity);
        }
    }

    public record GroundContact(
        @Nullable BlockPos ground, Vec3 point, Drive drive, double rolling, double sideways, double vertical, Vector3dc flow
    ) {
        public boolean grounded() {
            return this.ground != null;
        }
    }

    public record Drive(Vec3 travel, Vec3 side, double speed, boolean driven) {
        public double target(double rolling) {
            return this.driven ? this.speed : rolling;
        }
    }

    @Nullable
    public static Drive drive(KineticBlockEntity kbe, SubLevel subLevel) {
        BlockState state = kbe.getBlockState();
        Level level = kbe.getLevel();
        if (level == null || !state.hasProperty(BlockStateProperties.AXIS)) {
            return null;
        }
        Axis axis = state.getValue(BlockStateProperties.AXIS);
        Vec3 up = pressUp(kbe);
        if (!rolls(axis, up)) {
            return null;
        }

        Pose3dc pose = subLevel.logicalPose();
        Vector3dc groundNormalD = groundAxis(travelDirection(axis, up), pose.transformNormalInverse(new Vector3d(0.0, 1.0, 0.0)));
        Vector3d travelWorld = pose.transformNormal(new Vector3d(groundNormalD));
        Vec3i sideVec = Direction.get(AxisDirection.POSITIVE, axis).getNormal();
        Vector3d sideWorld = pose.transformNormal(new Vector3d(sideVec.getX(), sideVec.getY(), sideVec.getZ()));
        KineticBlockEntity track = BntCogwheelPairing.beltTwin(kbe);
        boolean tire = !isInTrack(kbe) && BntTires.wrapped(level, kbe.getBlockPos());
        boolean driven = (tire || isInTrack(kbe)) && track.getSpeed() != 0.0F;
        double speed = driven
            ? surfaceSpeed(tire ? BntTires.radius(state.getBlock()) : CogwheelSizeHelper.getChainRadius(state.getBlock()), track.getSpeed())
            : 0.0;
        return new Drive(
            new Vec3(travelWorld.x, travelWorld.y, travelWorld.z), new Vec3(sideWorld.x, sideWorld.y, sideWorld.z), speed, driven);
    }

    @Nullable
    public static GroundContact groundContact(KineticBlockEntity kbe, SubLevel subLevel) {
        Drive drive = drive(kbe, subLevel);
        if (drive == null) {
            return null;
        }
        BlockState state = kbe.getBlockState();
        Level level = kbe.getLevel();
        Axis axis = state.getValue(BlockStateProperties.AXIS);

        Block block = state.getBlock();
        Pose3dc pose = subLevel.logicalPose();
        boolean inTrack = isInTrack(kbe) || BntTires.wrapped(level, kbe.getBlockPos());
        BntSuspension.Arm arm = BntSuspension.arm(kbe);
        double travel = arm == null ? 0.0 : BntSuspension.travel(kbe);
        double up = arm == null ? 0.0 : arm.upTravel(travel);
        double down = arm == null ? 0.0 : arm.downTravel(travel);
        Vec3 seat = getContactSeat(kbe, state);
        double radius = getContactRadius(block, inTrack);
        Vec3 upward = pressUp(kbe);
        Vector3dc normalD = travelDirection(axis, upward);
        BntPhysicsEvents.Reach reach = reachGround(kbe, normalD, pose, subLevel, seat, radius, arm, up, down, 0.0, false);
        boolean grounded = reach.grounded() && reach.cast().minInteractingBlock != null && !reach.cast().side
            && reach.depth() >= -(arm == null ? CONTACT_GAP : RIGID_SLOP);

        double settled = arm == null ? 0.0 : Mth.clamp(reach.rise(), -down, up);
        Vec3 centre = arm == null ? seat : seat.add(arm.displacement(settled));
        Vec3 point = pose.transformPosition(centre.subtract(upward.scale(radius)));
        Vector3d velocity = Sable.HELPER.getVelocity(level, new Vector3d(centre.x, centre.y, centre.z));
        Vector3d flow = grounded
            ? BntGround.flow(level, reach.cast().minInteractingBlock, reach.cast().normal)
                .add(BntGround.carry(level, reach.cast().subLevel, new Vector3d(point.x, point.y, point.z)))
            : new Vector3d();
        Vec3 overGround = new Vec3(velocity.x - flow.x, velocity.y - flow.y, velocity.z - flow.z);
        return new GroundContact(
            grounded ? reach.cast().minInteractingBlock : null,
            point,
            drive,
            overGround.dot(drive.travel()),
            overGround.dot(drive.side()),
            velocity.y,
            flow
        );
    }

    public static double getHeldRenderExtension(KineticBlockEntity kbe, float partialTick) {
        double staged = BntPonderPhysics.wheelDrop(kbe);
        if (!Double.isNaN(staged)) {
            return staged <= 0.0
                ? staged
                : Math.max(0.0, staged - BntBeltHold.at(kbe.getLevel(), kbe) - BntTrackFloor.at(kbe.getLevel(), kbe));
        }

        Level level = kbe.getLevel();
        if (level == null || !level.isClientSide || !(kbe instanceof KineticBlockEntityPhysicsAccess mixin)) {
            return heldDrop(kbe, partialTick);
        }

        long now = level.getGameTime();
        if (mixin.bnt$getDrawnDropTick() != now) {
            mixin.bnt$advanceDrawnDrop(now, heldDrop(kbe, 1.0F), BntPhysicsTuning.getSuspensionSmoothing());
        }
        return mixin.bnt$getDrawnDrop(partialTick);
    }

    private static double heldDrop(KineticBlockEntity kbe, float partialTick) {
        double raw = getRawRenderExtension(kbe, partialTick);
        Level level = kbe.getLevel();
        return raw <= 0.0
            ? raw
            : Math.max(0.0, raw - BntBeltHold.at(level, kbe) - BntTrackFloor.at(level, kbe));
    }

    public static double getRawRenderExtension(KineticBlockEntity kbe, float partialTick) {
        if (kbe instanceof KineticBlockEntityPhysicsAccess mixin && mixin.bnt$isPhysicsEnabled()) {
            double staged = BntPonderPhysics.wheelDrop(kbe);
            if (!Double.isNaN(staged)) {
                return staged;
            }

            Level level = kbe.getLevel();
            if (level != null && level.isClientSide) {
                BlockState state = kbe.getBlockState();
                if (!state.hasProperty(BlockStateProperties.AXIS)) {
                    return mixin.bnt$getLerpedExtension(partialTick);
                } else {
                    ClientSubLevel subLevel = Sable.HELPER.getContainingClient(kbe);
                    if (subLevel == null) {
                        return 0.0;
                    }
                    if (partialTick != 1.0F) {
                        return computeRenderExtensionForPose(kbe, subLevel.renderPose(partialTick), subLevel);
                    }
                    long now = level.getGameTime();
                    if (mixin.bnt$getRawDropTick() != now) {
                        mixin.bnt$setRawDrop(now, computeRenderExtensionForPose(kbe, subLevel.renderPose(1.0F), subLevel, true));
                    }
                    return mixin.bnt$getRawDrop();
                }
            } else {
                long step = level instanceof ServerLevel server ? physicsStep(server) : Long.MIN_VALUE;
                if (step != Long.MIN_VALUE && mixin.bnt$getRawDropTick() == step) {
                    return mixin.bnt$getRawDrop();
                }
                BlockState state = kbe.getBlockState();
                double drop = state.hasProperty(BlockStateProperties.AXIS) && Sable.HELPER.getContaining(kbe) instanceof SubLevel subLevel
                    ? computeRenderExtensionForPose(kbe, subLevel.logicalPose(), subLevel)
                    : 0.0;
                if (step != Long.MIN_VALUE) {
                    mixin.bnt$setRawDrop(step, drop);
                }
                return drop;
            }
        } else {
            return 0.0;
        }
    }

    @Nullable
    private static BntPhysicsEvents.WheelContact resolveContact(
        KineticBlockEntity kbe, KineticBlockEntityPhysicsAccess mixin, ServerSubLevel subLevel
    ) {
        BlockState state = kbe.getBlockState();
        if (!state.hasProperty(BlockStateProperties.AXIS)) {
            return null;
        }

        MassData massData = subLevel.getMassTracker();
        if (massData == null || massData.isInvalid() || massData.getCenterOfMass() == null) {
            return null;
        }

        Block block = state.getBlock();
        Axis axis = state.getValue(BlockStateProperties.AXIS);
        Vec3i sideVec = Direction.get(AxisDirection.POSITIVE, axis).getNormal();
        Vector3dc sideD = new Vector3d(sideVec.getX(), sideVec.getY(), sideVec.getZ());
        Vec3 upward = pressUp(kbe);
        Vector3dc normalD = travelDirection(axis, upward);
        Pose3d pose = subLevel.logicalPose();
        KineticBlockEntity track = BntCogwheelPairing.beltTwin(kbe);
        CogwheelChainBehaviour behaviour = track.getBehaviour(CogwheelChainBehaviour.TYPE);
        boolean isConnected = behaviour != null && behaviour.isPartOfChain();

        BntSuspension.Arm arm = BntSuspension.arm(kbe);
        double travel = arm == null ? 0.0 : BntSuspension.travel(kbe);
        double up = arm == null ? 0.0 : arm.upTravel(travel);
        double down = arm == null ? 0.0 : arm.downTravel(travel);
        Vec3 seat = getContactSeat(kbe, state);
        BntFlangedCogwheelBlockEntity tire = isConnected ? null : BntTires.owner(kbe.getLevel(), kbe.getBlockPos());
        double radius = getContactRadius(block, isConnected || tire != null);
        double carried = BntTrackFloor.at(kbe.getLevel(), kbe);
        BntPhysicsEvents.Reach reach = reachGround(kbe, normalD, pose, subLevel, seat, radius, arm, up, down, carried, true, true);

        boolean wasLiftedUp = mixin.bnt$isLiftedUp();
        boolean side = reach.grounded() && reach.cast().side;
        if (!reach.grounded() || side || reach.depth() < -(arm == null ? CONTACT_GAP : RIGID_SLOP)) {
            double air = !reach.grounded() ? NO_GROUND : side ? 0.0 : -reach.depth();
            mixin.bnt$setMaxAirExtension(Math.max(mixin.bnt$getMaxAirExtension(), air));
            mixin.bnt$setLiftedUp(true);
            mixin.bnt$setExtension(down);
            return null;
        }

        mixin.bnt$setLiftedUp(false);
        double settled = arm == null ? 0.0 : Mth.clamp(reach.rise(), -down, up);
        Vec3 centre = arm == null ? seat : seat.add(arm.displacement(settled));
        Vector3d forcePoint = new Vector3d(centre.x, centre.y, centre.z);
        double inverseNormalMass = massData.getInverseNormalMass(forcePoint, new Vector3d(upward.x, upward.y, upward.z));
        if (!Double.isFinite(inverseNormalMass) || inverseNormalMass <= 0.0) {
            return null;
        }

        Vector3d velocity = Sable.HELPER.getVelocity(kbe.getLevel(), new Vector3d(forcePoint))
            .sub(BntGround.carry(kbe.getLevel(), reach.cast().subLevel, pose.transformPosition(forcePoint, new Vector3d())));
        double verticalSpeed = velocity.y;
        Vector3d localVelocity = pose.transformNormalInverse(new Vector3d(velocity));
        if (wasLiftedUp && verticalSpeed < -0.5 && mixin.bnt$getMaxAirExtension() >= BntPhysicsTuning.getLandingSoundMinFallBlocks()) {
            playLandingSound(kbe, state);
        }
        if (wasLiftedUp || mixin.bnt$getMaxAirExtension() > 0.0) {
            mixin.bnt$setMaxAirExtension(0.0);
        }

        BntGround.Surface ground = reach.cast().minInteractingBlock == null
            ? BntGround.UNKNOWN
            : BntGround.of(kbe.getLevel(), reach.cast().minInteractingBlock);
        mixin.bnt$setExtension(-settled);

        Vec3i hitNormal = reach.cast().normal.getNormal();
        Vector3d normal = new Vector3d(hitNormal.getX(), hitNormal.getY(), hitNormal.getZ());
        if (reach.cast().subLevel != null) {
            reach.cast().subLevel.logicalPose().transformNormal(normal);
        }
        pose.transformNormalInverse(normal);

        BntPhysicsEvents.WheelContact contact = new BntPhysicsEvents.WheelContact();
        contact.mixin = mixin;
        contact.subLevel = subLevel;
        contact.pose = pose;
        contact.forcePoint = forcePoint;
        contact.normal = normal;
        Vector3d groundUp = pose.transformNormalInverse(new Vector3d(0.0, 1.0, 0.0));
        Vector3dc flatUp = groundUp.dot(upward.x, upward.y, upward.z) < FLOOR_FACING ? normal : groundUp;
        contact.lean = Mth.clamp(normal.dot(groundUp) / FLOOR_FACING, 0.0, 1.0);
        contact.normalD = groundAxis(normalD, flatUp);
        contact.sideD = groundAxis(sideD, flatUp);
        contact.localVelocity = localVelocity;
        contact.ground = ground;
        contact.under = reach.cast().subLevel;
        contact.groundPos = reach.cast().minInteractingBlock;
        contact.groundFace = reach.cast().normal;
        contact.patch = BntGround.patch(radius) * (BntCogwheelPairing.isWide(state) ? 0.5 : 1.0);
        contact.normalMass = 1.0 / inverseNormalMass;
        contact.tread = !isConnected ? kbe.getBlockPos()
            : BntChainEngagement.isEngaged(behaviour) ? BntChains.controllerPos(track) : null;
        contact.bare = !isConnected;
        if (contact.bare) {
            contact.tire = tire != null;
            contact.brakeStrength = BntBrakes.bare(kbe.getLevel(), kbe.getBlockPos());
            contact.touchingFriction = BntGround.grip(ground, tire == null ? null : tire.tireType(), tire != null && tire.bnt$getGrousers() > 0);
            contact.width = BntCogwheelWidth.trackPixels(BntCogwheelWidth.quarters(state)) / 16.0;
            boolean powered = kbe.getSpeed() != 0.0F;
            if (tire != null ? powered || !tire.trackRolls() : powered && BntPhysicsTuning.getBareDriveGrip() > 0.0) {
                contact.isDriven = true;
                contact.surfaceSpeed = surfaceSpeed(tire != null ? BntTires.radius(block) : CogwheelSize.of(block).rollingRadius(), kbe.getSpeed());
                contact.driveGrip = tire != null ? 1.0 : BntPhysicsTuning.getBareDriveGrip();
                contact.power = new BntPowerDrive.Meter();
                contact.power.add(kbe);
            }
        }
        contact.hasTraction = rolls(axis, upward) && contact.tread != null;
        contact.loaded = true;
        contact.verticalSpeed = verticalSpeed;
        contact.pos = kbe.getBlockPos();
        contact.carried = carried;
        contact.stiffness = BntTuning.STIFFNESS.scale(kbe);
        contact.damping = BntTuning.DAMPING.scale(kbe);
        if (arm == null) {
            contact.hovering = reach.rise() <= -RIGID_SLOP;
            contact.penetration = reach.rise();
            contact.compression = reach.rise();
        } else {
            double hold = BntBeltHold.at(kbe.getLevel(), kbe);
            contact.arm = true;
            contact.rise = reach.rise();
            contact.hold = hold;
            contact.up = up;
            contact.down = down;
            contact.ride = arm.ride();
            contact.lowest = reach.depth() - reach.rise();
            contact.spring(reach.rise() - hold);
            double room = up - arm.ride();
            contact.travelUsed = room > 1.0E-6 ? Mth.clamp(contact.armRise / room, 0.0, 1.0) : 1.0;
            double settling = Math.min(SHARE_SETTLE, 0.5 * (down + arm.ride()));
            contact.standing = settling > 1.0E-6 ? Mth.clamp(reach.depth() / settling, 0.0, 1.0) : 1.0;
        }
        return contact;
    }

    public static double armSpring(double stiffness) {
        return BntPhysicsTuning.SUSPENSION_GAIN * BntPhysicsTuning.SPRING_SCALE * BntPhysicsTuning.WHEEL_SPRING
            * stiffness * ARM_SPRING_RATE / LEVEL_FOUR_DENOMINATOR;
    }

    public static double armDamping(double stiffness, double damping) {
        return BntPhysicsTuning.SUSPENSION_GAIN * BntPhysicsTuning.DAMPING_SCALE * BntPhysicsTuning.WHEEL_DAMPING
            * damping * Math.sqrt(stiffness * ARM_SPRING_RATE) * DAMPING_CALIBRATION;
    }

    private record Reach(double rise, double depth, BntPhysicsEvents.TerrainCastResult cast, boolean grounded) {
    }

    private static BntPhysicsEvents.Reach reachGround(
        KineticBlockEntity kbe, Vector3dc normalD, Pose3dc pose, SubLevel subLevel, Vec3 seat, double radius,
        @Nullable BntSuspension.Arm arm, double up, double down, double carried
    ) {
        return reachGround(kbe, normalD, pose, subLevel, seat, radius, arm, up, down, carried, true);
    }

    private static BntPhysicsEvents.Reach reachGround(
        KineticBlockEntity kbe, Vector3dc normalD, Pose3dc pose, SubLevel subLevel, Vec3 seat, double radius,
        @Nullable BntSuspension.Arm arm, double up, double down, double carried, boolean shared
    ) {
        return reachGround(kbe, normalD, pose, subLevel, seat, radius, arm, up, down, carried, shared, false);
    }

    private static BntPhysicsEvents.Reach reachGround(
        KineticBlockEntity kbe, Vector3dc normalD, Pose3dc pose, SubLevel subLevel, Vec3 seat, double radius,
        @Nullable BntSuspension.Arm arm, double up, double down, double carried, boolean shared, boolean follow
    ) {
        double at = 0.0;
        double stood = 0.0;
        if (arm != null) {
            Double swing = SWING.get(kbe);
            at = Mth.clamp(swing == null ? arm.ride() : swing, -down, up);
            Double settled = SETTLED.get(kbe);
            stood = Math.max(at, settled == null ? at : Mth.clamp(settled, -down, up));
        }
        BntPhysicsEvents.TerrainCastResult cast = armCast(kbe, normalD, pose, subLevel, seat, radius, arm, up, down, at, stood, shared);
        boolean grounded = !noGround(cast);
        double own = at + radius - cast.maxExtension;
        double rise = grounded ? own + Math.max(0.0, carried - Math.max(0.0, own)) : -NO_GROUND;
        BntPhysicsEvents.Reach reach = grounded && arm != null
            ? settle(cast, pose, arm, at, rise, up, down)
            : new BntPhysicsEvents.Reach(rise, rise + down, cast, grounded);
        if (follow && arm != null) {
            double target = Mth.clamp(reach.rise(), -down, up);
            if (Math.abs(target - at) > SWING_DEADBAND) {
                SWING.put(kbe, at + Mth.clamp(target - at, -SWING_RATE, SWING_RATE));
            }
            SETTLED.put(kbe, target);
        }
        return reach;
    }

    private static BntPhysicsEvents.Reach settle(
        BntPhysicsEvents.TerrainCastResult cast, Pose3dc pose, BntSuspension.Arm arm, double at, double rise, double up, double down
    ) {
        Vec3i face = cast.normal.getNormal();
        Vector3d normal = new Vector3d(face.getX(), face.getY(), face.getZ());
        if (cast.subLevel != null) {
            cast.subLevel.logicalPose().transformNormal(normal);
        }
        pose.transformNormalInverse(normal);
        double facing = normal.dot(arm.up().x, arm.up().y, arm.up().z);
        if (facing < SETTLE_FACING || up + down < 1.0E-6 || arm.length() < 1.0E-6) {
            return new BntPhysicsEvents.Reach(rise, rise + down, cast, true);
        }
        double aside = normal.dot(arm.across().x, arm.across().y, arm.across().z) * arm.swingSide();
        double tilt = Math.atan2(aside, facing);
        double reach = arm.length() * Math.hypot(aside, facing);
        double lowest = Math.max(arm.angle(-down), -Math.PI / 2.0 - tilt);
        double highest = Math.max(lowest, Math.min(arm.angle(up), Math.PI / 2.0 - tilt));
        double target = reach * Math.sin(arm.angle(at) + tilt) + facing * (rise - at);
        double bottom = reach * Math.sin(lowest + tilt);
        double top = reach * Math.sin(highest + tilt);
        double depth = (target - bottom) / facing;
        double settled;
        if (depth <= 0.0) {
            settled = arm.riseAt(lowest) + depth;
        } else if (target >= top) {
            double buried = (target - top) / facing;
            settled = arm.riseAt(highest) + (facing > SETTLE_LEVEL ? buried : Math.min(buried, SETTLE_BURIED));
        } else {
            settled = arm.riseAt(Math.asin(target / reach) - tilt);
        }
        return new BntPhysicsEvents.Reach(settled, depth, cast, true);
    }

    private static boolean noGround(BntPhysicsEvents.TerrainCastResult cast) {
        return cast.minInteractingBlock == null && cast.maxExtension >= NO_GROUND;
    }

    private static BntPhysicsEvents.TerrainCastResult armCast(
        KineticBlockEntity kbe, Vector3dc normalD, Pose3dc pose, SubLevel subLevel, Vec3 seat, double radius,
        @Nullable BntSuspension.Arm arm, double up, double down, double at, double stood, boolean shared
    ) {
        Vec3 centre = arm == null ? seat : seat.add(arm.displacement(at));
        Vec3 standing = arm == null ? seat : seat.add(arm.displacement(stood));
        return computeMaxExtensionToTerrain(kbe, centre, standing, radius, radius + up - at, radius + down + at + 1.0, normalD, pose,
            subLevel, shared);
    }

    private static Vec3 getContactSeat(KineticBlockEntity kbe, BlockState state) {
        Vec3 centre = kbe.getBlockPos()
            .getCenter()
            .add(BntCogwheelPairing.seamOffset(state));
        if (kbe instanceof KineticBlockEntityPhysicsAccess access) {
            centre = centre.add(access.bnt$getAlignmentOffsetX(), access.bnt$getAlignmentOffsetY(), access.bnt$getAlignmentOffsetZ());
        }
        return centre;
    }

    static Vec3 wheelCentre(KineticBlockEntity kbe) {
        Vec3 seat = getContactSeat(kbe, kbe.getBlockState());
        BntSuspension.Arm arm = BntSuspension.arm(kbe);
        if (arm == null) {
            return seat;
        }
        double travel = BntSuspension.travel(kbe);
        return seat.add(arm.displacement(Mth.clamp(-getRawRenderExtension(kbe, 1.0F), -arm.downTravel(travel), arm.upTravel(travel))));
    }

    static double wheelRadius(KineticBlockEntity kbe) {
        return getContactRadius(kbe.getBlockState().getBlock(), BntTires.owner(kbe.getLevel(), kbe.getBlockPos()) != null);
    }

    private static double getContactRadius(Block block, boolean inTrack) {
        return inTrack ? CogwheelSizeHelper.getTrackRestRadius(block) : CogwheelSizeHelper.getDrawnRestRadius(block);
    }

    private static boolean isInTrack(KineticBlockEntity kbe) {
        CogwheelChainBehaviour behaviour = BntCogwheelPairing.beltTwin(kbe).getBehaviour(CogwheelChainBehaviour.TYPE);
        return behaviour != null && behaviour.isPartOfChain();
    }

    static double surfaceSpeed(double chainRadius, double kineticSpeed) {
        return chainRadius * kineticSpeed * BLOCKS_PER_SECOND_PER_RPM_RADIUS;
    }

    private static BntPhysicsEvents.WheelContact fromBelt(
        BntBeltContacts.BntBeltContact belt, KineticBlockEntityPhysicsAccess carrier
    ) {
        Pose3d pose = belt.subLevel.logicalPose();
        Vector3d groundUp = pose.transformNormalInverse(new Vector3d(0.0, 1.0, 0.0));
        Vec3i sideVec = Direction.get(AxisDirection.POSITIVE, belt.axis).getNormal();
        BntPhysicsEvents.WheelContact contact = new BntPhysicsEvents.WheelContact();
        Vector3d side = new Vector3d(sideVec.getX(), sideVec.getY(), sideVec.getZ());
        contact.belt = true;
        contact.wall = belt.wall;
        contact.mixin = carrier;
        contact.subLevel = belt.subLevel;
        contact.pose = pose;
        contact.forcePoint = belt.forcePoint;
        contact.normal = belt.normal;
        if (belt.flange) {
            contact.flange = true;
            contact.normalD = groundAxis(getTravelDirection(belt.axis), belt.normal);
            contact.sideD = new Vector3d(belt.normal).cross(contact.normalD).normalize();
            contact.touchingFriction = BntGround.grip(belt.ground, null, false);
            contact.brakeStrength = Math.abs(belt.normal.dot(groundUp)) < FLOOR_FACING
                ? BntBrakes.bare(((KineticBlockEntity)carrier).getLevel(), belt.tread)
                : 1.0;
            contact.width = 1.0;
        } else if (belt.wall && belt.outward != null) {
            contact.normalD = groundAxis(new Vector3d(belt.outward).cross(side), belt.normal);
            contact.sideD = groundAxis(side, belt.normal);
        } else {
            Vector3dc flatUp = groundUp.y < FLOOR_FACING ? belt.normal : groundUp;
            contact.normalD = groundAxis(getTravelDirection(belt.axis), flatUp);
            contact.sideD = groundAxis(side, flatUp);
        }
        contact.localVelocity = pose.transformNormalInverse(new Vector3d(belt.velocity));
        contact.verticalSpeed = belt.approach;
        contact.penetration = belt.penetration;
        contact.support = belt.support;
        contact.normalMass = belt.normalMass;
        contact.ground = belt.ground;
        contact.under = belt.under;
        contact.groundPos = belt.groundPos;
        contact.groundFace = belt.groundFace;
        contact.patch = belt.length;
        contact.coverage = belt.coverage;
        contact.tread = belt.tread;
        contact.hasTraction = true;
        contact.loaded = true;
        return contact;
    }

    private static void joinTread(BntPhysicsEvents.WheelContact contact, Map<BlockPos, BntBeltContacts.BntTread> treads) {
        if (contact.bare || contact.flange) {
            return;
        }
        BntBeltContacts.BntTread tread = contact.tread == null ? null : treads.get(contact.tread);
        if (tread == null) {
            contact.hasTraction = false;
            return;
        }
        contact.isDriven = tread.driven();
        contact.surfaceSpeed = tread.surfaceSpeed();
        contact.brakeStrength = tread.brake();
        contact.touchingFriction = BntGround.grip(contact.ground, tread.type(), tread.grousers());
        contact.width = tread.width();
    }

    private static Map<BlockPos, Double> assignPull(
        Level level, List<BodyLoads> bodies, List<BntPhysicsEvents.WheelContact> contacts, long step
    ) {
        List<BntPowerDrive.Driver> drivers = new ArrayList<>();
        Map<BlockPos, double[]> loads = TREAD_LOADS.get(level);
        double trackGrip = BntPhysicsTuning.getTrackGrip();
        double waterGrip = BntPhysicsTuning.getWaterSpeed() > 0.0 ? BntPhysicsTuning.getWaterGrip() : 0.0;
        for (BodyLoads body : bodies) {
            Map<BlockPos, Double> wet = new HashMap<>();
            if (waterGrip > 0.0) {
                for (BntBeltContacts.BntBeltPaddle paddle : body.belt().paddles().values()) {
                    if (paddles(body, paddle)) {
                        wet.merge(paddle.tread, waterGrip * paddle.wetLength * body.belt().treads().get(paddle.tread).width(), Double::sum);
                    }
                }
            }
            for (Map.Entry<BlockPos, BntBeltContacts.BntTread> entry : body.belt().treads().entrySet()) {
                BntBeltContacts.BntTread tread = entry.getValue();
                if (tread.driven()) {
                    double demand = trackGrip * lastLoad(loads, entry.getKey(), step) + wet.getOrDefault(entry.getKey(), 0.0);
                    drivers.add(new BntPowerDrive.Driver(entry.getKey(), tread.power(), tread.surfaceSpeed(), demand));
                }
            }
        }
        for (BntPhysicsEvents.WheelContact contact : contacts) {
            if (contact.bare && contact.isDriven && contact.power != null) {
                drivers.add(new BntPowerDrive.Driver(contact.tread, contact.power, contact.surfaceSpeed, trackGrip * lastLoad(loads, contact.tread, step)));
            }
        }
        Map<BlockPos, Double> pulls = BntPowerDrive.pulls(drivers, BntDebug.VEHICLES.on() && level.getGameTime() % 20L == 0L);
        for (BntPhysicsEvents.WheelContact contact : contacts) {
            if (contact.isDriven && contact.tread != null) {
                contact.driveForce = pulls.getOrDefault(contact.tread, 0.0);
            }
        }
        return pulls;
    }

    private static double lastLoad(@Nullable Map<BlockPos, double[]> loads, BlockPos tread, long step) {
        double[] last = loads == null ? null : loads.get(tread);
        return last == null || (long)last[0] < step - 1L ? 0.0 : last[1];
    }

    private static double treadLoad(Level level, BlockPos tread, double pressed, double timeStep, long step) {
        Map<BlockPos, double[]> loads = TREAD_LOADS.computeIfAbsent(level, ignored -> new HashMap<>());
        double force = pressed / timeStep;
        double[] last = loads.get(tread);
        if (last != null && (long)last[0] == step - 1L) {
            force = last[1] + (force - last[1]) * (1.0 - Math.exp(-timeStep / GRIP_MEMORY));
        }
        loads.put(tread, new double[]{step, force});
        return force * timeStep;
    }

    private static double wheelShare(ServerSubLevel subLevel, int wheels, double standing, boolean grounded, double timeStep) {
        double[] held = SHARES.computeIfAbsent(subLevel, ignored -> new double[1]);
        if (wheels > 0) {
            double from = held[0] <= 0.0 ? wheels : Math.max(held[0], standing * SHARE_LANDED);
            held[0] = standing + (from - standing) * Math.exp(-timeStep / SHARE_MEMORY);
        } else if (grounded) {
            held[0] *= Math.exp(-timeStep / SHARE_MEMORY);
        }
        return held[0];
    }

    private static boolean solveSupport(
        Level level, Pose3dc framePose, @Nullable MassData massData, List<BntPhysicsEvents.WheelContact> contacts, List<BodyLoads> bodies,
        double wheelShare, double beltShare, double wallShare, double timeStep, @Nullable BntArticulation articulation, Kick kick
    ) {
        if (massData == null || massData.isInvalid() || massData.getCenterOfMass() == null) {
            return false;
        }

        double inverseMass = massData.getInverseMass();
        Matrix3dc inverseInertia = massData.getInverseInertiaTensor();
        Vector3dc centerOfMass = massData.getCenterOfMass();
        if (!Double.isFinite(inverseMass) || inverseMass <= 0.0 || inverseInertia == null) {
            return false;
        }

        double gravity = DimensionPhysicsData.getGravity(level).length();
        Vector3d fall = DimensionPhysicsData.getGravity(level).mul(timeStep);
        Vector3d deltaVelocity = framePose.transformNormalInverse(new Vector3d(fall));
        Vector3d seedAngular = new Vector3d();
        double[] seedGeneral = articulation == null ? null : articulation.rest();
        for (BodyLoads body : bodies) {
            if (body.carrier() == null) {
                continue;
            }
            for (BntBeltContacts.BntBeltWeight weight : body.belt().weights()) {
                if (weight.mass() <= 0.0 || weight.subLevel() == null) {
                    continue;
                }
                Vector3d point = framePose.transformPositionInverse(
                    weight.subLevel().logicalPose().transformPosition(weight.forcePoint(), new Vector3d()));
                Vector3d impulse = framePose.transformNormalInverse(new Vector3d(fall).mul(weight.mass()));
                if (seedGeneral != null) {
                    double size = impulse.length();
                    if (size > 1.0E-12) {
                        BntArticulation.add(seedGeneral, size,
                            articulation.respond(articulation.row(weight.subLevel(), point, impulse.div(size, new Vector3d()))));
                    }
                } else {
                    deltaVelocity.fma(inverseMass, impulse);
                    seedAngular.add(inverseInertia.transform(new Vector3d(point).sub(centerOfMass).cross(impulse), new Vector3d()));
                }
            }
        }
        return solveSupport(contacts, massData.getMass(), inverseMass, inverseInertia, centerOfMass, gravity, deltaVelocity, seedAngular,
            seedGeneral, wheelShare, beltShare, wallShare, timeStep, articulation, kick);
    }

    public record SupportContact(
        Vector3dc point, double speed, boolean arm, double rise, double up, double down, double ride,
        double stiffness, double damping, double previousPush
    ) {
    }

    public static double[] solveSupport(
        List<SupportContact> supports, double mass, Matrix3dc inverseInertia, Vector3dc centerOfMass, double gravity, double timeStep
    ) {
        List<BntPhysicsEvents.WheelContact> contacts = new ArrayList<>(supports.size());
        for (SupportContact support : supports) {
            BntPhysicsEvents.WheelContact contact = new BntPhysicsEvents.WheelContact();
            contact.forcePoint = new Vector3d(support.point());
            contact.normal = new Vector3d(0.0, 1.0, 0.0);
            contact.localVelocity = new Vector3d(0.0, support.speed(), 0.0);
            contact.verticalSpeed = support.speed();
            contact.previousPush = support.previousPush();
            contact.stiffness = support.stiffness();
            contact.damping = support.damping();
            contact.arm = support.arm();
            contact.loaded = true;
            if (support.arm()) {
                contact.compression = support.rise();
                contact.overTravel = Math.max(0.0, support.rise() - support.up());
                contact.armRise = Mth.clamp(support.rise(), -support.down(), support.up()) - support.ride();
                contact.stopGap = -support.down() - support.rise();
            } else {
                contact.penetration = support.rise();
                contact.compression = support.rise();
            }
            contacts.add(contact);
        }
        solveSupport(contacts, mass, 1.0 / mass, inverseInertia, centerOfMass, gravity,
            new Vector3d(0.0, -gravity * timeStep, 0.0), new Vector3d(), null, contacts.size(), 0, 0, timeStep, null, null);
        double[] pushes = new double[contacts.size()];
        for (int i = 0; i < pushes.length; i++) {
            pushes[i] = contacts.get(i).push;
        }
        return pushes;
    }

    private static boolean solveSupport(
        List<BntPhysicsEvents.WheelContact> contacts, double mass, double inverseMass, Matrix3dc inverseInertia,
        Vector3dc centerOfMass, double gravity, Vector3d deltaVelocity, Vector3dc seedAngular, @Nullable double[] seedGeneral,
        double wheelShare, double beltShare, double wallShare, double timeStep, @Nullable BntArticulation articulation, @Nullable Kick kick
    ) {
        int count = contacts.size();
        double[] inverseEffectiveMass = new double[count];
        double[] softness = new double[count];
        double[] bias = new double[count];
        double[] ceiling = new double[count];
        double[] accumulated = new double[count];
        double[] resting = new double[count];
        double[] tolerance = new double[count];
        Vector3d[] levers = new Vector3d[count];
        Vector3d[] responses = new Vector3d[count];
        double[][] rows = new double[count][];
        double[][] generals = new double[count][];

        for (int i = 0; i < count; i++) {
            BntPhysicsEvents.WheelContact contact = contacts.get(i);
            Aboard aboard = contact.aboard;
            double massShare = aboard != null
                ? contact.belt
                    ? contact.normalMass / Math.max(contact.wall ? aboard.wallShare : aboard.beltShare, 1.0)
                    : aboard.weight() / Math.max(aboard.share, 1.0)
                : contact.belt
                    ? contact.normalMass / Math.max(contact.wall ? wallShare : beltShare, 1.0)
                    : mass / wheelShare;
            double gain;
            double springStrength;
            double dampingStrength;
            double compression;
            double impulseMultiplier;
            double headroomScale;
            boolean bottomed;
            if (contact.belt) {
                gain = BntPhysicsTuning.SUSPENSION_GAIN * massShare;
                springStrength = gain * BntPhysicsTuning.SPRING_SCALE * contact.support / LEVEL_FOUR_DENOMINATOR;
                dampingStrength = gain * BntPhysicsTuning.DAMPING_SCALE * contact.support * DAMPING_CALIBRATION
                    * Math.min(1.0, contact.penetration / CONTACT_REACH);
                compression = contact.penetration;
                impulseMultiplier = BntPhysicsTuning.getTrackMaxImpulseMultiplier();
                headroomScale = Math.max(1.0, contact.support);
                bottomed = false;
            } else if (contact.arm) {
                gain = BntPhysicsTuning.SUSPENSION_GAIN * massShare;
                springStrength = massShare * armSpring(contact.stiffness);
                dampingStrength = massShare * armDamping(contact.stiffness, contact.damping);
                compression = springStrength > 0.0
                    ? massShare * gravity * contact.lean / springStrength + contact.armRise + contact.overTravel
                    : 0.0;
                impulseMultiplier = BntPhysicsTuning.getTrackMaxImpulseMultiplier();
                headroomScale = Math.max(1.0, contact.stiffness);
                bottomed = contact.overTravel > 0.0;
            } else {
                gain = 0.0;
                springStrength = 0.0;
                dampingStrength = 0.0;
                compression = 0.0;
                impulseMultiplier = 0.0;
                headroomScale = 0.0;
                bottomed = false;
            }

            levers[i] = new Vector3d(contact.forcePoint).sub(centerOfMass);
            Vector3d angular = levers[i].cross(contact.normal, new Vector3d());
            responses[i] = inverseInertia.transform(angular, new Vector3d());
            inverseEffectiveMass[i] = inverseMass + angular.dot(responses[i]);
            if (articulation != null) {
                rows[i] = row(articulation, contact, contact.normal);
                generals[i] = articulation.respond(rows[i]);
                inverseEffectiveMass[i] = give(contact, rows[i], generals[i], inverseMass);
            }
            if (!Double.isFinite(inverseEffectiveMass[i]) || inverseEffectiveMass[i] <= 0.0) {
                continue;
            }

            if (contact.wall || !contact.belt && (!contact.arm || contact.overTravel > RIGID_SLOP)) {
                double penetration = contact.arm ? contact.overTravel : contact.penetration;
                bias[i] = penetration < 0.0
                    ? -penetration / timeStep
                    : -Math.min(contact.wall ? WALL_RECOVERY : BntPhysicsTuning.getMaxSuspensionSpeed(),
                        RIGID_BIAS * Math.max(0.0, penetration - RIGID_SLOP) / timeStep);
                ceiling[i] = Double.MAX_VALUE;
                softness[i] = aboard == null ? 0.0 : aboard.softness();
                if (kick != null && !contact.arm) {
                    contact.normalSoftness = softness[i];
                    contact.normalLever = levers[i];
                    contact.normalResponse = responses[i];
                    contact.normalInverseMass = inverseEffectiveMass[i];
                    contact.normalBias = bias[i];
                    contact.normalRow = rows[i];
                    contact.normalGeneral = generals[i];
                }
                continue;
            }

            if (contact.arm && !bottomed) {
                double aboveStop = -contact.stopGap;
                double atStop = compression - Math.max(aboveStop, 0.0);
                if (atStop > 0.0 && aboveStop < atStop / (STOP_STIFFNESS - 1.0)) {
                    springStrength *= STOP_STIFFNESS;
                    compression = aboveStop;
                    dampingStrength = Math.max(dampingStrength, 2.0 * Math.sqrt(springStrength / inverseEffectiveMass[i]));
                }
            }

            if (bottomed) {
                dampingStrength = Math.max(dampingStrength, 2.0 * Math.sqrt(springStrength / inverseEffectiveMass[i]));
            }
            double compliance = timeStep * (dampingStrength + timeStep * springStrength);
            if (compliance > 0.0) {
                softness[i] = 1.0 / compliance;
                bias[i] = -(springStrength * compression + dampingStrength * contact.climbRate * contact.travelUsed)
                    / (dampingStrength + timeStep * springStrength);
                if (contact.arm && contact.stopGap > 0.0) {
                    bias[i] = Math.max(bias[i], contact.stopGap / timeStep);
                }
            }
            double bump = bottomed ? BntPhysicsTuning.getBumpStopScale() : 1.0;
            double headroom = impulseMultiplier * gain * BntPhysicsTuning.getImpulseScale() * timeStep * bump * headroomScale;
            double ramp = contact.previousPush
                + massShare * (BntPhysicsTuning.getMaxSuspensionSpeed() + Math.abs(contact.verticalSpeed));
            ceiling[i] = Math.max(0.0, Math.min(headroom, ramp));
            resting[i] = Mth.clamp(timeStep * springStrength * compression, 0.0, ceiling[i]);
            tolerance[i] = WAKE_SHARE * massShare * gravity * timeStep;
        }

        Vector3d deltaAngularVelocity = new Vector3d(seedAngular);
        Vector3d pointVelocity = new Vector3d();

        if (articulation != null) {
            solveJointed(contacts, articulation, rows, generals, softness, bias, ceiling, deltaVelocity, seedGeneral, accumulated);
            if (kick != null) {
                kick.general = articulation.fall(deltaVelocity);
                if (seedGeneral != null) {
                    BntArticulation.add(kick.general, 1.0, seedGeneral);
                }
                for (int i = 0; i < count; i++) {
                    if (generals[i] != null && accumulated[i] != 0.0) {
                        BntArticulation.add(kick.general, accumulated[i], generals[i]);
                    }
                }
            }
        }
        for (int iteration = 0; articulation == null && iteration < SUPPORT_ITERATIONS; iteration++) {
            for (int i = 0; i < count; i++) {
                if (ceiling[i] <= 0.0) {
                    continue;
                }

                BntPhysicsEvents.WheelContact contact = contacts.get(i);
                deltaAngularVelocity.cross(levers[i], pointVelocity).add(deltaVelocity).add(contact.localVelocity);
                double normalSpeed = pointVelocity.dot(contact.normal);
                double delta = -(normalSpeed + bias[i] + softness[i] * accumulated[i]) / (inverseEffectiveMass[i] + softness[i]);
                double total = Mth.clamp(accumulated[i] + delta, 0.0, ceiling[i]);
                double applied = total - accumulated[i];
                accumulated[i] = total;
                deltaVelocity.fma(applied * inverseMass, contact.normal);
                deltaAngularVelocity.fma(applied, responses[i]);
            }
        }

        if (kick != null && articulation == null) {
            kick.linear.set(deltaVelocity);
            kick.angular.set(deltaAngularVelocity);
        }
        boolean moving = false;
        for (int i = 0; i < count; i++) {
            contacts.get(i).push = accumulated[i];
            moving |= tolerance[i] > 0.0 && Math.abs(accumulated[i] - resting[i]) > tolerance[i];
        }
        return moving;
    }

    private static void solveJointed(
        List<BntPhysicsEvents.WheelContact> contacts, BntArticulation articulation, double[][] rows, double[][] generals,
        double[] softness, double[] bias, double[] ceiling, Vector3dc deltaVelocity, @Nullable double[] seed, double[] accumulated
    ) {
        int[] used = new int[contacts.size()];
        int count = 0;
        for (int i = 0; i < contacts.size(); i++) {
            if (ceiling[i] > 0.0 && rows[i] != null) {
                used[count++] = i;
            }
        }
        double[] fall = articulation.fall(deltaVelocity);
        if (seed != null) {
            BntArticulation.add(fall, 1.0, seed);
        }
        double[][] matrix = new double[count][count];
        double[] target = new double[count];
        double[] bound = new double[count];
        for (int a = 0; a < count; a++) {
            int i = used[a];
            BntPhysicsEvents.WheelContact contact = contacts.get(i);
            for (int b = 0; b < count; b++) {
                matrix[a][b] = BntArticulation.dot(rows[i], generals[used[b]]);
            }
            matrix[a][a] += softness[i];
            target[a] = -(BntArticulation.dot(rows[i], fall) + contact.localVelocity.dot(contact.normal) + bias[i]);
            bound[a] = ceiling[i];
        }
        double[] solution = BntArticulation.solveBox(matrix, target, bound);
        for (int a = 0; a < count; a++) {
            accumulated[used[a]] = solution[a];
        }
    }

    private static void applyContactForces(ServerLevel level, BntPhysicsEvents.WheelContact contact) {
        Vector3d impulse = new Vector3d(contact.normal).mul(contact.push);
        impulse.fma(contact.longitudinalImpulse, contact.normalD);
        impulse.fma(contact.lateralImpulse, contact.sideD);
        if (impulse.lengthSquared() <= 0.0) {
            return;
        }

        if (contact.framePose != null) {
            contact.pose.transformNormalInverse(contact.framePose.transformNormal(impulse));
        }

        ForceTotal forceTotal = contact.mixin.bnt$getForceTotal();
        forceTotal.applyImpulseAtPoint(contact.subLevel, contact.ownPoint(), impulse);
        contact.mixin.bnt$markQueuedForForceApplication();
        if (contact.aboard != null) {
            pressDeck(contact.aboard.deck, contact.worldPoint(), contact.pose.transformNormal(new Vector3d(impulse)).negate());
        } else if (contact.under instanceof ServerSubLevel deck) {
            BntDeckLoads.press(level, deck, contact.worldPoint(), contact.pose.transformNormal(new Vector3d(impulse)).negate());
        }
    }

    private static void pressDeck(ServerSubLevel deck, Vector3d point, Vector3d impulse) {
        RigidBodyHandle handle = deck.isRemoved() ? null : RigidBodyHandle.of(deck);
        if (handle != null && handle.isValid()) {
            Pose3dc pose = deck.logicalPose();
            handle.applyImpulseAtPoint(pose.transformPositionInverse(point), pose.transformNormalInverse(impulse));
        }
    }

    private static double[] row(BntArticulation articulation, BntPhysicsEvents.WheelContact contact, Vector3dc direction) {
        double[] row = articulation.row(contact.subLevel, contact.forcePoint, direction);
        if (contact.aboard != null) {
            BntArticulation.add(row, -1.0, articulation.row(contact.aboard.deck, contact.forcePoint, direction));
        }
        return row;
    }

    private static double give(BntPhysicsEvents.WheelContact contact, double[] row, double[] general, double inverseMass) {
        double give = BntArticulation.dot(row, general);
        return contact.aboard != null && give < JOINT_LOCKED * inverseMass ? 0.0 : give;
    }

    private static void solveTraction(
        Level level, List<ServerSubLevel> assembly, @Nullable ServerSubLevel frame, @Nullable MassData massData,
        List<BntPhysicsEvents.WheelContact> contacts, double timeStep, long step,
        @Nullable BntArticulation articulation, Kick kick, boolean settled
    ) {
        if (massData == null || massData.isInvalid() || massData.getCenterOfMass() == null) {
            return;
        }

        double inverseMass = massData.getInverseMass();
        Matrix3dc inverseInertia = massData.getInverseInertiaTensor();
        Vector3dc centerOfMass = massData.getCenterOfMass();
        if (!Double.isFinite(inverseMass) || inverseMass <= 0.0 || inverseInertia == null) {
            return;
        }

        Map<BlockPos, double[]> treads = new HashMap<>();
        for (BntPhysicsEvents.WheelContact contact : contacts) {
            contact.hasTraction = contact.hasTraction && (!contact.hovering || contact.push > 0.0);
            if (contact.hasTraction) {
                double[] tread = treads.computeIfAbsent(contact.tread, ignored -> new double[7]);
                if (!contact.wall) {
                    tread[0] += Math.max(0.0, contact.push);
                    tread[1]++;
                    tread[3] += contact.patch * contact.width;
                }
            }
        }
        if (treads.isEmpty()) {
            return;
        }
        double gravity = DimensionPhysicsData.getGravity(level).length();
        for (Map.Entry<BlockPos, double[]> entry : treads.entrySet()) {
            double[] tread = entry.getValue();
            tread[2] = treadLoad(level, entry.getKey(), tread[0], timeStep, step);
            tread[3] = tread[3] > 1.0E-9 && gravity > 1.0E-6 ? tread[2] / (gravity * timeStep * tread[3]) : 0.0;
        }

        double response = settled ? 1.0 : BntPhysicsTuning.getTractionResponse();
        double pivotScrub = BntPhysicsTuning.getPivotScrub();
        double trackGrip = BntPhysicsTuning.getTrackGrip();
        double rollingResistance = BntPhysicsTuning.getRollingResistance();

        for (BntPhysicsEvents.WheelContact contact : contacts) {
            if (!contact.hasTraction) {
                continue;
            }

            double[] tread = treads.get(contact.tread);
            double share = tread[0] > 1.0E-9 ? Math.max(0.0, contact.push) / tread[0] : 1.0 / tread[1];
            contact.load = contact.wall ? Math.max(0.0, contact.push) : tread[2] * share;
            contact.lever = new Vector3d(contact.forcePoint).sub(centerOfMass);
            double targetSpeed = contact.isDriven ? contact.surfaceSpeed : 0.0;
            double leadAlong = contact.lead.dot(contact.normalD);
            double longitudinalSpeed = contact.localVelocity.dot(contact.normalD) + leadAlong;
            contact.targetSpeed = targetSpeed;
            contact.goalLongitudinal = longitudinalSpeed
                + response * (targetSpeed + contact.flow.dot(contact.normalD) - longitudinalSpeed) - leadAlong;
            contact.pressure = tread[3];
            double spread = contact.ground.soft() ? BntGround.spread(contact.pressure) : 1.0;
            contact.friction = trackGrip * contact.touchingFriction * spread;
            contact.grip = contact.friction * contact.load;
            contact.driveCap = contact.isDriven && Double.isFinite(contact.driveForce)
                ? contact.driveForce * timeStep * (contact.wall ? 1.0 : share)
                : Double.MAX_VALUE;

            Vector3d angular = contact.lever.cross(contact.normalD, new Vector3d());
            contact.longitudinalResponse = inverseInertia.transform(angular, new Vector3d());
            contact.longitudinalInverseMass = inverseMass + angular.dot(contact.longitudinalResponse);
            angular = contact.lever.cross(contact.sideD, new Vector3d());
            contact.lateralResponse = inverseInertia.transform(angular, new Vector3d());
            contact.lateralInverseMass = inverseMass + angular.dot(contact.lateralResponse);
            if (articulation != null) {
                contact.longitudinalRow = row(articulation, contact, contact.normalD);
                contact.longitudinalGeneral = articulation.respond(contact.longitudinalRow);
                contact.longitudinalInverseMass = give(contact, contact.longitudinalRow, contact.longitudinalGeneral, inverseMass);
                contact.lateralRow = row(articulation, contact, contact.sideD);
                contact.lateralGeneral = articulation.respond(contact.lateralRow);
                contact.lateralInverseMass = give(contact, contact.lateralRow, contact.lateralGeneral, inverseMass);
            }
        }

        double trackYawRate = solveCommandedYawRate(contacts);
        double commandedYawRate = trackYawRate;
        if (commandedYawRate != 0.0) {
            double followable = Math.min(
                followableYawRate(contacts, gravity * BntPhysicsTuning.getSlidingGrip(), hullSpeed(contacts)),
                Math.toRadians(BntPhysicsTuning.getMaxTurnRate()));
            commandedYawRate = Mth.clamp(commandedYawRate, -followable, followable);
        }
        if (commandedYawRate != trackYawRate) {
            double correction = commandedYawRate - trackYawRate;
            for (BntPhysicsEvents.WheelContact contact : contacts) {
                if (contact.hasTraction && contact.isDriven && contact.aboard == null) {
                    double turning = contact.lever.z() * contact.normalD.x() - contact.lever.x() * contact.normalD.z();
                    double leadAlong = contact.lead.dot(contact.normalD);
                    double longitudinalSpeed = contact.localVelocity.dot(contact.normalD) + leadAlong;
                    contact.targetSpeed += correction * turning;
                    contact.goalLongitudinal = longitudinalSpeed
                        + response * (contact.targetSpeed + contact.flow.dot(contact.normalD) - longitudinalSpeed) - leadAlong;
                }
            }
        }
        if (pivotScrub <= 0.0) {
            commandedYawRate = 0.0;
        }
        double straighten = 1.0 - Mth.smoothstep(Math.min(1.0, Math.abs(trackYawRate) / STRAIGHT_YAW_RATE));

        for (BntPhysicsEvents.WheelContact contact : contacts) {
            if (contact.hasTraction) {
                contact.straighten = straighten;
                contact.yawRate = contact.aboard == null ? commandedYawRate : 0.0;
                double leadAcross = contact.lead.dot(contact.sideD);
                double lateralSpeed = contact.localVelocity.dot(contact.sideD) + leadAcross;
                double scrubSpeed = contact.flow.dot(contact.sideD) + contact.yawRate
                    * pivotScrub
                    * (contact.lever.z() * contact.sideD.x() - contact.lever.x() * contact.sideD.z());
                contact.goalLateral = lateralSpeed - response * (lateralSpeed - scrubSpeed) - leadAcross;

                double[] tread = treads.get(contact.tread);
                double weight = tread[0] > 1.0E-9 ? Math.max(0.0, contact.push) : 1.0;
                tread[4] += weight * Math.abs(lateralSpeed - scrubSpeed);
                tread[5] += weight;
            }
        }

        double slidingGrip = BntPhysicsTuning.getSlidingGrip();
        for (BntPhysicsEvents.WheelContact contact : contacts) {
            if (contact.hasTraction) {
                double[] tread = treads.get(contact.tread);
                double slide = Mth.smoothstep(Mth.clamp(
                    ((tread[5] > 0.0 ? tread[4] / tread[5] : 0.0) - SLIP_GRIP) / (SLIP_SLIDE - SLIP_GRIP), 0.0, 1.0));
                contact.slide = slide;
                contact.slideScale = Mth.lerp(slide, 1.0, slidingGrip);
            }
        }

        boolean corner = false;
        Vector3dc face = null;
        for (BntPhysicsEvents.WheelContact contact : contacts) {
            if (!contact.hasTraction || !contact.isDriven || !contact.wall && contact.push <= 0.0) {
                continue;
            }
            if (face == null) {
                face = contact.normal;
            } else if (face.dot(contact.normal) < CORNER_FACING) {
                corner = true;
            }
        }
        for (BntPhysicsEvents.WheelContact contact : contacts) {
            if (contact.hasTraction) {
                bound(contact, rollingResistance, corner);
            }
        }

        Vector3d deltaVelocity = new Vector3d(kick.linear);
        Vector3d deltaAngularVelocity = new Vector3d(kick.angular);
        Vector3d pointVelocity = new Vector3d();
        double[] change = articulation == null ? null : kick.general != null ? kick.general.clone() : articulation.rest();
        for (BntPhysicsEvents.WheelContact contact : contacts) {
            contact.goalLongitudinal -= contact.unseen.dot(contact.normalD);
            contact.goalLateral -= contact.unseen.dot(contact.sideD);
        }
        Vector3d drift = change == null ? null : articulation.drift(change);
        double[] fallen = change == null ? null : change.clone();
        if (change != null) {
            for (BntPhysicsEvents.WheelContact contact : contacts) {
                if (contact.hasTraction && !contact.wall && contact.aboard == null) {
                    contact.goalLongitudinal += BntArticulation.dot(contact.longitudinalRow, change) - drift.dot(contact.normalD);
                    contact.goalLateral += BntArticulation.dot(contact.lateralRow, change) - drift.dot(contact.sideD);
                }
            }
        }

        Set<BlockPos> walled = new HashSet<>();
        for (BntPhysicsEvents.WheelContact contact : contacts) {
            if (contact.wall && contact.hasTraction) {
                walled.add(contact.tread);
            }
        }
        double wallLimit = WALL_PULL * massData.getMass() * gravity * timeStep / Math.max(2, walled.size());
        for (int iteration = 0; iteration < TRACTION_ITERATIONS; iteration++) {
            for (BntPhysicsEvents.WheelContact contact : contacts) {
                if (contact.normalInverseMass > 0.0) {
                    if (change != null) {
                        solveHold(contact, change);
                    } else {
                        solveHold(contact, inverseMass, deltaVelocity, deltaAngularVelocity, pointVelocity);
                    }
                    if (contact.wall && contact.hasTraction) {
                        contact.load = Math.max(0.0, contact.push);
                        bound(contact, rollingResistance, corner);
                    }
                }
                if (!contact.hasTraction) {
                    continue;
                }
                double[] wallDrive = contact.wall && contact.isDriven && Double.isFinite(contact.driveForce) ? treads.get(contact.tread) : null;
                if (wallDrive != null) {
                    double limit = Math.min(contact.driveForce * timeStep, wallLimit);
                    wallDrive[6] -= drivingImpulse(contact);
                    contact.driveCap = Math.max(0.0, limit - wallDrive[6]);
                }
                if (change != null) {
                    solveGrip(contact, change);
                } else {
                    solveGrip(contact, inverseMass, deltaVelocity, deltaAngularVelocity, pointVelocity);
                }
                if (wallDrive != null) {
                    wallDrive[6] += drivingImpulse(contact);
                }
            }
        }
        for (int pass = 0; pass < HOLD_PASSES; pass++) {
            for (BntPhysicsEvents.WheelContact contact : contacts) {
                if (contact.normalInverseMass <= 0.0) {
                    continue;
                }
                if (change != null) {
                    solveHold(contact, change);
                } else {
                    solveHold(contact, inverseMass, deltaVelocity, deltaAngularVelocity, pointVelocity);
                }
            }
        }
        if (frame == null) {
            return;
        }
        Pose3dc framePose = frame.logicalPose();
        if (change != null) {
            BntArticulation.add(change, -1.0, fallen);
        }
        for (ServerSubLevel body : assembly) {
            Vector3d speed;
            Vector3d spin;
            if (change != null) {
                speed = articulation.speed(body, change).add(drift);
                spin = articulation.spin(body, change);
            } else {
                Vector3d lever = framePose.transformPositionInverse(new Vector3d(body.logicalPose().position())).sub(centerOfMass);
                speed = deltaAngularVelocity.cross(lever, lever).add(deltaVelocity);
                spin = new Vector3d(deltaAngularVelocity);
            }
            BntStepMotion.predict(body, framePose.transformNormal(speed), framePose.transformNormal(spin));
        }
    }

    private static double drivingImpulse(BntPhysicsEvents.WheelContact contact) {
        return Math.max(0.0, contact.targetSpeed < 0.0 ? -contact.longitudinalImpulse : contact.longitudinalImpulse);
    }

    private static void bound(BntPhysicsEvents.WheelContact contact, double rollingResistance, boolean corner) {
        double full = contact.friction * contact.load;
        double rolling = (contact.bare && !contact.tire ? rollingResistance * BARE_ROLLING_SHARE : rollingResistance) * contact.load;
        double cap = contact.isDriven
            ? full * contact.driveGrip
            : Mth.lerp(contact.brakeStrength, Math.min(rolling, full), full);
        contact.grip = full * contact.slideScale;
        contact.longitudinalCap = Math.min(cap, contact.grip);
        contact.longitudinalLow = -contact.longitudinalCap;
        contact.longitudinalHigh = contact.longitudinalCap;
        if (corner && contact.wall && contact.targetSpeed != 0.0) {
            double overrun = Math.min(contact.longitudinalCap, rollingResistance * contact.load);
            if (contact.targetSpeed > 0.0) {
                contact.longitudinalLow = -overrun;
            } else {
                contact.longitudinalHigh = overrun;
            }
        }
    }

    private static void solveHold(
        BntPhysicsEvents.WheelContact contact, double inverseMass,
        Vector3d deltaVelocity, Vector3d deltaAngularVelocity, Vector3d pointVelocity
    ) {
        deltaAngularVelocity.cross(contact.normalLever, pointVelocity).add(deltaVelocity).add(contact.localVelocity);
        double applied = hold(contact, pointVelocity.dot(contact.normal));
        deltaVelocity.fma(applied * inverseMass, contact.normal);
        deltaAngularVelocity.fma(applied, contact.normalResponse);
    }

    private static void solveHold(BntPhysicsEvents.WheelContact contact, double[] change) {
        if (contact.normalRow == null || contact.normalGeneral == null) {
            return;
        }
        double applied = hold(contact, BntArticulation.dot(contact.normalRow, change) + contact.localVelocity.dot(contact.normal));
        BntArticulation.add(change, applied, contact.normalGeneral);
    }

    private static double hold(BntPhysicsEvents.WheelContact contact, double normalSpeed) {
        double wanted = normalSpeed + contact.normalBias + contact.normalSoftness * contact.push;
        double total = Math.max(contact.push - wanted / (contact.normalInverseMass + contact.normalSoftness), 0.0);
        double applied = total - contact.push;
        contact.push = total;
        return applied;
    }

    private static double hullSpeed(List<BntPhysicsEvents.WheelContact> contacts) {
        Vector3d velocity = new Vector3d();
        int count = 0;
        for (BntPhysicsEvents.WheelContact contact : contacts) {
            if (contact.hasTraction) {
                velocity.fma(contact.localVelocity.dot(contact.normalD) - contact.flow.dot(contact.normalD), contact.normalD)
                    .fma(contact.localVelocity.dot(contact.sideD) - contact.flow.dot(contact.sideD), contact.sideD);
                count++;
            }
        }
        return count == 0 ? 0.0 : velocity.length() / count;
    }

    private static double followableYawRate(List<BntPhysicsEvents.WheelContact> contacts, double gravity, double speed) {
        double grip = 0.0;
        double load = 0.0;
        for (BntPhysicsEvents.WheelContact contact : contacts) {
            if (contact.hasTraction) {
                grip += contact.grip;
                load += contact.load;
            }
        }
        if (load <= 1.0E-9 || speed <= 1.0E-6) {
            return MAX_COMMANDED_YAW_RATE;
        }
        return Math.min(MAX_COMMANDED_YAW_RATE, grip / load * gravity / speed);
    }

    private static boolean gripSolvable(BntPhysicsEvents.WheelContact contact) {
        return contact.longitudinalInverseMass > 0.0 && contact.lateralInverseMass > 0.0
            && Double.isFinite(contact.longitudinalInverseMass) && Double.isFinite(contact.lateralInverseMass);
    }

    private static void solveGrip(
        BntPhysicsEvents.WheelContact contact, double inverseMass,
        Vector3d deltaVelocity, Vector3d deltaAngularVelocity, Vector3d pointVelocity
    ) {
        if (!gripSolvable(contact)) {
            return;
        }

        deltaAngularVelocity.cross(contact.lever, pointVelocity).add(deltaVelocity).add(contact.localVelocity);
        double longitudinal = contact.longitudinalImpulse;
        double lateral = contact.lateralImpulse;
        settleGrip(contact, pointVelocity.dot(contact.normalD), pointVelocity.dot(contact.sideD));
        double appliedLongitudinal = contact.longitudinalImpulse - longitudinal;
        double appliedLateral = contact.lateralImpulse - lateral;
        deltaVelocity.fma(appliedLongitudinal * inverseMass, contact.normalD).fma(appliedLateral * inverseMass, contact.sideD);
        deltaAngularVelocity.fma(appliedLongitudinal, contact.longitudinalResponse).fma(appliedLateral, contact.lateralResponse);
    }

    private static void solveGrip(BntPhysicsEvents.WheelContact contact, double[] change) {
        if (!gripSolvable(contact) || contact.longitudinalRow == null || contact.lateralRow == null) {
            return;
        }

        double longitudinal = contact.longitudinalImpulse;
        double lateral = contact.lateralImpulse;
        settleGrip(contact,
            BntArticulation.dot(contact.longitudinalRow, change) + contact.localVelocity.dot(contact.normalD),
            BntArticulation.dot(contact.lateralRow, change) + contact.localVelocity.dot(contact.sideD));
        BntArticulation.add(change, contact.longitudinalImpulse - longitudinal, contact.longitudinalGeneral);
        BntArticulation.add(change, contact.lateralImpulse - lateral, contact.lateralGeneral);
    }

    private static void settleGrip(BntPhysicsEvents.WheelContact contact, double longitudinalSpeed, double lateralSpeed) {
        double longitudinal = contact.longitudinalImpulse
            + (contact.goalLongitudinal - longitudinalSpeed) / contact.longitudinalInverseMass;
        double lateral = contact.lateralImpulse
            + (contact.goalLateral - lateralSpeed) / contact.lateralInverseMass;
        double grip = contact.grip;
        double forward = contact.targetSpeed > DRIVE_EPSILON ? contact.driveCap : contact.longitudinalCap;
        double backward = contact.targetSpeed < -DRIVE_EPSILON ? contact.driveCap : contact.longitudinalCap;
        forward = Math.min(forward, contact.longitudinalHigh);
        backward = Math.min(backward, -contact.longitudinalLow);

        double shared = Math.hypot(longitudinal, lateral);
        double scale = shared > grip ? grip / shared : 1.0;
        double circleLongitudinal = Mth.clamp(longitudinal * scale, -backward, forward);
        double circleLateral = lateral * scale;
        if (contact.straighten <= 0.0 || contact.wall) {
            contact.longitudinalImpulse = circleLongitudinal;
            contact.lateralImpulse = circleLateral;
            return;
        }
        double firstLateral = Mth.clamp(lateral, -grip, grip);
        double room = Math.sqrt(Math.max(0.0, grip * grip - firstLateral * firstLateral));
        double firstLongitudinal = Mth.clamp(longitudinal, -Math.min(room, backward), Math.min(room, forward));
        contact.longitudinalImpulse = Mth.lerp(contact.straighten, circleLongitudinal, firstLongitudinal);
        contact.lateralImpulse = Mth.lerp(contact.straighten, circleLateral, firstLateral);
    }

    private static double solveCommandedYawRate(List<BntPhysicsEvents.WheelContact> contacts) {
        double m00 = 0.0;
        double m01 = 0.0;
        double m02 = 0.0;
        double m11 = 0.0;
        double m12 = 0.0;
        double m22 = 0.0;
        double r0 = 0.0;
        double r1 = 0.0;
        double r2 = 0.0;
        int driven = 0;
        double authority = 0.0;
        boolean left = false;
        boolean right = false;

        for (BntPhysicsEvents.WheelContact contact : contacts) {
            if (!contact.hasTraction || !contact.isDriven || contact.wall || contact.aboard != null || contact.belt && contact.push <= 0.0) {
                continue;
            }

            driven++;
            authority += contact.driveGrip;
            double side = contact.lever.dot(contact.sideD);
            left |= side < 0.0;
            right |= side > 0.0;
            double a0 = contact.normalD.x();
            double a1 = contact.normalD.z();
            double a2 = contact.lever.z() * contact.normalD.x() - contact.lever.x() * contact.normalD.z();
            double b = contact.targetSpeed;
            m00 += a0 * a0;
            m01 += a0 * a1;
            m02 += a0 * a2;
            m11 += a1 * a1;
            m12 += a1 * a2;
            m22 += a2 * a2;
            r0 += a0 * b;
            r1 += a1 * b;
            r2 += a2 * b;
        }

        if (driven < 2 || !left || !right) {
            return 0.0;
        }

        double ridge = 1.0E-6 * (m00 + m11 + m22) + 1.0E-12;
        m00 += ridge;
        m11 += ridge;
        m22 += ridge;
        double cofactor02 = m01 * m12 - m02 * m11;
        double cofactor12 = m01 * m02 - m00 * m12;
        double cofactor22 = m00 * m11 - m01 * m01;
        double determinant = m00 * (m11 * m22 - m12 * m12) + m01 * (m02 * m12 - m01 * m22) + m02 * cofactor02;
        if (!Double.isFinite(determinant) || Math.abs(determinant) < 1.0E-12) {
            return 0.0;
        }

        double yawRate = (cofactor02 * r0 + cofactor12 * r1 + cofactor22 * r2) / determinant * authority / driven;
        return Double.isFinite(yawRate) ? Mth.clamp(yawRate, -MAX_COMMANDED_YAW_RATE, MAX_COMMANDED_YAW_RATE) : 0.0;
    }

    private static void report(ServerLevel level, ServerSubLevel subLevel, int wheels,
                               List<BntPhysicsEvents.WheelContact> nearGround, List<BntPhysicsEvents.WheelContact> solved,
                               int bodies, int freeAxes, double mass) {
        long now = level.getGameTime();
        if (!BntDebug.VEHICLES.on() || now % 20L != 0L || nearGround.isEmpty() && solved.isEmpty()
            || Long.valueOf(now).equals(REPORTED.get(subLevel))) {
            return;
        }
        REPORTED.put(subLevel, now);

        StringBuilder line = new StringBuilder();
        double yaw = 0.0;
        for (BntPhysicsEvents.WheelContact contact : nearGround) {
            yaw = contact.yawRate;
            line.append(String.format(" [%s %s %s comp%.2f rise%.2f over%.2f stop%.2f hold%.2f floor%.2f push%.2f vy%.2f %s tgt%.2f grip%.2f pressure%.1f slide%.2f lon%.2f lat%.2f]",
                contact.pos.toShortString(), contact.loaded ? "on" : "off", contact.arm ? "arm" : "rigid", contact.compression,
                contact.armRise, contact.overTravel, contact.stopGap,
                contact.hold, contact.carried, contact.push, contact.verticalSpeed,
                contact.tread == null ? "none" : contact.tire ? (contact.isDriven ? "tire" : "tire-free") : contact.bare ? "bare" : contact.isDriven ? "drive" : "free",
                contact.targetSpeed, contact.grip, contact.pressure, contact.slide, contact.longitudinalImpulse, contact.lateralImpulse));
        }

        int beltContacts = 0;
        double beltPush = 0.0;
        double beltLongitudinal = 0.0;
        double beltLateral = 0.0;
        double deepest = 0.0;
        for (BntPhysicsEvents.WheelContact contact : solved) {
            if (contact.belt) {
                beltContacts++;
                beltPush += contact.push;
                beltLongitudinal += contact.longitudinalImpulse;
                beltLateral += contact.lateralImpulse;
                deepest = Math.max(deepest, contact.penetration);
            }
        }
        Vector3d first = solved.isEmpty() ? nearGround.get(0).ownPoint() : solved.get(0).ownPoint();
        Vec3 at = subLevel.logicalPose().transformPosition(new Vec3(first.x, first.y, first.z));
        Vector3d middle = new Vector3d();
        List<BntPhysicsEvents.WheelContact> spread = solved.isEmpty() ? nearGround : solved;
        for (BntPhysicsEvents.WheelContact contact : spread) {
            middle.add(contact.ownPoint());
        }
        middle.div(spread.size());
        Vec3 centre = subLevel.logicalPose().transformPosition(new Vec3(middle.x, middle.y, middle.z));
        BntDebug.VEHICLES.log("vehicle at {} centre {} bodies {} free axes {} mass {} wheels {} near ground {} belt contacts {} belt push {} belt lon {} belt lat {} belt depth {} yaw {}{}",
            String.format("%.1f %.1f %.1f", at.x, at.y, at.z), String.format("%.2f %.2f", centre.x, centre.z), bodies, freeAxes, String.format("%.1f", mass), wheels, nearGround.size(), beltContacts,
            String.format("%.2f", beltPush), String.format("%.2f", beltLongitudinal), String.format("%.2f", beltLateral),
            String.format("%.3f", deepest), String.format("%.2f", yaw), line);
    }

    private static void reportWalls(Level level, List<BntPhysicsEvents.WheelContact> contacts, double mass) {
        if (!BntDebug.WALLS.on()) {
            return;
        }
        boolean walls = false;
        for (BntPhysicsEvents.WheelContact contact : contacts) {
            walls |= contact.wall;
        }
        if (!walls) {
            return;
        }
        StringBuilder line = new StringBuilder();
        for (BntPhysicsEvents.WheelContact contact : contacts) {
            if (!contact.hasTraction) {
                continue;
            }
            line.append(String.format(" [%s at %.2f %.2f %.2f n %.2f %.2f %.2f d %.2f %.2f %.2f pen%.3f push%.2f load%.2f grip%.2f cap%.2f drive%.2f lon%.2f lat%.2f vlon%.2f vlat%.2f glon%.2f glat%.2f tgt%.2f str%.2f vup%.2f rise%.2f climb%.2f used%.2f]",
                contact.wall ? "WALL" : contact.belt ? "belt" : "wheel",
                contact.forcePoint.x, contact.forcePoint.y, contact.forcePoint.z,
                contact.normal.x(), contact.normal.y(), contact.normal.z(),
                contact.normalD.x(), contact.normalD.y(), contact.normalD.z(),
                contact.penetration, contact.push, contact.load, contact.grip, contact.longitudinalCap,
                contact.driveCap == Double.MAX_VALUE ? -1.0 : contact.driveCap,
                contact.longitudinalImpulse, contact.lateralImpulse,
                contact.localVelocity.dot(contact.normalD), contact.localVelocity.dot(contact.sideD),
                contact.goalLongitudinal, contact.goalLateral, contact.targetSpeed, contact.straighten,
                contact.localVelocity.dot(contact.normal), contact.rise, contact.climbRate, contact.travelUsed));
        }
        BntDebug.WALLS.log("step {} mass {}{}", level.getGameTime(), String.format("%.1f", mass), line);
    }

    private static void applyAllBatchedForces(ServerLevel level) {
        for (KineticBlockEntity kbe : BntPhysicsRegistry.getEnabled(level)) {
            KineticBlockEntityPhysicsAccess mixin = (KineticBlockEntityPhysicsAccess)kbe;
            if (mixin.bnt$consumeQueuedForForceApplication()) {
                ForceTotal forceTotal = mixin.bnt$getForceTotal();
                RigidBodyHandle handle = null;
                if (!kbe.isRemoved() && Sable.HELPER.getContaining(kbe) instanceof ServerSubLevel subLevel && !subLevel.isRemoved()) {
                    handle = RigidBodyHandle.of(subLevel);
                }

                if (handle != null && handle.isValid()) {
                    handle.applyForcesAndReset(forceTotal);
                } else {
                    forceTotal.reset();
                }
            }
        }
    }

    private static void playLandingSound(KineticBlockEntity kbe, BlockState state) {
        Level level = kbe.getLevel();
        if (level instanceof ServerLevel && BntPhysicsTuning.isLandingSoundsEnabled()) {
            BlockPos soundPos = kbe.getBlockPos();
            SoundEvent hitSound;
            float volume;
            float pitch;
            if (BntCogwheels.isIndustrial(state)) {
                Block industrialIronBlock = AllBlocks.INDUSTRIAL_IRON_BLOCK.get();
                hitSound = industrialIronBlock.getSoundType(industrialIronBlock.defaultBlockState(), level, soundPos, null).getBreakSound();
                volume = 0.9F;
                pitch = 0.95F;
            } else {
                hitSound = Blocks.STRIPPED_OAK_WOOD.getSoundType(Blocks.STRIPPED_OAK_WOOD.defaultBlockState(), level, soundPos, null).getBreakSound();
                volume = 0.55F;
                pitch = 1.15F;
            }

            level.playSound(null, soundPos, hitSound, SoundSource.BLOCKS, volume, pitch);
        }
    }

    private static double computeRenderExtensionForPose(
        KineticBlockEntity kbe, Pose3dc pose, SubLevel subLevel
    ) {
        return computeRenderExtensionForPose(kbe, pose, subLevel, false);
    }

    private static double computeRenderExtensionForPose(
        KineticBlockEntity kbe, Pose3dc pose, SubLevel subLevel, boolean follow
    ) {
        BlockState state = kbe.getBlockState();
        BntSuspension.Arm arm = BntSuspension.arm(kbe);
        if (!state.hasProperty(BlockStateProperties.AXIS) || arm == null) {
            return 0.0;
        }
        double travel = BntSuspension.travel(kbe);
        double up = arm.upTravel(travel);
        double down = arm.downTravel(travel);
        Axis axis = state.getValue(BlockStateProperties.AXIS);
        BntPhysicsEvents.Reach reach = reachGround(kbe, travelDirection(axis, arm.up()), pose, subLevel, getContactSeat(kbe, state),
            getContactRadius(state.getBlock(), isInTrack(kbe) || BntTires.wrapped(kbe.getLevel(), kbe.getBlockPos())), arm, up, down, 0.0, true, follow);
        return reach.grounded() ? -Mth.clamp(reach.rise(), -down, up) : down;
    }

    private static BntPhysicsEvents.TerrainCastResult computeMaxExtensionToTerrain(
        KineticBlockEntity kbe, Vec3 centre, Vec3 standing, double radius, double above, double below,
        Vector3dc normalD, Pose3dc pose, SubLevel containingSubLevel, boolean shared
    ) {
        Vec3 sampleAxis = JOMLConversion.toMojang(normalD).normalize();
        Vec3 up = pressUp(kbe);
        long now = kbe.getLevel().getGameTime();
        Vec3 stood = pose.transformPosition(standing);
        double[] castKey = castKey(pose, centre, sampleAxis, up, radius, above, below, stood);
        if (shared && kbe instanceof KineticBlockEntityPhysicsAccess cached
            && cached.bnt$getTerrainCast() instanceof BntPhysicsEvents.TerrainCast cast
            && cast.matches(now, containingSubLevel, castKey)) {
            return cast.result;
        }

        double maxCastHeight = above + CAST_HEADROOM;
        boolean lifted = isInTrack(kbe) || BntGround.embedded(kbe.getLevel(), stood, pose.transformNormal(new Vector3d(up.x, up.y, up.z)),
            subLevel -> subLevel == containingSubLevel);
        double climb = lifted ? Double.POSITIVE_INFINITY : Math.max(0.0, BntBeltContacts.STEP_HEIGHT - radius);
        double minExtension = NO_GROUND;
        Direction minNormal = Direction.UP;
        SubLevel minHitSubLevel = null;
        BlockPos minInteractingBlock = null;
        boolean minSide = false;
        boolean blocked = false;

        double[] offsets = getTerrainSampleOffsets(radius);
        BntPhysicsEvents.GroundHit[] hits = new BntPhysicsEvents.GroundHit[offsets.length];
        for (int sample = 0; sample < offsets.length; sample++) {
            BntPhysicsEvents.GroundHit hit = castGround(kbe, centre, stood, sampleAxis, offsets[sample], radius, maxCastHeight, above, below,
                pose, containingSubLevel, climb);
            if (hit == BLOCKED_GROUND) {
                blocked = true;
                hit = null;
            }
            hits[sample] = hit;
        }

        BntPhysicsEvents.GroundHit[] candidates = new BntPhysicsEvents.GroundHit[offsets.length * 2 - 1];
        double[] candidateOffsets = new double[candidates.length];
        for (int sample = 0; sample < offsets.length; sample++) {
            candidates[sample] = hits[sample];
            candidateOffsets[sample] = offsets[sample];
        }
        for (int sample = 0; sample + 1 < offsets.length; sample++) {
            BntPhysicsEvents.GroundHit first = hits[sample];
            BntPhysicsEvents.GroundHit second = hits[sample + 1];
            double firstY = first == null ? Double.NEGATIVE_INFINITY : first.y();
            double secondY = second == null ? Double.NEGATIVE_INFINITY : second.y();
            if (first == null && second == null || Math.abs(firstY - secondY) <= EDGE_RISE) {
                continue;
            }
            BntPhysicsEvents.GroundHit top = firstY > secondY ? first : second;
            double onTop = firstY > secondY ? offsets[sample] : offsets[sample + 1];
            double offTop = firstY > secondY ? offsets[sample + 1] : offsets[sample];
            for (int step = 0; step < EDGE_STEPS; step++) {
                double half = (onTop + offTop) * 0.5;
                BntPhysicsEvents.GroundHit probe = castGround(kbe, centre, stood, sampleAxis, half, radius, maxCastHeight, above, below,
                    pose, containingSubLevel, climb);
                if (probe != null && probe != BLOCKED_GROUND && probe.y() >= top.y() - EDGE_RISE * 0.5) {
                    onTop = half;
                } else {
                    offTop = half;
                }
            }
            candidates[offsets.length + sample] = top;
            candidateOffsets[offsets.length + sample] = (onTop + offTop) * 0.5;
        }

        for (int candidate = 0; candidate < candidates.length; candidate++) {
            BntPhysicsEvents.GroundHit hit = candidates[candidate];
            if (hit == null) {
                continue;
            }
            double offset = candidateOffsets[candidate];
            double bulge = radius - Math.sqrt(Math.max(0.0, radius * radius - offset * offset));
            double dist = centre.dot(up) - hit.y() + bulge;
            if (dist < minExtension) {
                minExtension = dist;
                minNormal = hit.face();
                minHitSubLevel = hit.subLevel();
                minInteractingBlock = hit.block();
                minSide = hit.side();
            }
        }

        if (shared && kbe instanceof KineticBlockEntityPhysicsAccess access) {
            if (minInteractingBlock != null) {
                access.bnt$setHeldTerrain(new BntPhysicsEvents.TerrainCastResult(minExtension, minNormal, minHitSubLevel, null, minSide));
            } else if (!blocked) {
                access.bnt$setHeldTerrain(null);
            } else if (access.bnt$getHeldTerrain() instanceof BntPhysicsEvents.TerrainCastResult held) {
                minExtension = held.maxExtension;
                minNormal = held.normal;
                minHitSubLevel = held.subLevel;
                minSide = held.side;
            }
        }

        BntPhysicsEvents.TerrainCastResult result =
            new BntPhysicsEvents.TerrainCastResult(minExtension, minNormal, minHitSubLevel, minInteractingBlock, minSide);
        if (shared && kbe instanceof KineticBlockEntityPhysicsAccess access) {
            access.bnt$setTerrainCast(new BntPhysicsEvents.TerrainCast(now, containingSubLevel, castKey, result));
        }
        return result;
    }

    private static double[] castKey(
        Pose3dc pose, Vec3 centre, Vec3 sampleAxis, Vec3 upward, double radius, double above, double below, Vec3 standing
    ) {
        Vec3 origin = pose.transformPosition(centre);
        Vec3 along = pose.transformPosition(centre.add(sampleAxis));
        Vec3 up = pose.transformPosition(centre.add(upward));
        return new double[]{
            centre.x, centre.y, centre.z, origin.x, origin.y, origin.z, along.x, along.y, along.z, up.x, up.y, up.z,
            radius, above, below, standing.x, standing.y, standing.z
        };
    }

    private record GroundHit(double y, Direction face, @Nullable SubLevel subLevel, @Nullable BlockPos block, boolean side) {
    }

    private static final BntPhysicsEvents.GroundHit BLOCKED_GROUND =
        new BntPhysicsEvents.GroundHit(Double.NaN, Direction.UP, null, null, false);

    @Nullable
    private static BntPhysicsEvents.GroundHit castGround(
        KineticBlockEntity kbe, Vec3 centre, Vec3 standing, Vec3 sampleAxis, double sampleOffset, double radius, double maxCastHeight,
        double above, double below, Pose3dc pose, SubLevel containingSubLevel, double climb
    ) {
        Vec3 upward = pressUp(kbe);
        double centreHeight = centre.dot(upward);
        Vec3 localPosO = centre.add(sampleAxis.scale(sampleOffset));
        Vec3 globalRayStart = pose.transformPosition(localPosO.add(upward.scale(maxCastHeight)));
        Vec3 globalRayEnd = pose.transformPosition(localPosO.subtract(upward.scale(NO_GROUND)));
        List<SubLevel> ignoredSubLevels = new ArrayList<>();
        double clearHeight = pose.transformPositionInverse(standing).dot(upward) + radius - OVERHEAD_LAP;
        boolean lowered = pose.transformNormal(new Vector3d(upward.x, upward.y, upward.z)).y < FLOOR_FACING;

        for (int attempts = 0; attempts < 8; attempts++) {
            ClipContext clipContext = new ClipContext(
                globalRayStart, globalRayEnd, net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, CollisionContext.empty()
            );
            ((ClipContextExtension)clipContext)
                .sable$setSubLevelIgnoring(subLevel -> subLevel == containingSubLevel || ignoredSubLevels.contains(subLevel)
                    || BntToolgun.passable(subLevel));
            BlockHitResult clipResult = kbe.getLevel().clip(clipContext);
            if (clipResult.getType() == Type.MISS) {
                return null;
            }

            SubLevel hitSubLevel = Sable.HELPER.getContaining(kbe.getLevel(), clipResult.getLocation());
            if (!lowered && hitSubLevel == null) {
                Vec3 clear = pose.transformPosition(localPosO.add(upward.scale(clearHeight - centreHeight)));
                if (hangsOver(kbe.getLevel(), clear, clipResult.isInside() ? globalRayStart : clipResult.getLocation())) {
                    globalRayStart = clear;
                    lowered = true;
                    continue;
                }
            }
            if (clipResult.isInside()) {
                if (hitSubLevel != null && hitSubLevel != containingSubLevel && !ignoredSubLevels.contains(hitSubLevel)) {
                    ignoredSubLevels.add(hitSubLevel);
                    continue;
                }
                return BLOCKED_GROUND;
            }

            Vec3 localHitPos = pose.transformPositionInverse(
                hitSubLevel == null ? clipResult.getLocation() : hitSubLevel.logicalPose().transformPosition(clipResult.getLocation())
            );
            double hitHeight = localHitPos.dot(upward);
            if (hitHeight > centreHeight + above) {
                if (hitSubLevel == null || ignoredSubLevels.contains(hitSubLevel)) {
                    return null;
                }
                ignoredSubLevels.add(hitSubLevel);
            } else if (hitSubLevel != null && hitSubLevel != containingSubLevel && hitHeight > centreHeight + radius) {
                if (ignoredSubLevels.contains(hitSubLevel)) {
                    return null;
                }
                ignoredSubLevels.add(hitSubLevel);
            } else {
                if (hitHeight < centreHeight - below) {
                    return null;
                }

                Direction dir = clipResult.getDirection();
                Vector3d hitNormal = new Vector3d(dir.getStepX(), dir.getStepY(), dir.getStepZ());
                if (hitSubLevel != null) {
                    hitSubLevel.logicalPose().transformNormal(hitNormal);
                }
                Vec3 worldHit = pose.transformPosition(localHitPos);
                Vector3d up = pose.transformNormal(new Vector3d(upward.x, upward.y, upward.z));
                if (up.y < FLOOR_FACING) {
                    if (hitNormal.dot(up) >= FLOOR_FACING
                        && up.dot(worldHit.x - standing.x, worldHit.y - standing.y, worldHit.z - standing.z) < 0.0) {
                        return new BntPhysicsEvents.GroundHit(hitHeight, dir, hitSubLevel, clipResult.getBlockPos(), false);
                    }
                } else if (!(hitNormal.dot(0.0, 1.0, 0.0) < 0.5)) {
                    if (worldHit.y < standing.y + climb) {
                        return new BntPhysicsEvents.GroundHit(hitHeight, dir, hitSubLevel, clipResult.getBlockPos(), false);
                    }
                } else if (hitNormal.dot(up) >= 0.5
                    && hitNormal.dot(standing.x - worldHit.x, standing.y - worldHit.y, standing.z - worldHit.z) > 0.0) {
                    return new BntPhysicsEvents.GroundHit(hitHeight, dir, hitSubLevel, clipResult.getBlockPos(), true);
                }
                if (hitSubLevel == null || ignoredSubLevels.contains(hitSubLevel)) {
                    return null;
                }
                ignoredSubLevels.add(hitSubLevel);
            }
        }
        return null;
    }

    private static boolean hangsOver(Level level, Vec3 clear, Vec3 surface) {
        if (surface.y - clear.y <= 0.0) {
            return false;
        }
        ClipContext clipContext = new ClipContext(
            clear, surface, net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, CollisionContext.empty());
        ((ClipContextExtension)clipContext).sable$setSubLevelIgnoring(subLevel -> true);
        BlockHitResult hit = level.clip(clipContext);
        return hit.getType() != Type.MISS && !hit.isInside() && hit.getDirection() == Direction.DOWN;
    }

    private static double[] getTerrainSampleOffsets(double wheelRadius) {
        double outer = wheelRadius * 2.0 / 3.0;
        double inner = wheelRadius / 3.0;
        return new double[]{-wheelRadius, -outer, -inner, 0.0, inner, outer, wheelRadius};
    }

    private static Vec3 getWheelCenter(KineticBlockEntity kbe, BlockState state) {
        Vec3 center = kbe.getBlockPos()
            .getCenter()
            .add(BntCogwheelPairing.seamOffset(state));
        if (kbe instanceof KineticBlockEntityPhysicsAccess access) {
            center = center.add(access.bnt$getAlignmentOffsetX(), access.bnt$getAlignmentOffsetY(), access.bnt$getAlignmentOffsetZ());
        }

        return center;
    }

    private static Vector3dc groundAxis(Vector3dc axis, Vector3dc up) {
        Vector3d flattened = new Vector3d(axis).fma(-axis.dot(up), up);
        double length = flattened.length();
        return length < 1.0E-4 ? axis : flattened.div(length);
    }

    private static Vec3 pressUp(KineticBlockEntity kbe) {
        return BntSuspension.vector(BntSuspension.up(kbe));
    }

    private static boolean rolls(Axis axis, Vec3 up) {
        return BntSuspension.along(axis).cross(up).lengthSqr() >= 0.25;
    }

    private static Vector3dc travelDirection(Axis axis, Vec3 up) {
        Vec3 travel = BntSuspension.along(axis).cross(up);
        return travel.lengthSqr() < 0.25 ? getTravelDirection(axis) : new Vector3d(travel.x, travel.y, travel.z);
    }

    private static Vector3dc getTravelDirection(Axis axis) {
        if (axis == Axis.Y) {
            return new Vector3d(1.0, 0.0, 0.0);
        } else {
            Vec3i sideVec = Direction.get(AxisDirection.POSITIVE, axis).getNormal();
            return new Vector3d(-sideVec.getZ(), 0.0, sideVec.getX());
        }
    }

    private static class WheelContact {
        KineticBlockEntityPhysicsAccess mixin;
        ServerSubLevel subLevel;
        Pose3d pose;
        @Nullable
        Pose3dc framePose;
        @Nullable
        Vector3d ownPoint;
        Vector3d forcePoint;
        Vector3d normal;
        Vector3d lever;
        Vector3dc normalD;
        Vector3dc sideD;
        Vector3d localVelocity;
        Vector3d lead = new Vector3d();
        Vector3d unseen = new Vector3d();
        @Nullable
        SubLevel under;
        @Nullable
        Aboard aboard;
        double coverage;
        @Nullable
        BlockPos groundPos;
        @Nullable
        Direction groundFace;
        @Nullable
        BlockState groundState;
        Vector3d flow = new Vector3d();
        double compression;
        double lean = 1.0;
        double overTravel;
        double armRise;
        double stopGap;
        double up;
        double down;
        double lowest;
        double ride;
        Vector3d stood;
        double rise;
        double climbRate;
        double travelUsed;
        double standing = 1.0;
        double surfaceSpeed;
        double targetSpeed;
        double penetration;
        double support;
        double previousPush;
        double touchingFriction;
        BntGround.Surface ground = BntGround.UNKNOWN;
        double patch;
        double width;
        double pressure;
        double slide;
        double normalMass;
        double verticalSpeed;
        double brakeStrength;
        double stiffness;
        double damping;
        BlockPos pos;
        double hold;
        double carried;
        double push;
        double yawRate;
        double goalLongitudinal;
        double goalLateral;
        double load;
        double grip;
        double driveForce;
        BntPowerDrive.Meter power;
        double driveCap = Double.MAX_VALUE;
        double driveGrip = 1.0;
        double straighten;
        double longitudinalCap;
        double longitudinalLow;
        double longitudinalHigh;
        double longitudinalInverseMass;
        double lateralInverseMass;
        Vector3d longitudinalResponse;
        Vector3d lateralResponse;
        Vector3d normalLever;
        Vector3d normalResponse;
        double normalInverseMass;
        double normalBias;
        double normalSoftness;
        double[] normalRow;
        double[] normalGeneral;
        double friction;
        double slideScale = 1.0;
        double[] longitudinalRow;
        double[] longitudinalGeneral;
        double[] lateralRow;
        double[] lateralGeneral;
        double longitudinalImpulse;
        double lateralImpulse;
        @Nullable
        BlockPos tread;
        boolean hovering;
        boolean hasTraction;
        boolean isDriven;
        boolean bare;
        boolean tire;
        boolean loaded;
        boolean belt;
        boolean wall;
        boolean flange;
        boolean arm;

        Vector3d ownPoint() {
            return this.ownPoint != null ? this.ownPoint : this.forcePoint;
        }

        Vector3d worldPoint() {
            return this.pose.transformPosition(this.ownPoint(), new Vector3d());
        }

        void spring(double sprung) {
            this.compression = sprung;
            this.overTravel = Math.max(0.0, sprung - this.up);
            this.armRise = Mth.clamp(sprung, -this.down, this.up) - this.ride;
            this.stopGap = -this.lowest - sprung;
        }

        void settle() {
            Vector3d now = this.pose.transformPosition(this.ownPoint(), new Vector3d());
            if (this.stood != null) {
                double sunk = (this.framePose == null ? this.pose : this.framePose)
                    .transformNormal(new Vector3d(this.normal)).dot(this.stood.sub(now));
                if (this.arm) {
                    this.rise += sunk;
                    this.spring(this.compression + sunk);
                } else {
                    this.penetration += sunk;
                    this.compression += this.belt ? 0.0 : sunk;
                }
            }
            this.stood = now;
        }

        void follow(Level level) {
            this.flow = (this.framePose == null ? this.pose : this.framePose)
                .transformNormalInverse(BntGround.flow(level, this.groundPos, this.groundFace));
        }
    }

    private static final class Aboard {
        final ServerSubLevel deck;
        final List<ServerSubLevel> riders;
        @Nullable
        final MassData mass;
        double share;
        double beltShare;
        double wallShare;

        Aboard(ServerSubLevel deck, List<ServerSubLevel> riders, @Nullable MassData mass) {
            this.deck = deck;
            this.riders = riders;
            this.mass = mass;
        }

        double weight() {
            return this.mass == null || this.mass.isInvalid() ? 0.0 : this.mass.getMass();
        }

        double softness() {
            double weight = this.weight();
            return weight > 0.0 ? JOINED_SOFTNESS / weight : 0.0;
        }

        @Nullable
        MassData joined() {
            return this.riders.size() == 1 ? null : this.mass;
        }

        void cover(BntPhysicsEvents.WheelContact contact) {
            if (contact.wall) {
                this.wallShare += contact.coverage;
            } else {
                this.beltShare += contact.coverage;
            }
        }
    }

    private static final class Kick {
        final Vector3d linear = new Vector3d();
        final Vector3d angular = new Vector3d();
        @Nullable
        double[] general;
    }

    private static class TerrainCastResult {
        final double maxExtension;
        final Direction normal;
        @Nullable
        final SubLevel subLevel;
        @Nullable
        final BlockPos minInteractingBlock;
        final boolean side;

        TerrainCastResult(
            double maxExtension, Direction normal, @Nullable SubLevel subLevel, @Nullable BlockPos minInteractingBlock, boolean side
        ) {
            this.maxExtension = maxExtension;
            this.normal = normal;
            this.subLevel = subLevel;
            this.minInteractingBlock = minInteractingBlock;
            this.side = side;
        }
    }

    private record TerrainCast(long tick, SubLevel from, double[] key, BntPhysicsEvents.TerrainCastResult result) {
        boolean matches(long now, SubLevel containing, double[] castKey) {
            return this.tick == now && this.from == containing && Arrays.equals(this.key, castKey);
        }
    }
}
