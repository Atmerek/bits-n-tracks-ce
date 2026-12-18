package dev.qwxon.bitsntracks.physics;

import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PathedCogwheelNode;
import com.simibubi.create.content.kinetics.RotationPropagator;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.infrastructure.config.AllConfigs;
import dev.qwxon.bitsntracks.content.BntCogwheelPairing;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainEngagement;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChains;
import dev.qwxon.bitsntracks.mixin.accessor.RotationPropagatorAccessor;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

public final class BntTransmission {
    private static final int VERIFY_TICKS = 10;
    private static final long REPAIR_COOLDOWN = 10L;
    private static final int REACH_LIMIT = 256;
    public static final int HELD_SHIFT = 6;
    private static final Direction[] NO_FACES = {};
    private static final Direction[] X_FACES = {Direction.EAST, Direction.WEST};
    private static final Direction[] Y_FACES = {Direction.UP, Direction.DOWN};
    private static final Direction[] Z_FACES = {Direction.SOUTH, Direction.NORTH};
    private static final Set<KineticBlockEntity> ISOLATED = Collections.newSetFromMap(new IdentityHashMap<>());
    private static boolean raw;

    private BntTransmission() {
    }

    public static void tick(Level level, BntFlangedCogwheelBlockEntity cogwheel) {
        Set<BlockPos> group = leaderGroup(level, cogwheel);
        if (group == null) {
            return;
        }
        int signal = 0;
        boolean uniform = true;
        boolean moved = false;
        int applied = cogwheel.transmissionSignal();
        for (BlockPos pos : group) {
            if (level.getBlockEntity(pos) instanceof BntFlangedCogwheelBlockEntity member) {
                signal = Math.max(signal, member.brakeSignal());
                uniform &= member.transmissionSignal() == applied;
                moved |= member.takeSpeedChange();
            }
        }
        long now = level.getGameTime();
        if (signal == applied && uniform) {
            if (signal == 0
                || !moved && Math.floorMod(now + cogwheel.getBlockPos().hashCode(), VERIFY_TICKS) != 0
                || cogwheel.transmissionRepaired() > now - REPAIR_COOLDOWN
                || classified(level, group)) {
                return;
            }
        }
        repair(level, group, signal);
        cogwheel.transmissionRepaired(now);
        for (BlockPos pos : group) {
            if (level.getBlockEntity(pos) instanceof BntFlangedCogwheelBlockEntity member) {
                member.takeSpeedChange();
            }
        }
    }

    public static float ratio(int signal) {
        return 1.0F - Math.min(signal, BntBrakes.MAX) / (float)BntBrakes.MAX;
    }

    public static float scale(KineticBlockEntity from, KineticBlockEntity to, float modifier) {
        if (raw) {
            return modifier;
        }
        if (!ISOLATED.isEmpty() && ISOLATED.contains(from) != ISOLATED.contains(to)) {
            return 0.0F;
        }
        float scaled = modifier;
        if (from instanceof BntFlangedCogwheelBlockEntity cogwheel && feeds(cogwheel, to.getBlockPos())) {
            float ratio = ratio(cogwheel.transmissionSignal());
            if (ratio <= 0.0F || Math.abs(from.getTheoreticalSpeed() / ratio) > maxSpeed()) {
                return 0.0F;
            }
            scaled /= ratio;
        }
        if (to instanceof BntFlangedCogwheelBlockEntity cogwheel && feeds(cogwheel, from.getBlockPos())) {
            float ratio = ratio(cogwheel.transmissionSignal());
            if (ratio <= 0.0F || Math.abs(to.getTheoreticalSpeed() / ratio) > maxSpeed()) {
                return 0.0F;
            }
            scaled *= ratio;
        }
        return scaled;
    }

    private static float maxSpeed() {
        return AllConfigs.server().kinetics.maxRotationSpeed.get();
    }

    public static boolean feeds(BntFlangedCogwheelBlockEntity cogwheel, BlockPos neighbour) {
        int inputs = cogwheel.transmissionInputs();
        if (inputs == 0) {
            return false;
        }
        BlockPos diff = neighbour.subtract(cogwheel.getBlockPos());
        Direction face = Direction.fromDelta(diff.getX(), diff.getY(), diff.getZ());
        return face != null && ((inputs | inputs >> HELD_SHIFT) & 1 << face.ordinal()) != 0;
    }

    private static boolean connected(KineticBlockEntity a, KineticBlockEntity b) {
        boolean was = raw;
        raw = true;
        try {
            return RotationPropagator.isConnected(a, b) || RotationPropagator.isConnected(b, a);
        } finally {
            raw = was;
        }
    }

    @Nullable
    private static Set<BlockPos> leaderGroup(Level level, BntFlangedCogwheelBlockEntity cogwheel) {
        BlockPos pos = cogwheel.getBlockPos();
        KineticBlockEntity track = BntCogwheelPairing.beltTwin(cogwheel);
        BlockPos controllerPos = BntChains.controllerPos(track);
        if (controllerPos != null) {
            if (!controllerPos.equals(pos)) {
                return null;
            }
            Set<BlockPos> group = new LinkedHashSet<>();
            for (PathedCogwheelNode node : BntChains.nodes(level, controllerPos)) {
                add(level, group, controllerPos.offset(node.localPos()));
            }
            add(level, group, pos);
            return group;
        }
        BlockPos partnerPos = BntCogwheelPairing.partnerPos(level, pos);
        if (partnerPos != null && partnerPos.compareTo(pos) < 0
            && level.getBlockEntity(partnerPos) instanceof BntFlangedCogwheelBlockEntity) {
            return null;
        }
        Set<BlockPos> group = new LinkedHashSet<>();
        add(level, group, pos);
        return group;
    }

