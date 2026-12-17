package dev.qwxon.bitsntracks.mixin;

import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChainGeometryBuilder;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PathedCogwheelNode;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.RenderedChainPathNode;
import dev.qwxon.bitsntracks.access.BntRunShapeNode;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltDrape;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltLinks;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltSlack;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltTension;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainGeometry;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainMotion;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.createmod.catnip.data.Pair;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
    value = {CogwheelChainGeometryBuilder.class},
    remap = false
)
public class CogwheelChainGeometryBuilderMixin {
    @Unique
    private static final double BNT_RUN_END_MARGIN = 0.02;

    @Unique
    private static final double BNT_RESTING_REACH = 1.0 / 16.0;

    @Shadow
    private static List<RenderedChainPathNode> wrappedArcBetweenPoints(
        PathedCogwheelNode currentNode,
        Vec3 outPreviousPositionWorld,
        Vec3 inCurrentOffsetWorld,
        Vec3 outCurrentOffsetWorld,
        Vec3 inNextPositionWorld
    ) {
        throw new AssertionError();
    }

    @Inject(
        method = {"buildFullChainFromPathNodes"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private static void bnt$buildOwnChain(List<PathedCogwheelNode> pathNodes, CallbackInfoReturnable<List<RenderedChainPathNode>> cir) {
        if (BntChainGeometry.ownGeometry()) {
            cir.setReturnValue(bnt$buildFullChain(pathNodes));
        }
    }

    @Inject(
        method = {"getTangentPointOnCircle"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private static void bnt$ownTangent(PathedCogwheelNode previousNode, PathedCogwheelNode currentNode, boolean isIncoming,
                                       CallbackInfoReturnable<Vec3> cir) {
        if (BntChainGeometry.ownGeometry()) {
            cir.setReturnValue(bnt$tangentPointOnCircle(previousNode, currentNode, isIncoming));
        }
    }

    private static List<RenderedChainPathNode> bnt$buildFullChain(List<PathedCogwheelNode> pathNodes) {
        List<PathedCogwheelNode> nodes = BntChainGeometry.effectiveSequence(pathNodes);
        List<RenderedChainPathNode> resultNodes = new ArrayList<>();
        List<Pair<Vec3, Vec3>> offsetsAtNodes = new ArrayList<>();
        int n = nodes.size();
        if (n == 0) {
            return resultNodes;
        }

        for (int i = 0; i < n; i++) {
            offsetsAtNodes.add(CogwheelChainGeometryBuilder.calculateOffsets(
                nodes.get((n + i - 1) % n), nodes.get(i), nodes.get((i + 1) % n)));
        }

        int size = pathNodes.size();
        int[] listIndex = new int[n];
        boolean[] present = new boolean[size];
        boolean[] emitted = new boolean[size];
        for (int i = 0; i < n; i++) {
            listIndex[i] = -1;
            for (int node = 0; node < size; node++) {
                if (pathNodes.get(node).localPos().equals(nodes.get(i).localPos())) {
                    listIndex[i] = node;
                    present[node] = true;
                    break;
                }
            }
        }

        boolean[] grazed = BntChainGeometry.grazing(nodes);
        for (int i = 0; i < n; i++) {
            if (!grazed[i]) {
                continue;
            }
            Pair<Vec3, Vec3> offsets = offsetsAtNodes.get(i);
            offsetsAtNodes.set(i, Pair.of(offsets.getSecond(), offsets.getSecond()));
        }

        double[] slack = bnt$slackPerRun(nodes, offsetsAtNodes);
        double travelled = 0.0;
        int walked = 0;
        Vec3 previous = null;

        for (int i = 0; i < n; i++) {
            PathedCogwheelNode previousNode = nodes.get((n + i - 1) % n);
            PathedCogwheelNode currentNode = nodes.get(i);
            PathedCogwheelNode nextNode = nodes.get((i + 1) % n);
            Pair<Vec3, Vec3> previousOffsets = offsetsAtNodes.get((i - 1 + n) % n);
            Pair<Vec3, Vec3> currentOffsets = offsetsAtNodes.get(i);
            Pair<Vec3, Vec3> nextOffsets = offsetsAtNodes.get((i + 1) % n);
            resultNodes.add(new RenderedChainPathNode(
                currentNode.localPos(), currentOffsets.getFirst(), currentNode.rotationAxisVec()));
            Vec3 currentDisplacement = BntChainMotion.displacement(currentNode.pos());
            resultNodes.addAll(wrappedArcBetweenPoints(
                currentNode,
                previousOffsets.getSecond().add(BntChainMotion.liveCenter(previousNode)).subtract(currentDisplacement),
                currentOffsets.getFirst().add(currentNode.center()),
                currentOffsets.getSecond().add(currentNode.center()),
                nextOffsets.getFirst().add(BntChainMotion.liveCenter(nextNode)).subtract(currentDisplacement)
            ));
            resultNodes.add(new RenderedChainPathNode(
                currentNode.localPos(), currentOffsets.getSecond(), currentNode.rotationAxisVec()));
            Vec3 runStart = BntChainMotion.liveCenter(currentNode).add(currentOffsets.getSecond());
            Vec3 runEnd = BntChainMotion.liveCenter(nextNode).add(nextOffsets.getFirst());
            for (; walked < resultNodes.size(); walked++) {
                Vec3 point = resultNodes.get(walked).getPosition();
                if (previous != null) {
                    travelled += previous.distanceTo(point);
                }
                previous = point;
            }
            List<PathedCogwheelNode> skipped = new ArrayList<>();
            List<Double> skippedAt = new ArrayList<>();
            bnt$passThroughSkippedNodes(pathNodes, present, emitted, listIndex[i], listIndex[(i + 1) % n],
                runStart, runEnd, skipped, skippedAt);
            bnt$emitSag(resultNodes, pathNodes, currentNode, nextNode, runStart, runEnd, slack[i], travelled, skipped, skippedAt);
        }

        return resultNodes;
    }

    private static Vec3 bnt$tangentPointOnCircle(PathedCogwheelNode previousNode, PathedCogwheelNode currentNode, boolean isIncoming) {
        if (previousNode.rotationAxis() != currentNode.rotationAxis()) {
            Vec3 previousAxis = bnt$axisVector(previousNode);
            return previousAxis.scale(previousNode.localPos().subtract(currentNode.localPos()).get(previousNode.rotationAxis()));
        }

        Vec3 axis = bnt$axisVector(currentNode);
        Vec3 currentCenter = BntChainMotion.liveCenter(currentNode);
        Vec3 previousCenter = BntChainMotion.liveCenter(previousNode);
        Vec3 travel = isIncoming
            ? currentCenter.subtract(previousCenter)
            : previousCenter.subtract(currentCenter);
        travel = travel.subtract(axis.scale(axis.dot(travel)));

        double currentRadius = BntChainGeometry.trackRadius(currentNode);
        double signedCurrent = currentRadius * currentNode.side();
        double distance = travel.length();
        if (distance < 1.0E-9) {
            return axis.cross(travel).scale(signedCurrent);
        }

        Vec3 forward = travel.scale(1.0 / distance);
        Vec3 outward = axis.cross(forward);
        double signedOther = BntChainGeometry.trackRadius(previousNode) * previousNode.side();
        double delta = isIncoming ? signedCurrent - signedOther : signedOther - signedCurrent;
        double cosine = delta / distance;
        if (Math.abs(cosine) >= 1.0) {
            return outward.scale(signedCurrent);
        }

        double sine = Math.sqrt(1.0 - cosine * cosine);
        return forward.scale(-cosine).add(outward.scale(sine)).scale(signedCurrent);
    }

    private static void bnt$passThroughSkippedNodes(
        List<PathedCogwheelNode> pathNodes,
        boolean[] present,
        boolean[] emitted,
        int from,
        int to,
        Vec3 runStart,
        Vec3 runEnd,
        List<PathedCogwheelNode> skipped,
        List<Double> skippedAt
    ) {
        int size = pathNodes.size();
        if (from < 0 || to < 0) {
            return;
        }

        Vec3 along = runEnd.subtract(runStart);
        double lengthSquared = along.lengthSqr();
        double lower = 0.0;

        for (int step = 1; step < size; step++) {
            int candidate = (from + step) % size;
            if (candidate == to || present[candidate] || emitted[candidate]) {
                return;
            }

            emitted[candidate] = true;
            PathedCogwheelNode node = pathNodes.get(candidate);
            Vec3 center = BntChainMotion.liveCenter(node);
            double at = lengthSquared < 1.0E-12 ? 0.0 : along.dot(center.subtract(runStart)) / lengthSquared;
            at = Math.min(1.0, Math.max(lower, at));
            lower = at;
            skipped.add(node);
            skippedAt.add(at);
        }
    }

    private static int bnt$emitSkipped(
        List<RenderedChainPathNode> resultNodes, List<PathedCogwheelNode> skipped, List<Double> skippedAt, int emitted,
        double until, Vec3 seamRunStart, Vec3 seamAlong, double[] offsets, int probes
    ) {
        for (; emitted < skipped.size() && skippedAt.get(emitted) <= until; emitted++) {
            PathedCogwheelNode node = skipped.get(emitted);
            double at = skippedAt.get(emitted);
            Vec3 point = seamRunStart.add(seamAlong.scale(at)).add(0.0, bnt$lift(offsets, probes, at), 0.0);
            resultNodes.add(new RenderedChainPathNode(node.localPos(),
                point.subtract(BntChainMotion.liveCenter(node)).subtract(BntBeltDrape.seamOffset(node)), node.rotationAxisVec()));
        }
        return emitted;
    }

    private static double bnt$lift(double[] offsets, int probes, double at) {
        if (offsets == null) {
            return 0.0;
        }
        double sampled = at * probes;
        int lower = Mth.clamp((int)Math.floor(sampled), 0, probes);
        int upper = Math.min(lower + 1, probes);
        return Mth.lerp(sampled - lower, offsets[lower], offsets[upper]);
    }

    private static double[] bnt$slackPerRun(List<PathedCogwheelNode> nodes, List<Pair<Vec3, Vec3>> offsetsAtNodes) {
        int n = nodes.size();
        double[] runLengths = new double[n];
        for (int i = 0; i < n; i++) {
            int next = (i + 1) % n;
            Vec3 start = BntChainMotion.liveCenter(nodes.get(i)).add(offsetsAtNodes.get(i).getSecond());
            Vec3 end = BntChainMotion.liveCenter(nodes.get(next)).add(offsetsAtNodes.get(next).getFirst());
            runLengths[i] = start.distanceTo(end);
        }

        int links = BntBeltLinks.contextOrEstimate(nodes);
        float tension = BntBeltTension.contextTension();
        double surplus = BntBeltLinks.contextSurplus(links, tension, BntBeltLinks.liveTautLength(nodes));
        float speed = BntBeltSlack.contextSpeed();
        return BntBeltSlack.distribute(runLengths, surplus, BntBeltSlack.tightRun(nodes, speed), speed);
    }

    private static double[] bnt$restingOn(
        List<PathedCogwheelNode> pathNodes, PathedCogwheelNode owner, PathedCogwheelNode next, Vec3 runStart, Vec3 runEnd, double lean
    ) {
        Vec3 axis = bnt$axisVector(owner);
        Vec3 along = runEnd.subtract(runStart);
        along = along.subtract(axis.scale(axis.dot(along)));
        double lengthSquared = along.lengthSqr();
        if (lengthSquared < 1.0E-12) {
            return null;
        }
        double[] found = new double[pathNodes.size()];
        int count = 0;
        for (PathedCogwheelNode node : pathNodes) {
            if (node.localPos().equals(owner.localPos()) || node.localPos().equals(next.localPos())
                || node.rotationAxis() != owner.rotationAxis()) {
                continue;
            }
            Vec3 offset = BntChainMotion.liveCenter(node).subtract(runStart);
            offset = offset.subtract(axis.scale(axis.dot(offset)));
            double at = offset.dot(along) / lengthSquared;
            if (at <= BNT_RUN_END_MARGIN || at >= 1.0 - BNT_RUN_END_MARGIN) {
                continue;
            }
            Vec3 fromRun = offset.subtract(along.scale(at));
            if (fromRun.y * Math.signum(lean) >= 0.0 || fromRun.length() - BntChainGeometry.trackRadius(node) > BNT_RESTING_REACH) {
                continue;
            }
            found[count++] = at;
        }
        return count == 0 ? null : Arrays.copyOf(found, count);
    }

    private static void bnt$emitSag(
        List<RenderedChainPathNode> resultNodes, List<PathedCogwheelNode> pathNodes, PathedCogwheelNode owner, PathedCogwheelNode next,
        Vec3 runStart, Vec3 runEnd, double surplus, double travelled,
        List<PathedCogwheelNode> skipped, List<Double> skippedAt
    ) {
        Vec3 along = runEnd.subtract(runStart);
        Vec3 seamStart = BntBeltDrape.seamOffset(owner);
        Vec3 seamRunStart = runStart.add(seamStart);
        Vec3 seamAlong = along.add(BntBeltDrape.seamOffset(next)).subtract(seamStart);
        if (owner.localPos().equals(next.localPos()) || !BntBeltDrape.canShapeRuns()) {
            bnt$emitSkipped(resultNodes, skipped, skippedAt, 0, Double.MAX_VALUE, seamRunStart, seamAlong, null, 0);
            return;
        }

        double span = along.length();
        double sag = BntBeltTension.sagFromSurplus(span, surplus);
        int probes = BntBeltDrape.probeCount(Math.sqrt(owner.localPos().distSqr(next.localPos())));
        boolean underside = owner.rotationAxis() != Direction.Axis.Y
            && (runStart.y + runEnd.y) * 0.5 <= (BntChainMotion.liveCenter(owner).y + BntChainMotion.liveCenter(next).y) * 0.5;
        double lean = sag > 0.0 ? BntBeltDrape.lean(seamRunStart) : 1.0;
        double[] supports = sag > 0.0 ? bnt$restingOn(pathNodes, owner, next, runStart, runEnd, lean) : null;
        double[] offsets = BntBeltDrape.profile(seamRunStart, seamAlong, probes, sag, underside, true, supports, lean);
        int emitted = 0;

        Vec3 base = BntChainMotion.liveCenter(owner).add(seamStart);
        double pitch = BntBeltLinks.pitch();
        double reached = 0.0;
        for (int probe = 1; probe < probes; probe++) {
            double even = (double)probe / probes;
            double at = bnt$onLinkBoundary(travelled, span, even, pitch, reached);
            if (at <= reached) {
                continue;
            }
            reached = at;
            emitted = bnt$emitSkipped(resultNodes, skipped, skippedAt, emitted, at, seamRunStart, seamAlong, offsets, probes);

            Vec3 point = seamRunStart.add(seamAlong.scale(at)).add(0.0, bnt$lift(offsets, probes, at), 0.0);
            RenderedChainPathNode shapePoint = new RenderedChainPathNode(
                owner.localPos(), point.subtract(base), owner.rotationAxisVec());
            ((BntRunShapeNode)(Object)shapePoint).bnt$markRunShape();
            resultNodes.add(shapePoint);
        }
        bnt$emitSkipped(resultNodes, skipped, skippedAt, emitted, Double.MAX_VALUE, seamRunStart, seamAlong, offsets, probes);
    }

    private static double bnt$onLinkBoundary(double travelled, double span, double even, double pitch, double reached) {
        if (pitch <= 0.0 || span <= 1.0E-6) {
            return even;
        }
        double snapped = (Math.round((travelled + span * even) / pitch) * pitch - travelled) / span;
        return snapped > reached && snapped < 1.0 ? snapped : even;
    }

    private static Vec3 bnt$axisVector(PathedCogwheelNode node) {
        return Vec3.atLowerCornerOf(Direction.fromAxisAndDirection(node.rotationAxis(), AxisDirection.POSITIVE).getNormal());
    }
}
