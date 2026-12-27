package dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain;

import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.ICogwheelNode;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PathedCogwheelNode;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PlacingCogwheelNode;
import dev.qwxon.bitsntracks.BntDebug;
import dev.qwxon.bitsntracks.content.CogwheelSize;
import dev.qwxon.bitsntracks.content.BntCogwheels;
import dev.qwxon.bitsntracks.physics.BntPhysicsTuning;
import dev.qwxon.bitsntracks.physics.BntRadiusProvider;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class BntChainGeometry {
    private static final double ORIENTATION_TOLERANCE = 1.0E-6;
    private static final double GRAZE_TOLERANCE = 1.0E-4;
    private static final double LOOPED_WRAP = Math.PI * 1.5;
    private static final double ROUTE_REACH = Math.cos(Math.PI / 4.0);
    private static final double STRAIGHT_BEND = Math.toRadians(2.0);
    private static final double REVERSE_WRAP = Math.PI;
    private static final int REWRAP_PASSES = 3;
    private static final int KNOWN_ROUTES = 256;
    private static final ThreadLocal<Boolean> OWN = ThreadLocal.withInitial(() -> false);
    private static final ThreadLocal<Map<RouteKey, Direction[]>> NEEDED_ROUTES = ThreadLocal.withInitial(
        () -> new LinkedHashMap<>(16, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<RouteKey, Direction[]> eldest) {
                return this.size() > KNOWN_ROUTES;
            }
        });

    private BntChainGeometry() {
    }

    public static boolean ownGeometry() {
        return OWN.get();
    }

    public static boolean beginOwn(boolean own) {
        boolean previous = OWN.get();
        OWN.set(own);
        return previous;
    }

    public static void endOwn(boolean previous) {
        if (previous) {
            OWN.set(true);
        } else {
            OWN.remove();
        }
    }

    public static boolean ownPositions(Level level, Iterable<BlockPos> positions) {
        if (level == null) {
            return false;
        }
        boolean any = false;
        for (BlockPos pos : positions) {
            if (!level.isLoaded(pos) || !BntCogwheels.isOwnCogwheel(level, pos)) {
                return false;
            }
            any = true;
        }
        return any;
    }

    public static boolean ownNodes(Level level, List<PlacingCogwheelNode> nodes) {
        return ownPositions(level, nodes.stream().map(PlacingCogwheelNode::pos)::iterator);
    }

    public static Axis sharedAxis(List<? extends ICogwheelNode> nodes) {
        if (nodes.isEmpty()) {
            return null;
        }
        Axis axis = nodes.get(0).rotationAxis();
        for (ICogwheelNode node : nodes) {
            if (node.rotationAxis() != axis) {
                return null;
            }
        }
        return axis;
    }

    public static double planarX(Vec3 center, Axis axis) {
        return switch (axis) {
            case X -> center.y;
            case Y -> center.z;
            case Z -> center.x;
        };
    }

    public static double planarY(Vec3 center, Axis axis) {
        return switch (axis) {
            case X -> center.z;
            case Y -> center.x;
            case Z -> center.y;
        };
    }

    public static double trackRadius(ICogwheelNode node) {
        double fallback = BntPhysicsTuning.trackRadius(CogwheelSize.ofNode(node.isLarge(), node.hasSmallCogwheelOffset()));
        double radius = BntRadiusProvider.getTrackRadius(node.pos(), fallback);
        return radius > 0.0 ? radius : fallback;
    }

    public static boolean[] contacts(List<? extends ICogwheelNode> nodes) {
        int count = nodes.size();
        boolean[] touched = new boolean[count];
        Axis axis = sharedAxis(nodes);
        if (axis == null || count <= 2) {
            Arrays.fill(touched, true);
            return touched;
        }
        double[] xs = new double[count];
        double[] ys = new double[count];
        double[] radii = new double[count];
        fill(nodes, axis, xs, ys, radii);
        return BntBeltSolver.contacts(xs, ys, radii);
    }

    public static boolean[] riders(List<? extends ICogwheelNode> nodes, boolean[] onPath) {
        int count = nodes.size();
        boolean[] riding = new boolean[count];
        Axis axis = sharedAxis(nodes);
        if (axis == null || onPath.length != count) {
            return riding;
        }
        double[] xs = new double[count];
        double[] ys = new double[count];
        double[] radii = new double[count];
        fillLive(nodes, axis, xs, ys, radii);
        for (int i = 0; i < count; i++) {
            if (onPath[i]) {
                continue;
            }
            for (int j = 0; j < count; j++) {
                if (onPath[j] && Math.hypot(xs[i] - xs[j], ys[i] - ys[j]) + radii[i] <= radii[j] + BntBeltSolver.CONTACT_REACH) {
                    riding[i] = true;
                    break;
                }
            }
        }
        return riding;
    }

    public static void fill(List<? extends ICogwheelNode> nodes, Axis axis, double[] xs, double[] ys, double[] radii) {
        for (int i = 0; i < nodes.size(); i++) {
            ICogwheelNode node = nodes.get(i);
            Vec3 center = node.center();
            xs[i] = planarX(center, axis);
            ys[i] = planarY(center, axis);
            radii[i] = trackRadius(node);
        }
    }

    public static void fillLive(List<? extends ICogwheelNode> nodes, Axis axis, double[] xs, double[] ys, double[] radii) {
        for (int i = 0; i < nodes.size(); i++) {
            ICogwheelNode node = nodes.get(i);
            Vec3 center = BntChainMotion.liveCenter(node);
            xs[i] = planarX(center, axis);
            ys[i] = planarY(center, axis);
            radii[i] = trackRadius(node);
        }
    }

    public static List<PathedCogwheelNode> effectiveSequence(List<PathedCogwheelNode> pathNodes) {
        Layout layout = BntChainMotion.layout();
        if (layout == null || layout.sides().length != pathNodes.size()) {
            layout = resolve(pathNodes);
        }
        if (layout == null) {
            return pathNodes;
        }
        return applyLayout(pathNodes, layout);
    }

    public static List<PathedCogwheelNode> applyLayout(List<PathedCogwheelNode> pathNodes, Layout layout) {
        List<PathedCogwheelNode> result = new ArrayList<>(layout.sequence().length);
        for (int index : layout.sequence()) {
            PathedCogwheelNode node = pathNodes.get(index);
            result.add(new PathedCogwheelNode(
                layout.sides()[index], node.isLarge(), node.rotationAxis(), node.localPos(), node.hasSmallCogwheelOffset()));
        }
        return result;
    }

    public static boolean[] grazing(List<PathedCogwheelNode> nodes) {
        int count = nodes.size();
        boolean[] grazed = new boolean[count];
        Axis axis = sharedAxis(nodes);
        if (axis == null || count < 3) {
            return grazed;
        }

        double[] xs = new double[count];
        double[] ys = new double[count];
        double[] radii = new double[count];
        fillLive(nodes, axis, xs, ys, radii);

        int[] sides = new int[count];
        int chirality = 0;
        for (int i = 0; i < count; i++) {
            sides[i] = nodes.get(i).side();
            chirality += sides[i];
        }
        chirality = chirality >= 0 ? 1 : -1;

        for (int i = 0; i < count; i++) {
            int previous = (i - 1 + count) % count;
            int next = (i + 1) % count;
            if (sides[i] != chirality || previous == next) {
                continue;
            }
            grazed[i] = BntBeltRoute.clearance(xs, ys, radii, sides, previous, next, i) < GRAZE_TOLERANCE;
        }
        return grazed;
    }

    public static Layout resolve(List<PathedCogwheelNode> pathNodes) {
        return resolve(pathNodes, null);
    }

    public static Layout resolve(List<PathedCogwheelNode> pathNodes, Layout previous) {
        int count = pathNodes.size();
        Axis axis = sharedAxis(pathNodes);
        if (axis == null || count < 2) {
            return null;
        }

        double[] xs = new double[count];
        double[] ys = new double[count];
        double[] radii = new double[count];
        fillLive(pathNodes, axis, xs, ys, radii);

        Layout settled = settled(xs, ys, radii, axis, pathNodes, previous);
        if (settled != null) {
            return settled;
        }

        if (previous != null && previous.sides().length == count && routes(pathNodes) == null
            && !BntBeltRoute.uniform(previous.sides(), previous.sequence())) {
            Layout fresh = solve(xs, ys, radii, axis, pathNodes, null, null);
            return fresh == null || chirality(fresh) == chirality(previous) ? fresh : reversed(fresh);
        }

        boolean[] held = previous == null || previous.sides().length != count ? null : new boolean[count];
        if (held != null) {
            int chirality = 0;
            for (int node : previous.sequence()) {
                if (node >= 0 && node < count) {
                    chirality += previous.sides()[node];
                }
            }
            for (int node : previous.sequence()) {
                if (node >= 0 && node < count
                    && (previous.sides()[node] * chirality >= 0 || BntChainMotion.routeSide(pathNodes.get(node).pos()) != null)) {
                    held[node] = true;
                }
            }
        }

        Layout layout = null;
        Layout kept = previous;
        for (int pass = 0; pass <= count; pass++) {
            layout = solve(xs, ys, radii, axis, pathNodes, held, kept);
            if (held == null || layout == null) {
                break;
            }
            boolean[] doubled = doubled(layout, kept, held);
            if (doubled != null) {
                kept = without(kept, doubled);
                for (int node = 0; node < count; node++) {
                    held[node] &= !doubled[node];
                }
            } else if (!shed(xs, ys, radii, layout, held)) {
                break;
            }
        }
        return previous == null || layout == null || previous.sides().length != count || chirality(layout) == chirality(previous)
            ? layout
            : reversed(layout);
    }

    private static int chirality(Layout layout) {
        int sum = 0;
        for (int node : layout.sequence()) {
            sum += layout.sides()[node];
        }
        return sum >= 0 ? 1 : -1;
    }

    private static Layout reversed(Layout layout) {
        int[] sequence = layout.sequence();
        int[] order = new int[sequence.length];
        for (int i = 0; i < sequence.length; i++) {
            order[i] = sequence[(sequence.length - i) % sequence.length];
        }
        int[] sides = new int[layout.sides().length];
        for (int i = 0; i < sides.length; i++) {
            sides[i] = -layout.sides()[i];
        }
        return new Layout(order, sides);
    }

    private static boolean[] doubled(Layout layout, Layout kept, boolean[] held) {
        int[] visits = new int[held.length];
        for (int node : layout.sequence()) {
            visits[node]++;
        }
        for (int node : kept.sequence()) {
            if (node >= 0 && node < held.length) {
                visits[node]--;
            }
        }
        boolean[] doubled = null;
        for (int node = 0; node < held.length; node++) {
            if (held[node] && visits[node] > 0) {
                if (doubled == null) {
                    doubled = new boolean[held.length];
                }
                doubled[node] = true;
            }
        }
        return doubled;
    }

    private static Layout without(Layout layout, boolean[] dropped) {
        return new Layout(Arrays.stream(layout.sequence()).filter(node -> node < 0 || node >= dropped.length || !dropped[node]).toArray(),
            layout.sides());
    }

    private static boolean shed(double[] xs, double[] ys, double[] radii, Layout layout, boolean[] held) {
        int[] sequence = layout.sequence();
        int[] sides = layout.sides();
        int length = sequence.length;
        boolean shed = false;
        for (int position = 0; position < length; position++) {
            int node = sequence[position];
            if (!held[node]) {
                continue;
            }

            int previous = sequence[(position - 1 + length) % length];
            int next = sequence[(position + 1) % length];
            if (previous == node || next == node || previous == next) {
                continue;
            }

            double[] incoming = BntBeltSolver.tangent(xs[previous], ys[previous], sides[previous] * radii[previous],
                xs[node], ys[node], sides[node] * radii[node]);
            double[] outgoing = BntBeltSolver.tangent(xs[node], ys[node], sides[node] * radii[node],
                xs[next], ys[next], sides[next] * radii[next]);
            if (incoming == null || outgoing == null) {
                continue;
            }
            if (BntBeltSolver.wrap(sides[node], incoming[3], incoming[4], outgoing[1], outgoing[2]) > REVERSE_WRAP) {
                held[node] = false;
                shed = true;
            }
        }
        return shed;
    }

    private static Layout solve(double[] xs, double[] ys, double[] radii, Axis axis,
                                List<PathedCogwheelNode> pathNodes, boolean[] held, Layout previous) {
        Layout layout = solveFree(xs, ys, radii, pathNodes, held, previous);
        Direction[] routes = routes(pathNodes);
        if (routes == null || layout == null) {
            return layout;
        }

        int[] pinned = new int[pathNodes.size()];
        for (int node = 0; node < routes.length; node++) {
            if (routes[node] == null) {
                continue;
            }
            Placement placement = place(xs, ys, radii, layout, node, planarDirection(routes[node], axis), pinned);
            if (placement != null) {
                layout = placement.layout();
                pinned[node] = placement.side();
            }
        }
        return layout;
    }

    private static Layout solveFree(double[] xs, double[] ys, double[] radii,
                                    List<PathedCogwheelNode> pathNodes, boolean[] held, Layout previous) {
        int count = pathNodes.size();
        boolean[] requested = null;
        if (held != null) {
            requested = new boolean[count];
            for (int i = 0; i < count; i++) {
                requested[i] = held[i];
            }
        }

        boolean[] free = BntBeltSolver.contacts(xs, ys, radii, requested);
        int[] reference = new int[count];
        for (int i = 0; i < count; i++) {
            reference[i] = previous != null && previous.sides().length == count ? previous.sides()[i] : pathNodes.get(i).side();
        }
        int[] sides = BntBeltSolver.sides(xs, ys, radii, free);
        if (sides == null) {
            int chirality = 0;
            for (int side : reference) {
                chirality += side;
            }
            sides = new int[count];
            Arrays.fill(sides, chirality >= 0 ? 1 : -1);
        } else {
            sides = orient(xs, ys, radii, sides, reference, free);
        }

        int[] order = previous == null ? null : previous.sequence();
        int[] sequence = BntBeltSolver.sequenceOf(xs, ys, radii, sides, free, order);
        for (int pass = 0; pass < REWRAP_PASSES; pass++) {
            int[] rewrapped = rewrap(xs, ys, radii, sides, sequence, null, free, order);
            if (rewrapped == null) {
                break;
            }
            sequence = rewrapped;
        }
        return new Layout(sequence, sides);
    }

    private static Placement place(double[] xs, double[] ys, double[] radii, Layout layout, int node, double[] target, int[] pinned) {
        if (score(xs, ys, radii, layout, node, target) >= ROUTE_REACH
            && !BntBeltSolver.tangled(xs, ys, radii, layout.sides(), layout.sequence())) {
            return new Placement(layout, layout.sides()[node], ROUTE_REACH);
        }
        int[] rest = Arrays.stream(layout.sequence()).filter(other -> other != node).toArray();
        if (rest.length < 2) {
            return null;
        }
        boolean[] force = new boolean[xs.length];
        for (int other : rest) {
            force[other] = true;
        }
        force[node] = true;
        boolean[] touched = BntBeltSolver.contacts(xs, ys, radii, force);

        Placement best = null;
        double bestLength = Double.MAX_VALUE;
        int bestChanged = Integer.MAX_VALUE;
        for (int at = 0; at < rest.length; at++) {
            int[] order = new int[rest.length + 1];
            System.arraycopy(rest, 0, order, 0, at + 1);
            order[at + 1] = node;
            System.arraycopy(rest, at + 1, order, at + 2, rest.length - at - 1);
            for (int side = 1; side >= -1; side -= 2) {
                for (int keep = 1; keep >= -1; keep--) {
                    int[] pins = keptSides(layout, rest, pinned, keep);
                    if (pins == null) {
                        continue;
                    }
                    pins[node] = side;
                    Layout candidate = arrange(xs, ys, radii, order, pins, touched);
                    if (candidate == null) {
                        continue;
                    }
                    double score = score(xs, ys, radii, candidate, node, target);
                    if (score < Math.max(ROUTE_REACH, best == null ? ROUTE_REACH : best.score()) - ORIENTATION_TOLERANCE
                        || BntBeltSolver.tangled(xs, ys, radii, candidate.sides(), candidate.sequence())) {
                        continue;
                    }
                    double length = length(xs, ys, radii, candidate);
                    int changed = changedSides(layout, candidate, node);
                    boolean tie = best != null && Math.abs(score - best.score()) <= ORIENTATION_TOLERANCE;
                    if (best == null || score > best.score() + ORIENTATION_TOLERANCE
                        || tie && (changed < bestChanged || changed == bestChanged && length < bestLength)) {
                        best = new Placement(candidate, candidate.sides()[node], score);
                        bestLength = length;
                        bestChanged = changed;
                    }
                }
            }
        }
        return best != null && best.score() >= ROUTE_REACH ? best : null;
    }

    private static int changedSides(Layout layout, Layout candidate, int node) {
        int changed = 0;
        for (int other : candidate.sequence()) {
            if (other != node && candidate.sides()[other] != layout.sides()[other]) {
                changed++;
            }
        }
        return changed;
    }

    private static int[] keptSides(Layout layout, int[] rest, int[] pinned, int keep) {
        int[] pins = pinned.clone();
        if (keep == 0) {
            return pins;
        }
        for (int other : rest) {
            int side = layout.sides()[other] * keep;
            if (pins[other] != 0 && pins[other] != side) {
                return null;
            }
            pins[other] = side;
        }
        return pins;
    }

    private static Layout arrange(double[] xs, double[] ys, double[] radii, int[] order, int[] pinned, boolean[] touched) {
        int length = order.length;
        double[] px = new double[length];
        double[] py = new double[length];
        double[] pr = new double[length];
        int[] pp = new int[length];
        for (int i = 0; i < length; i++) {
            px[i] = xs[order[i]];
            py[i] = ys[order[i]];
            pr[i] = radii[order[i]];
            pp[i] = pinned[order[i]];
        }
        int[] solved = BntBeltSolver.sidesInOrder(px, py, pr, pp);
        if (solved == null) {
            return null;
        }
        int chirality = 0;
        for (int side : solved) {
            chirality += side;
        }
        int[] sides = new int[xs.length];
        Arrays.fill(sides, chirality >= 0 ? 1 : -1);
        for (int i = 0; i < length; i++) {
            if (pp[i] != 0 && solved[i] != pp[i]) {
                return null;
            }
            sides[order[i]] = solved[i];
        }

        int[] sequence = BntBeltSolver.sequenceOf(xs, ys, radii, sides, touched, order);
        if (Arrays.equals(sequence, order)) {
            return new Layout(sequence, sides);
        }
        for (int pass = 0; pass < REWRAP_PASSES; pass++) {
            int[] rewrapped = rewrap(xs, ys, radii, sides, sequence, pinned, touched, order);
            if (rewrapped == null) {
                break;
            }
            sequence = rewrapped;
        }
        return new Layout(sequence, sides);
    }

    private static double score(double[] xs, double[] ys, double[] radii, Layout layout, int node, double[] target) {
        double[] face = wrappedFace(xs, ys, radii, layout.sides(), layout.sequence(), node);
        return face == null ? Double.NEGATIVE_INFINITY : face[0] * target[0] + face[1] * target[1];
    }

    private static double[] wrappedFace(double[] xs, double[] ys, double[] radii, int[] sides, int[] sequence, int node) {
        int length = sequence.length;
        int position = -1;
        for (int i = 0; i < length; i++) {
            if (sequence[i] == node) {
                position = i;
                break;
            }
        }
        if (position < 0 || length < 2) {
            return null;
        }

        int previous = sequence[(position - 1 + length) % length];
        int next = sequence[(position + 1) % length];
        double[] incoming = BntBeltSolver.tangent(xs[previous], ys[previous], sides[previous] * radii[previous],
            xs[node], ys[node], sides[node] * radii[node]);
        double[] outgoing = BntBeltSolver.tangent(xs[node], ys[node], sides[node] * radii[node],
            xs[next], ys[next], sides[next] * radii[next]);
        if (incoming == null || outgoing == null) {
            return null;
        }

        double bend = BntBeltSolver.sweep(sides[node], incoming[3], incoming[4], outgoing[1], outgoing[2]);
        if (bend > Math.PI) {
            bend -= Math.PI * 2.0;
        }
        if (bend < -STRAIGHT_BEND || bend > LOOPED_WRAP) {
            return null;
        }
        double middle = Math.atan2(incoming[4], incoming[3]) - sides[node] * Math.max(bend, 0.0) * 0.5;
        return new double[]{Math.cos(middle), Math.sin(middle)};
    }

    private static double length(double[] xs, double[] ys, double[] radii, Layout layout) {
        int[] sequence = layout.sequence();
        double[] px = new double[sequence.length];
        double[] py = new double[sequence.length];
        double[] pr = new double[sequence.length];
        int[] ps = new int[sequence.length];
        for (int i = 0; i < sequence.length; i++) {
            px[i] = xs[sequence[i]];
            py[i] = ys[sequence[i]];
            pr[i] = radii[sequence[i]];
            ps[i] = layout.sides()[sequence[i]];
        }
        return BntBeltSolver.tautLength(px, py, pr, ps);
    }

    public static boolean reaches(List<PathedCogwheelNode> pathNodes, Layout layout, int node, Direction route) {
        int count = pathNodes.size();
        Axis axis = sharedAxis(pathNodes);
        if (layout == null || axis == null || node < 0 || node >= count || layout.sides().length != count) {
            return false;
        }
        double[] xs = new double[count];
        double[] ys = new double[count];
        double[] radii = new double[count];
        fillLive(pathNodes, axis, xs, ys, radii);
        return score(xs, ys, radii, layout, node, planarDirection(route, axis)) >= ROUTE_REACH
            && !BntBeltSolver.tangled(xs, ys, radii, layout.sides(), layout.sequence());
    }

    public static boolean blocked(List<PathedCogwheelNode> pathNodes, Layout layout, int node, Direction route) {
        int count = pathNodes.size();
        Axis axis = sharedAxis(pathNodes);
        int balance = Arrays.stream(layout.sequence()).map(at -> layout.sides()[at]).sum();
        if (axis == null || layout.sides()[node] * balance >= 0) {
            return false;
        }
        double[] xs = new double[count];
        double[] ys = new double[count];
        double[] radii = new double[count];
        fillLive(pathNodes, axis, xs, ys, radii);
        double[] face = planarDirection(route, axis);
        for (int other = 0; other < count; other++) {
            double dx = xs[other] - xs[node];
            double dy = ys[other] - ys[node];
            if (other != node && layout.sides()[other] * balance > 0 && dx * face[0] + dy * face[1] < 0.0
                && Math.abs(dx * face[1] - dy * face[0]) < radii[other]) {
                return true;
            }
        }
        return false;
    }

    private record Placement(Layout layout, int side, double score) {
    }

    private static int[] rewrap(double[] xs, double[] ys, double[] radii, int[] sides, int[] sequence,
                                int[] pinned, boolean[] touched, int[] order) {
        int length = sequence.length;
        if (length < 3) {
            return null;
        }

        double[] px = new double[length];
        double[] py = new double[length];
        double[] pr = new double[length];
        int[] pp = new int[length];
        boolean[] seen = new boolean[sides.length];
        for (int i = 0; i < length; i++) {
            int node = sequence[i];
            if (seen[node]) {
                return null;
            }
            seen[node] = true;
            px[i] = xs[node];
            py[i] = ys[node];
            pr[i] = radii[node];
            pp[i] = pinned == null ? 0 : pinned[node];
        }

        int[] solved = BntBeltSolver.sidesInOrder(px, py, pr, pp);
        if (solved == null) {
            return null;
        }

        boolean changed = false;
        for (int i = 0; i < length; i++) {
            if (sides[sequence[i]] != solved[i]) {
                sides[sequence[i]] = solved[i];
                changed = true;
            }
        }
        return changed ? BntBeltSolver.sequenceOf(xs, ys, radii, sides, touched, order) : null;
    }


    public static boolean stillHolds(List<PathedCogwheelNode> pathNodes, Layout layout) {
        int count = pathNodes.size();
        if (layout == null || layout.sides().length != count || layout.sequence().length < 2) {
            return false;
        }
        Axis axis = sharedAxis(pathNodes);
        if (axis == null || count < 2) {
            return false;
        }

        double[] xs = new double[count];
        double[] ys = new double[count];
        double[] radii = new double[count];
        fillLive(pathNodes, axis, xs, ys, radii);

        double[] up = planarUp(axis);
        BntBeltRoute.Break broken = BntBeltRoute.broken(xs, ys, radii, layout.sides(), layout.sequence(),
            up[0], up[1], routes(pathNodes) != null);
        if (broken == null) {
            return true;
        }
        if (BntDebug.BELTS.on()) {
            BntDebug.BELTS.log("belt no longer holds: {} {} between {} and {}, by {}",
                pathNodes.get(broken.node()).localPos().toShortString(), broken.reason(),
                pathNodes.get(broken.from()).localPos().toShortString(), pathNodes.get(broken.to()).localPos().toShortString(),
                String.format("%.3f", broken.amount()));
        }
        return false;
    }

    private static Layout settled(double[] xs, double[] ys, double[] radii, Axis axis,
                                  List<PathedCogwheelNode> pathNodes, Layout previous) {
        int count = xs.length;
        if (axis == Axis.Y || previous == null || previous.sides().length != count || previous.sequence().length < 2
            || routes(pathNodes) != null) {
            return null;
        }
        for (int node : previous.sequence()) {
            if (node < 0 || node >= count) {
                return null;
            }
        }
        if (!BntBeltRoute.uniform(previous.sides(), previous.sequence())) {
            return null;
        }

        boolean[] kept = new boolean[count];
        for (int node : previous.sequence()) {
            kept[node] = true;
        }
        double[] up = planarUp(axis);
        int side = previous.sides()[previous.sequence()[0]];
        boolean[] under = BntBeltRoute.undersides(xs, ys, radii, previous.sides(), previous.sequence(), up[0], up[1]);
        int[] sequence = BntBeltRoute.settle(xs, ys, radii, side, under, kept, up[0], up[1]);
        if (sequence == null) {
            return null;
        }
        int[] sides = new int[count];
        Arrays.fill(sides, side);
        return new Layout(sequence, sides);
    }

    private static double[] planarUp(Axis axis) {
        return planarDirection(Direction.UP, axis);
    }

    public static boolean tangled(List<PathedCogwheelNode> pathNodes, Layout layout) {
        int count = pathNodes.size();
        Axis axis = sharedAxis(pathNodes);
        if (layout == null || axis == null || layout.sides().length != count || layout.sequence().length < 3) {
            return false;
        }

        double[] xs = new double[count];
        double[] ys = new double[count];
        double[] radii = new double[count];
        fillLive(pathNodes, axis, xs, ys, radii);
        return BntBeltSolver.tangled(xs, ys, radii, layout.sides(), layout.sequence());
    }

    static Direction[] neededRoutes(List<PathedCogwheelNode> pathNodes, Direction[] routes) {
        int count = pathNodes.size();
        Axis axis = sharedAxis(pathNodes);
        if (axis == null || count < 2) {
            return routes;
        }
        double[] xs = new double[count];
        double[] ys = new double[count];
        double[] radii = new double[count];
        fillLive(pathNodes, axis, xs, ys, radii);

        double[] values = new double[count * 4 + 1];
        values[count * 4] = axis.ordinal();
        for (int i = 0; i < count; i++) {
            values[i * 4] = xs[i];
            values[i * 4 + 1] = ys[i];
            values[i * 4 + 2] = radii[i];
            values[i * 4 + 3] = routes[i] == null ? -1.0 : routes[i].ordinal();
        }
        RouteKey key = new RouteKey(values);
        Map<RouteKey, Direction[]> known = NEEDED_ROUTES.get();
        Direction[] needed = known.get(key);
        if (needed == null) {
            needed = solveNeededRoutes(pathNodes, routes);
            known.put(key, needed);
        }
        return needed;
    }

    private static Direction[] solveNeededRoutes(List<PathedCogwheelNode> pathNodes, Direction[] routes) {
        int count = routes.length;
        Direction[] needed = new Direction[count];
        Layout automatic = resolveWith(pathNodes, needed);
        boolean dropped = false;
        for (int i = 0; i < count; i++) {
            if (routes[i] != null) {
                if (reaches(pathNodes, automatic, i, routes[i])) {
                    dropped = true;
                } else {
                    needed[i] = routes[i];
                }
            }
        }
        if (!dropped) {
            return routes;
        }

        Layout layout = resolveWith(pathNodes, needed);
        for (int i = 0; i < count; i++) {
            if (routes[i] != null && needed[i] == null && !reaches(pathNodes, layout, i, routes[i])) {
                return routes;
            }
        }
        return needed;
    }

    private static Layout resolveWith(List<PathedCogwheelNode> pathNodes, Direction[] routes) {
        Function<BlockPos, Direction> previous = BntChainMotion.swapRouteSource(routeSource(pathNodes, routes));
        try {
            return resolve(pathNodes, null);
        } finally {
            BntChainMotion.swapRouteSource(previous);
        }
    }

    static Function<BlockPos, Direction> routeSource(List<PathedCogwheelNode> pathNodes, Direction[] routes) {
        return localPos -> {
            for (int i = 0; i < routes.length; i++) {
                if (routes[i] != null && pathNodes.get(i).pos().equals(localPos)) {
                    return routes[i];
                }
            }
            return null;
        };
    }

    private record RouteKey(double[] values) {
        @Override
        public boolean equals(Object other) {
            return other instanceof RouteKey key && Arrays.equals(this.values, key.values);
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(this.values);
        }
    }

    static boolean suspicious(Layout layout) {
        boolean[] seen = new boolean[layout.sides().length];
        for (int node : layout.sequence()) {
            if (seen[node] || layout.sides()[node] != layout.sides()[layout.sequence()[0]]) {
                return true;
            }
            seen[node] = true;
        }
        return false;
    }

    static boolean misrouted(List<PathedCogwheelNode> pathNodes, Layout saved, Layout fresh) {
        int count = pathNodes.size();
        if (fresh == null || fresh.sides().length != count || saved.sides().length != count) {
            return false;
        }

        if (routes(pathNodes) == null && !suspicious(fresh)) {
            return suspicious(saved);
        }

        int[] savedVisits = new int[count];
        int[] freshVisits = new int[count];
        for (int node : saved.sequence()) {
            savedVisits[node]++;
        }
        for (int node : fresh.sequence()) {
            freshVisits[node]++;
        }
        int turn = chirality(saved) * chirality(fresh);
        boolean wrong = false;
        for (int node = 0; node < count; node++) {
            Direction route = BntChainMotion.routeSide(pathNodes.get(node).pos());
            boolean held = route != null && reaches(pathNodes, saved, node, route);
            boolean met = route != null && reaches(pathNodes, fresh, node, route);
            if (held && !met) {
                return false;
            }
            wrong |= savedVisits[node] > Math.max(1, freshVisits[node])
                || met && !held && savedVisits[node] > 0 && saved.sides()[node] != fresh.sides()[node] * turn;
        }
        return wrong;
    }

    private static double[] planarDirection(Direction route, Axis axis) {
        Vec3 normal = Vec3.atLowerCornerOf(route.getNormal());
        return new double[]{planarX(normal, axis), planarY(normal, axis)};
    }

    private static Direction[] routes(List<PathedCogwheelNode> pathNodes) {
        Direction[] routes = null;
        for (int i = 0; i < pathNodes.size(); i++) {
            Direction route = BntChainMotion.routeSide(pathNodes.get(i).pos());
            if (route == null) {
                continue;
            }
            if (routes == null) {
                routes = new Direction[pathNodes.size()];
            }
            routes[i] = route;
        }
        return routes;
    }

    private static int[] orient(double[] xs, double[] ys, double[] radii, int[] sides,
                                int[] reference, boolean[] touched) {
        int agreements = 0;
        for (int i = 0; i < sides.length; i++) {
            if (sides[i] == reference[i]) {
                agreements++;
            }
        }
        if (agreements * 2 >= sides.length) {
            return sides;
        }

        int[] mirrored = new int[sides.length];
        for (int i = 0; i < sides.length; i++) {
            mirrored[i] = -sides[i];
        }

        int[] order = ordering(xs, ys, radii, touched);
        if (order.length < 2) {
            return sides;
        }

        double[] cx = new double[order.length];
        double[] cy = new double[order.length];
        double[] cr = new double[order.length];
        int[] held = new int[order.length];
        int[] flipped = new int[order.length];
        for (int i = 0; i < order.length; i++) {
            cx[i] = xs[order[i]];
            cy[i] = ys[order[i]];
            cr[i] = radii[order[i]];
            held[i] = sides[order[i]];
            flipped[i] = mirrored[order[i]];
        }

        int heldClips = BntBeltSolver.clipping(cx, cy, cr, held);
        int flippedClips = BntBeltSolver.clipping(cx, cy, cr, flipped);
        if (flippedClips != heldClips) {
            return flippedClips < heldClips ? mirrored : sides;
        }

        double[] solved = BntBeltSolver.evaluate(cx, cy, cr, held);
        double[] candidate = BntBeltSolver.evaluate(cx, cy, cr, flipped);
        if (solved == null || candidate == null || candidate[0] > solved[0]) {
            return sides;
        }
        return candidate[0] == solved[0] && candidate[2] > solved[2] + ORIENTATION_TOLERANCE ? sides : mirrored;
    }

    private static int[] ordering(double[] xs, double[] ys, double[] radii, boolean[] touched) {
        int[] order = BntBeltSolver.hullOrder(xs, ys, radii, touched);
        if (order != null) {
            return order;
        }

        int size = 0;
        for (boolean contact : touched) {
            if (contact) {
                size++;
            }
        }
        order = new int[size];
        int found = 0;
        for (int i = 0; i < touched.length; i++) {
            if (touched[i]) {
                order[found++] = i;
            }
        }
        return order;
    }

    public static String describe(List<PathedCogwheelNode> nodes, BntChainGeometry.Layout layout) {
        if (layout == null) {
            return "none";
        }
        StringBuilder line = new StringBuilder("belt");
        boolean[] onBelt = new boolean[nodes.size()];
        for (int index : layout.sequence()) {
            if (index < 0 || index >= nodes.size()) {
                continue;
            }
            onBelt[index] = true;
            line.append(' ').append(nodes.get(index).localPos().toShortString()).append(layout.sides()[index] > 0 ? '+' : '-');
        }
        StringBuilder off = new StringBuilder();
        for (int i = 0; i < nodes.size(); i++) {
            if (!onBelt[i]) {
                off.append(' ').append(nodes.get(i).localPos().toShortString());
            }
        }
        return off.isEmpty() ? line.toString() : line.append(" | off").append(off).toString();
    }

    public record Layout(int[] sequence, int[] sides) {
    }
}