    private static void add(Level level, Set<BlockPos> group, BlockPos pos) {
        group.add(pos);
        BlockPos partnerPos = BntCogwheelPairing.partnerPos(level, pos);
        if (partnerPos != null && level.getBlockEntity(partnerPos) instanceof BntFlangedCogwheelBlockEntity) {
            group.add(partnerPos);
        }
    }

    private static boolean classified(Level level, Set<BlockPos> group) {
        boolean idle = idle(level, group);
        for (BlockPos pos : group) {
            if (!(level.getBlockEntity(pos) instanceof BntFlangedCogwheelBlockEntity member)) {
                continue;
            }
            if (idle) {
                if (member.transmissionInputs() != held(group, member)) {
                    return false;
                }
                continue;
            }
            if (member.transmissionInputs() >> HELD_SHIFT != 0) {
                return false;
            }
            for (Direction face : axleFaces(member)) {
                BlockPos next = pos.relative(face);
                KineticBlockEntity neighbour = turningNeighbour(level, group, member, next);
                boolean input = (member.transmissionInputs() & 1 << face.ordinal()) != 0;
                if (input ? neighbour == null : neighbour != null && reaches(level, neighbour, group)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean idle(Level level, Set<BlockPos> group) {
        for (BlockPos pos : group) {
            if (level.getBlockEntity(pos) instanceof BntFlangedCogwheelBlockEntity member && inputs(level, group, member) != 0) {
                return false;
            }
        }
        return true;
    }

    private static int held(Set<BlockPos> group, BntFlangedCogwheelBlockEntity member) {
        int held = 0;
        for (Direction face : axleFaces(member)) {
            if (!group.contains(member.getBlockPos().relative(face))) {
                held |= 1 << face.ordinal() + HELD_SHIFT;
            }
        }
        return held;
    }

    private static int inputs(Level level, Set<BlockPos> group, BntFlangedCogwheelBlockEntity member) {
        int inputs = 0;
        for (Direction face : axleFaces(member)) {
            if (turningNeighbour(level, group, member, member.getBlockPos().relative(face)) != null) {
                inputs |= 1 << face.ordinal();
            }
        }
        return inputs;
    }

    private static Direction[] axleFaces(BntFlangedCogwheelBlockEntity member) {
        BlockState state = member.getBlockState();
        if (!state.hasProperty(BlockStateProperties.AXIS)) {
            return NO_FACES;
        }
        return switch (state.getValue(BlockStateProperties.AXIS)) {
            case X -> X_FACES;
            case Y -> Y_FACES;
            case Z -> Z_FACES;
        };
    }

    @Nullable
    private static KineticBlockEntity turningNeighbour(Level level, Set<BlockPos> group, BntFlangedCogwheelBlockEntity member, BlockPos next) {
        return !group.contains(next)
            && level.getBlockEntity(next) instanceof KineticBlockEntity neighbour
            && neighbour.getTheoreticalSpeed() != 0.0F
            && connected(member, neighbour)
            ? neighbour
            : null;
    }

    private static boolean reaches(Level level, KineticBlockEntity start, Set<BlockPos> group) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<KineticBlockEntity> frontier = new ArrayDeque<>();
        seen.add(start.getBlockPos());
        frontier.add(start);
        int visited = 0;
        while (!frontier.isEmpty()) {
            KineticBlockEntity at = frontier.poll();
            if (at.isSource()) {
                return true;
            }
            if (++visited > REACH_LIMIT) {
                return false;
            }
            for (BlockPos nextPos : RotationPropagatorAccessor.bnt$potentialNeighbours(at)) {
                if (group.contains(nextPos) || !level.isLoaded(nextPos) || !seen.add(nextPos)) {
                    continue;
                }
                if (level.getBlockEntity(nextPos) instanceof KineticBlockEntity next
                    && (RotationPropagator.isConnected(at, next) || RotationPropagator.isConnected(next, at))) {
                    frontier.add(next);
                }
            }
        }
        return false;
    }

    private static void repair(Level level, Set<BlockPos> group, int signal) {
        Set<BlockPos> stopped = BntChainEngagement.detach(level, group);
        List<KineticBlockEntity> members = new ArrayList<>();
        for (BlockPos pos : group) {
            if (level.getBlockEntity(pos) instanceof KineticBlockEntity kinetic) {
                members.add(kinetic);
            }
        }
        List<BlockPos> outside = new ArrayList<>(stopped);
        outside.removeAll(group);
        ISOLATED.addAll(members);
        try {
            reattach(level, outside);
            int[] classes = new int[members.size()];
            boolean idle = signal != 0 && idle(level, group);
            for (int i = 0; i < members.size(); i++) {
                if (signal != 0 && members.get(i) instanceof BntFlangedCogwheelBlockEntity member) {
                    classes[i] = idle ? held(group, member) : inputs(level, group, member);
                }
            }
            for (int i = 0; i < members.size(); i++) {
                if (members.get(i) instanceof BntFlangedCogwheelBlockEntity member) {
                    member.applyTransmission(signal, classes[i]);
                }
            }
        } finally {
            ISOLATED.clear();
        }
        reattach(level, group);
        for (BlockPos pos : stopped) {
            if (level.getBlockEntity(pos) instanceof KineticBlockEntity kinetic) {
                kinetic.sendData();
            }
        }
    }

    private static void reattach(Level level, Iterable<BlockPos> positions) {
        for (BlockPos pos : positions) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof GeneratingKineticBlockEntity generator) {
                generator.reActivateSource = false;
                generator.updateGeneratedRotation();
            } else if (be instanceof KineticBlockEntity kinetic) {
                kinetic.attachKinetics();
            }
        }
    }
}
