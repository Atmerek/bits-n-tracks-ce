package dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain;

import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviour;
import com.kipti.bnb.content.kinetics.cogwheel_chain.block.IExclusiveCogwheelChainBlock;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.ICogwheelNode;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PathedCogwheelNode;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.BntDebug;
import dev.qwxon.bitsntracks.access.BntChainGeometryRefresh;
import dev.qwxon.bitsntracks.access.KineticBlockEntityPhysicsAccess;
import dev.qwxon.bitsntracks.content.BntCogwheelPairing;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlock;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import dev.qwxon.bitsntracks.content.CogwheelSize;
import dev.qwxon.bitsntracks.content.BntCogwheels;
import dev.qwxon.bitsntracks.content.suspension.BntSuspension;
import dev.qwxon.bitsntracks.mixin.accessor.RotationPropagatorAccessor;
import dev.qwxon.bitsntracks.physics.BntPonderPhysics;
import dev.qwxon.bitsntracks.physics.BntRadiusProvider;
import dev.qwxon.bitsntracks.physics.CogwheelSizeHelper;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class BntChainEngagement {
    private static final float DRIVE_TOLERANCE = 1.0E-3F;
    private static final int MAX_SOURCE_WALK = 256;
    private static final float ROUNDING_SPAN = 256.0F * 256.0F;
    private static final double DROP_STEP = 1.0 / 16.0;

    public static final long LATCH_DWELL_TICKS = 20L;
    public static final long ROUTE_DWELL_TICKS = 2L;

    private BntChainEngagement() {
    }

    public static Vec3 alignmentDisplacement(Level level, BlockPos worldPos) {
        if (level == null) {
            return Vec3.ZERO;
        }
        BlockEntity be = level.getBlockEntity(worldPos);
        if (!(be instanceof KineticBlockEntityPhysicsAccess access)) {
            return Vec3.ZERO;
        }

        Vec3 displacement = alignment(access);
        if (BntFlangedCogwheelBlock.physics(be.getBlockState())) {
            displacement = displacement.add(BntSuspension.displacement(be, groundDrop(level, be, access)));
        }
        return displacement;
    }

    private static double groundDrop(Level level, BlockEntity be, KineticBlockEntityPhysicsAccess access) {
        if (BntPonderPhysics.stage(level) != null) {
            return 0.0;
        }

        long now = level.getGameTime();
        boolean known = access.bnt$getGroundDropTick() != Long.MIN_VALUE;
        double previous = access.bnt$getGroundDrop();
        double steered = -BntSuspension.rideShift(be);
        if (known && access.bnt$getGroundDropTick() == now) {
            return previous + steered;
        }

        double raw = BntCogwheels.getVisualDrop(be, 1.0F) - steered;
        double drop = known && Math.abs(raw - previous) <= DROP_STEP ? previous : quantise(raw);
        access.bnt$setGroundDrop(now, drop);
        return drop + steered;
    }

    private static double quantise(double travel) {
        return Math.round(travel / DROP_STEP) * DROP_STEP;
    }

    public static Direction routeSide(Level level, BlockPos worldPos) {
        if (level == null || !(level.getBlockEntity(worldPos) instanceof KineticBlockEntityPhysicsAccess access)) {
            return null;
        }
        int ordinal = access.bnt$getTrackRouteSide();
        return ordinal < 0 || ordinal >= Direction.values().length ? null : Direction.values()[ordinal];
    }

    private static Vec3 alignment(KineticBlockEntityPhysicsAccess access) {
        return new Vec3(access.bnt$getAlignmentOffsetX(), access.bnt$getAlignmentOffsetY(), access.bnt$getAlignmentOffsetZ());
    }

    private static Function<BlockPos, Direction> neededRoutes(Level level, BlockPos controllerPos, List<PathedCogwheelNode> nodes) {
        Direction[] routes = new Direction[nodes.size()];
        for (int i = 0; i < routes.length; i++) {
            routes[i] = routeSide(level, controllerPos.offset(nodes.get(i).localPos()));
        }
        return BntChainGeometry.routeSource(nodes, neededRoutes(level, controllerPos, nodes, routes));
    }

    private static Direction[] neededRoutes(Level level, BlockPos controllerPos, List<PathedCogwheelNode> nodes, Direction[] routes) {
        if (Arrays.stream(routes).allMatch(Objects::isNull)) {
            return routes;
        }
        Function<BlockPos, Vec3> previous = BntChainMotion.swapDisplacementSource(
            localPos -> level.getBlockEntity(controllerPos.offset(localPos)) instanceof KineticBlockEntityPhysicsAccess access
                ? alignment(access)
                : Vec3.ZERO);
        try (BntRadiusProvider.Scope ignored = BntRadiusProvider.at(level, controllerPos)) {
            return BntChainGeometry.neededRoutes(nodes, routes);
        } finally {
            BntChainMotion.swapDisplacementSource(previous);
        }
    }

    public static double[] signature(Level level, BlockPos controllerPos, List<PathedCogwheelNode> nodes) {
        double[] signature = new double[nodes.size() * 5];
        for (int i = 0; i < nodes.size(); i++) {
            BlockPos worldPos = controllerPos.offset(nodes.get(i).localPos());
            BlockEntity be = level == null ? null : level.getBlockEntity(worldPos);
            if (be instanceof KineticBlockEntityPhysicsAccess access) {
                signature[i * 5] = access.bnt$getAlignmentOffsetX();
                signature[i * 5 + 1] = access.bnt$getAlignmentOffsetY();
                signature[i * 5 + 2] = access.bnt$getAlignmentOffsetZ();
                signature[i * 5 + 3] = access.bnt$getTrackRouteSide();
                signature[i * 5 + 4] = BntFlangedCogwheelBlock.physics(be.getBlockState()) ? 1.0 + BntSuspension.WIDE_BOGIE + access.bnt$getSuspensionSide() : 0.0;
            } else {
                signature[i * 5 + 3] = -1.0;
            }
        }
        return signature;
    }

    public static boolean stillHolds(Level level, BlockPos controllerPos, List<PathedCogwheelNode> nodes,
                                     BntChainGeometry.Layout layout) {
        Function<BlockPos, Vec3> previous = BntChainMotion.swapDisplacementSource(
            localPos -> alignmentDisplacement(level, controllerPos.offset(localPos)));
        Function<BlockPos, Direction> previousRoutes = BntChainMotion.swapRouteSource(neededRoutes(level, controllerPos, nodes));

        try (BntRadiusProvider.Scope ignored = BntRadiusProvider.at(level, controllerPos)) {
            return BntChainGeometry.stillHolds(nodes, layout);
        } finally {
            BntChainMotion.swapDisplacementSource(previous);
            BntChainMotion.swapRouteSource(previousRoutes);
        }
    }

    public static boolean tangled(Level level, BlockPos controllerPos, List<PathedCogwheelNode> nodes,
                                  BntChainGeometry.Layout layout) {
        Function<BlockPos, Vec3> previous = BntChainMotion.swapDisplacementSource(
            localPos -> alignmentDisplacement(level, controllerPos.offset(localPos)));

        try (BntRadiusProvider.Scope ignored = BntRadiusProvider.at(level, controllerPos)) {
            return BntChainGeometry.tangled(nodes, layout);
        } finally {
            BntChainMotion.swapDisplacementSource(previous);
        }
    }

    public static boolean misrouted(Level level, BlockPos controllerPos, List<PathedCogwheelNode> nodes,
                                    BntChainGeometry.Layout saved) {
        if (!BntChainGeometry.suspicious(saved)) {
            return false;
        }
        Function<BlockPos, Vec3> previous = BntChainMotion.swapDisplacementSource(
            localPos -> alignmentDisplacement(level, controllerPos.offset(localPos)));
        Function<BlockPos, Direction> previousRoutes = BntChainMotion.swapRouteSource(neededRoutes(level, controllerPos, nodes));

        try (BntRadiusProvider.Scope ignored = BntRadiusProvider.at(level, controllerPos)) {
            BntChainGeometry.Layout fresh = BntChainGeometry.resolve(nodes, null);
            boolean misrouted = BntChainGeometry.misrouted(nodes, saved, fresh);
            if (misrouted && BntDebug.BELTS.on()) {
                BntDebug.BELTS.log("{} chain {} threw out its saved belt {} for {}", BntDebug.side(level), controllerPos,
                    BntChainGeometry.describe(nodes, saved), BntChainGeometry.describe(nodes, fresh));
            }
            return misrouted;
        } finally {
            BntChainMotion.swapDisplacementSource(previous);
            BntChainMotion.swapRouteSource(previousRoutes);
        }
    }

    public static BntChainGeometry.Layout layout(Level level, BlockPos controllerPos, List<PathedCogwheelNode> nodes) {
        return layout(level, controllerPos, nodes, null);
    }

    public static BntChainGeometry.Layout layout(Level level, BlockPos controllerPos, List<PathedCogwheelNode> nodes,
                                                 BntChainGeometry.Layout held) {
        Function<BlockPos, Vec3> previous = BntChainMotion.swapDisplacementSource(
            localPos -> alignmentDisplacement(level, controllerPos.offset(localPos)));
        Function<BlockPos, Direction> previousRoutes = BntChainMotion.swapRouteSource(neededRoutes(level, controllerPos, nodes));

        try (BntRadiusProvider.Scope ignored = BntRadiusProvider.at(level, controllerPos)) {
            return BntChainGeometry.resolve(nodes, held);
        } finally {
            BntChainMotion.swapDisplacementSource(previous);
            BntChainMotion.swapRouteSource(previousRoutes);
        }
    }

    public enum Reach {
        OPEN,
        MET
    }

    public static List<Object> routeKey(Level level, BlockPos pos, Direction face) {
        BlockPos controllerPos = BntChains.controllerPos(level, pos);
        CogwheelChain chain = BntChains.chainAt(level, controllerPos);
        List<Object> key = new ArrayList<>();
        key.add(pos.immutable());
        key.add(face);
        if (controllerPos == null || chain == null) {
            return key;
        }
        BntChainGeometry.Layout held = chain instanceof BntChainGeometryRefresh refresh ? refresh.bnt$heldLayout() : null;
        if (held != null) {
            key.add(Arrays.toString(held.sequence()));
            key.add(Arrays.toString(held.sides()));
        }
        for (PathedCogwheelNode node : chain.getChainPathCogwheelNodes()) {
            BlockPos nodePos = controllerPos.offset(node.localPos());
            Vec3 displacement = alignmentDisplacement(level, nodePos).scale(1.0 / DROP_STEP);
            key.add(nodePos);
            key.add(node.side());
            key.add(level.getBlockState(nodePos));
            key.add(BlockPos.containing(Math.round(displacement.x), Math.round(displacement.y), Math.round(displacement.z)));
            key.add(level.getBlockEntity(nodePos) instanceof KineticBlockEntityPhysicsAccess access ? access.bnt$getTrackRouteSide() : -1);
        }
        return key;
    }

    @Nullable
    public static Reach reach(Level level, BlockPos pos, Direction face) {
        BlockPos controllerPos = BntChains.controllerPos(level, pos);
        CogwheelChain chain = BntChains.chainAt(level, controllerPos);
        if (controllerPos == null || chain == null) {
            return null;
        }
        List<PathedCogwheelNode> nodes = chain.getChainPathCogwheelNodes();
        Axis axis = BntChainGeometry.sharedAxis(nodes);
        int index = nodeIndex(nodes, pos.subtract(controllerPos));
        BlockPos partnerPos = index < 0 ? BntCogwheelPairing.partnerPos(level, pos) : null;
        if (partnerPos != null) {
            index = nodeIndex(nodes, partnerPos.subtract(controllerPos));
        }
        if (axis == null || index < 0 || face.getAxis() == axis) {
            return null;
        }

        BntChainGeometry.Layout held = chain instanceof BntChainGeometryRefresh refresh ? refresh.bnt$heldLayout() : null;
        if (held != null && held.sides().length != nodes.size()) {
            held = null;
        }
        BlockPos target = nodes.get(index).localPos();
        Direction[] routes = new Direction[nodes.size()];
        for (int i = 0; i < routes.length; i++) {
            BlockPos localPos = nodes.get(i).localPos();
            routes[i] = localPos.equals(target) ? face : routeSide(level, controllerPos.offset(localPos));
        }
        Direction[] needed = neededRoutes(level, controllerPos, nodes, routes);
        if (needed[index] == null) {
            return Reach.MET;
        }
        Function<BlockPos, Vec3> previous = BntChainMotion.swapDisplacementSource(
            localPos -> alignmentDisplacement(level, controllerPos.offset(localPos)));
        Function<BlockPos, Direction> previousRoutes = BntChainMotion.swapRouteSource(BntChainGeometry.routeSource(nodes, needed));
        try (BntRadiusProvider.Scope ignored = BntRadiusProvider.at(level, controllerPos)) {
            BntChainGeometry.Layout layout = BntChainGeometry.resolve(nodes, held);
            return BntChainGeometry.reaches(nodes, layout, index, face) && !BntChainGeometry.blocked(nodes, layout, held, index, face)
                ? Reach.OPEN
                : null;
        } finally {
            BntChainMotion.swapDisplacementSource(previous);
            BntChainMotion.swapRouteSource(previousRoutes);
        }
    }

    private static int nodeIndex(List<PathedCogwheelNode> nodes, BlockPos localPos) {
        for (int i = 0; i < nodes.size(); i++) {
            if (nodes.get(i).localPos().equals(localPos)) {
                return i;
            }
        }
        return -1;
    }

    public static boolean agreesWithSolver(Level level, BlockPos controllerPos, List<PathedCogwheelNode> nodes,
                                           BntChainGeometry.Layout layout) {
        BntChainGeometry.Layout solved = layout(level, controllerPos, nodes, layout);
        if (solved == null || solved.sides().length != layout.sides().length) {
            return true;
        }

        boolean[] kept = engagement(layout, nodes.size());
        boolean[] fresh = engagement(solved, nodes.size());
        for (int i = 0; i < kept.length; i++) {
            if (kept[i] && fresh[i] && layout.sides()[i] != solved.sides()[i]) {
                if (BntDebug.BELTS.on()) {
                    BntDebug.BELTS.log("{} chain {} dropped its saved belt {} for {}", BntDebug.side(level), controllerPos,
                        BntChainGeometry.describe(nodes, layout), BntChainGeometry.describe(nodes, solved));
                }
                return false;
            }
        }
        return true;
    }

    public static boolean[] engagement(BntChainGeometry.Layout layout, int count) {
        boolean[] engaged = new boolean[count];
        if (layout == null) {
            Arrays.fill(engaged, true);
            return engaged;
        }
        for (int index : layout.sequence()) {
            engaged[index] = true;
        }
        return engaged;
    }

    public static boolean[] engagement(Level level, BlockPos controllerPos, BntChainGeometry.Layout layout, List<? extends ICogwheelNode> nodes) {
        boolean[] engaged = engagement(layout, nodes.size());
        if (layout == null) {
            return engaged;
        }
        boolean[] riding;
        Function<BlockPos, Vec3> previous = BntChainMotion.swapDisplacementSource(
            localPos -> alignmentDisplacement(level, controllerPos.offset(localPos)));
        try (BntRadiusProvider.Scope ignored = BntRadiusProvider.at(level, controllerPos)) {
            riding = BntChainGeometry.riders(nodes, engaged);
        } finally {
            BntChainMotion.swapDisplacementSource(previous);
        }
        for (int i = 0; i < engaged.length; i++) {
            engaged[i] |= riding[i];
        }
        return engaged;
    }

    public static Map<BlockPos, Integer> snapshot(Level level, BlockPos pos) {
        BlockPos controllerPos = BntChains.controllerPos(level, pos);
        CogwheelChain chain = BntChains.chainAt(level, controllerPos);
        if (controllerPos == null || chain == null) {
            return Map.of();
        }

        List<PathedCogwheelNode> nodes = chain.getChainPathCogwheelNodes();
        BntChainGeometry.Layout layout = layout(level, controllerPos, nodes);
        boolean[] engaged = engagement(level, controllerPos, layout, nodes);
        int reference = 1;
        for (int i = 0; i < nodes.size(); i++) {
            if (engaged[i]) {
                reference = sideOf(layout, nodes, i);
                break;
            }
        }

        Map<BlockPos, Integer> result = new HashMap<>();
        for (int i = 0; i < nodes.size(); i++) {
            result.put(controllerPos.offset(nodes.get(i).localPos()),
                engaged[i] ? sideOf(layout, nodes, i) * reference : 0);
        }
        return result;
    }

    private static int sideOf(BntChainGeometry.Layout layout, List<PathedCogwheelNode> nodes, int index) {
        return layout == null ? nodes.get(index).side() : layout.sides()[index];
    }

    public static Boolean engagementAt(Level level, BlockPos pos) {
        Integer state = snapshot(level, pos).get(pos);
        return state == null ? null : state != 0;
    }

    public static void refresh(Level level, BlockPos pos, Map<BlockPos, Integer> before) {
        Map<BlockPos, Integer> after = snapshot(level, pos);
        if (after.equals(before)) {
            return;
        }

        rebuild(level, after.isEmpty() ? before.keySet() : after.keySet());
    }

    public static void rebuild(Level level, BlockPos pos) {
        Map<BlockPos, Integer> nodes = snapshot(level, pos);
        rebuild(level, nodes.isEmpty() ? Set.of(pos) : nodes.keySet());
    }

    public static void rebuild(Level level, BlockPos controllerPos, List<PathedCogwheelNode> nodes) {
        rebuild(level, positionsOf(controllerPos, nodes));
    }

    public static Set<BlockPos> positionsOf(BlockPos controllerPos, List<PathedCogwheelNode> nodes) {
        Set<BlockPos> positions = new HashSet<>();
        for (PathedCogwheelNode node : nodes) {
            positions.add(controllerPos.offset(node.localPos()));
        }
        return positions;
    }

    public static void parkDisengaged(Level level, BlockPos controllerPos, List<PathedCogwheelNode> nodes,
                                      boolean[] engaged) {
        Set<BlockPos> chain = null;
        for (int i = 0; i < nodes.size(); i++) {
            if (engaged[i]
                || !(level.getBlockEntity(controllerPos.offset(nodes.get(i).localPos())) instanceof KineticBlockEntity kinetic)
                || kinetic.getTheoreticalSpeed() == 0.0F
                || kinetic.source == null) {
                continue;
            }

            if (chain == null) {
                chain = positionsOf(controllerPos, nodes);
            }
            if (!chain.contains(kinetic.source)) {
                continue;
            }

            restore(level, detach(level, List.of(kinetic.getBlockPos())));
        }
    }

    public static boolean hasSeveredDrive(Level level, BlockPos controllerPos, List<PathedCogwheelNode> nodes,
                                          boolean[] engaged) {
        Map<BlockPos, Boolean> state = new HashMap<>();
        for (int i = 0; i < nodes.size(); i++) {
            state.put(controllerPos.offset(nodes.get(i).localPos()), engaged[i]);
        }

        for (int i = 0; i < nodes.size(); i++) {
            if (level.getBlockEntity(controllerPos.offset(nodes.get(i).localPos())) instanceof KineticBlockEntity kinetic
                && kinetic.getTheoreticalSpeed() != 0.0F
                && kinetic.source != null
                && Boolean.FALSE.equals(state.get(kinetic.source))) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasSelfDrive(Level level, BlockPos controllerPos, List<PathedCogwheelNode> nodes) {
        Set<BlockPos> chain = positionsOf(controllerPos, nodes);
        for (BlockPos start : chain) {
            if (!(level.getBlockEntity(start) instanceof KineticBlockEntity kinetic)
                || kinetic.getTheoreticalSpeed() == 0.0F
                || kinetic.source == null) {
                continue;
            }

            BlockPos at = kinetic.source;
            for (int step = 0; step <= chain.size() && at != null && chain.contains(at); step++) {
                at = level.getBlockEntity(at) instanceof KineticBlockEntity next ? next.source : null;
            }
            if (at != null && chain.contains(at)) {
                return true;
            }
        }
        return false;
    }

    public static boolean drivesTogether(Level level, BlockPos controllerPos, List<PathedCogwheelNode> nodes,
                                         boolean[] engaged, int[] sides) {
        if (sides == null || sides.length != nodes.size()) {
            return true;
        }

        boolean seen = false;
        float reference = 0.0F;
        for (int i = 0; i < nodes.size(); i++) {
            if (!engaged[i]) {
                continue;
            }
            PathedCogwheelNode node = nodes.get(i);
            if (!(level.getBlockEntity(controllerPos.offset(node.localPos())) instanceof KineticBlockEntity kinetic)) {
                continue;
            }

            float carried = kinetic.getTheoreticalSpeed()
                * (float)(sides[i] * CogwheelSizeHelper.getChainRadius(kinetic.getBlockState().getBlock(), node.isLarge()));
            if (!seen) {
                seen = true;
                reference = carried;
            } else if (Math.abs(carried - reference) > DRIVE_TOLERANCE) {
                return false;
            }
        }
        return true;
    }

    public static boolean beltFits(List<PathedCogwheelNode> nodes) {
        return BntBeltLinks.tautLength(nodes) > 0.0;
    }

    public static boolean layoutFits(List<PathedCogwheelNode> nodes, BntChainGeometry.Layout layout) {
        return layout == null
            || layout.sides().length != nodes.size()
            || beltFits(BntChainGeometry.applyLayout(nodes, layout));
    }

    public static boolean clearPhantomDrive(Level level, KineticBlockEntity start) {
        if (level == null || level.isClientSide || start.getTheoreticalSpeed() == 0.0F
            || start.source == null || !start.hasNetwork()) {
            return false;
        }

        KineticNetwork network = start.getOrCreateNetwork();
        if (network == null || !network.sources.isEmpty()) {
            return false;
        }

        Set<BlockPos> walked = new LinkedHashSet<>();
        walked.add(start.getBlockPos());
        BlockPos at = start.source;
        for (int step = 0; step < MAX_SOURCE_WALK; step++) {
            if (!walked.add(at)) {
                BntDebug.KINETICS.log("stopped a loop of cogwheels driving each other with nothing generating {}", walked);
                restore(level, detach(level, walked));
                return true;
            }
            if (!(level.getBlockEntity(at) instanceof KineticBlockEntity next)
                || next.isSource()
                || next.source == null) {
                return false;
            }
            at = next.source;
        }
        return false;
    }

    private static void rebuild(Level level, Set<BlockPos> nodes) {
        restore(level, detach(level, nodes));
    }

    public static Set<BlockPos> detach(Level level, Collection<BlockPos> nodes) {
        Set<BlockPos> stopped = new HashSet<>(nodes);
        ArrayDeque<BlockPos> frontier = new ArrayDeque<>(nodes);
        while (!frontier.isEmpty()) {
            BlockPos at = frontier.poll();
            if (!(loadedBlockEntity(level, at) instanceof KineticBlockEntity kinetic)) {
                continue;
            }
            for (BlockPos next : RotationPropagatorAccessor.bnt$potentialNeighbours(kinetic)) {
                if (!stopped.contains(next)
                    && loadedBlockEntity(level, next) instanceof KineticBlockEntity driven
                    && at.equals(driven.source)) {
                    stopped.add(next);
                    frontier.add(next);
                }
            }
        }

        for (BlockPos pos : stopped) {
            if (loadedBlockEntity(level, pos) instanceof KineticBlockEntity kinetic) {
                kinetic.removeSource();
                if (kinetic instanceof GeneratingKineticBlockEntity generator) {
                    generator.reActivateSource = true;
                }
            }
        }
        return stopped;
    }

    private static BlockEntity loadedBlockEntity(Level level, BlockPos pos) {
        return level.isLoaded(pos) ? level.getBlockEntity(pos) : null;
    }

    public static void restore(Level level, Collection<BlockPos> nodes) {
        for (BlockPos nodePos : nodes) {
            if (level.getBlockEntity(nodePos) instanceof KineticBlockEntity kinetic) {
                kinetic.updateSpeed = true;
                kinetic.setChanged();
                kinetic.sendData();
            }
        }
    }

    public static float settleConveyed(KineticBlockEntity from, KineticBlockEntity to, float conveyed) {
        float held = to.getTheoreticalSpeed();
        if (held == 0.0F || conveyed == held || Math.abs(conveyed - held) > Math.abs(held) / ROUNDING_SPAN) {
            return conveyed;
        }
        return roundsRatio(from) || roundsRatio(to) ? held : conveyed;
    }

    private static boolean roundsRatio(BlockEntity be) {
        CogwheelSize size = CogwheelSize.of(be.getBlockState().getBlock());
        return partOfChain(be) || size == CogwheelSize.MEDIUM || size == CogwheelSize.MEDIUM_LARGE
            || be instanceof BntFlangedCogwheelBlockEntity cogwheel && cogwheel.transmissionInputs() != 0;
    }

    static List<BlockPos> chainNetwork(KineticBlockEntity kinetic) {
        if (!kinetic.hasNetwork()) {
            return partOfChain(kinetic) ? List.of(kinetic.getBlockPos()) : null;
        }

        KineticNetwork network = kinetic.getOrCreateNetwork();
        List<BlockPos> members = new ArrayList<>();
        boolean chained = partOfChain(kinetic);
        members.add(kinetic.getBlockPos());
        for (KineticBlockEntity member : network.members.keySet()) {
            chained |= partOfChain(member);
            members.add(member.getBlockPos());
        }
        return chained ? members : null;
    }

    public static boolean partOfChain(BlockEntity be) {
        CogwheelChainBehaviour behaviour = BntChains.behaviour(be);
        return behaviour != null && behaviour.isPartOfChain();
    }

    public static boolean sharesChain(BlockEntity from, BlockEntity to) {
        BlockPos fromController = BntChains.controllerPos(from);
        return fromController != null && fromController.equals(BntChains.controllerPos(to));
    }

    public static boolean meshingWouldFightChain(BlockEntity from, BlockEntity to) {
        if (!isChainCogwheel(from) || !isChainCogwheel(to)) {
            return false;
        }
        return BntChains.controllerPos(from) != null || BntChains.controllerPos(to) != null;
    }

    public static boolean cutOffFromNeighbour(KineticBlockEntity from, KineticBlockEntity to) {
        if (!BntCogwheels.isOwnOrLegacyCogwheel(from.getBlockState().getBlock())
            && !BntCogwheels.isOwnOrLegacyCogwheel(to.getBlockState().getBlock())) {
            return false;
        }
        return !connectedByShaft(from, to);
    }

    private static boolean connectedByShaft(KineticBlockEntity from, KineticBlockEntity to) {
        BlockState stateFrom = from.getBlockState();
        BlockState stateTo = to.getBlockState();
        if (!(stateFrom.getBlock() instanceof IRotate defFrom) || !(stateTo.getBlock() instanceof IRotate defTo)) {
            return false;
        }

        BlockPos diff = to.getBlockPos().subtract(from.getBlockPos());
        Direction direction = Direction.getNearest(diff.getX(), diff.getY(), diff.getZ());
        if (diff.distManhattan(BlockPos.ZERO) != Math.abs(direction.getAxis().choose(diff.getX(), diff.getY(), diff.getZ()))) {
            return false;
        }
        return defFrom.hasShaftTowards(from.getLevel(), from.getBlockPos(), stateFrom, direction)
            && defTo.hasShaftTowards(to.getLevel(), to.getBlockPos(), stateTo, direction.getOpposite());
    }

    public static boolean sharesShaft(BlockEntity from, BlockEntity to) {
        BlockState stateFrom = from.getBlockState();
        BlockState stateTo = to.getBlockState();
        if (!stateFrom.hasProperty(BlockStateProperties.AXIS) || !stateTo.hasProperty(BlockStateProperties.AXIS)) {
            return false;
        }

        Axis axis = stateFrom.getValue(BlockStateProperties.AXIS);
        if (axis != stateTo.getValue(BlockStateProperties.AXIS)) {
            return false;
        }

        BlockPos diff = to.getBlockPos().subtract(from.getBlockPos());
        int alongAxis = axis.choose(diff.getX(), diff.getY(), diff.getZ());
        return alongAxis != 0 && diff.distManhattan(BlockPos.ZERO) == Math.abs(alongAxis);
    }

    private static boolean isChainCogwheel(BlockEntity be) {
        return be != null && be.getBlockState().getBlock() instanceof IExclusiveCogwheelChainBlock;
    }

    public static boolean isEngaged(CogwheelChainBehaviour behaviour) {
        if (behaviour == null || behaviour.getBlockEntity() == null) {
            return true;
        }

        Level level = behaviour.getLevel();
        BlockPos controllerPos = BntChains.controllerPos(behaviour);
        CogwheelChain chain = BntChains.chainOf(behaviour);
        if (level == null || controllerPos == null || !(chain instanceof BntChainGeometryRefresh engagement)) {
            return true;
        }
        return engagement.bnt$isNodeEngaged(
            level, controllerPos, behaviour.getBlockEntity().getBlockPos().subtract(controllerPos));
    }
}
