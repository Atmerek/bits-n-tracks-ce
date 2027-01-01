package dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

public final class BntBeltSolver {
    private static final double TAU = Math.PI * 2.0;
    static final double CONTACT_REACH = 1.0 / 32.0;
    static final double COVER_TOLERANCE = 1.0E-3;
    private static final double TANGENT_TOLERANCE = 1.0E-6;
    private static final int MAX_CANDIDATES = 48;
    private static final int LONG_BELT = 40;
    private static final int MOST_VISITS = 2;
    private static final double CLIP_TOLERANCE = 1.0E-4;
    private static final double GRAZE_TURN = Math.PI / 6.0;
    private static final double PHANTOM_ARC = Math.PI * 1.5;
    private static final double LENGTH_TOLERANCE = 1.0E-6;
    private static final double APART_TOLERANCE = 1.0E-6;

    private BntBeltSolver() {
    }

    public static boolean[] contacts(double[] xs, double[] ys, double[] radii) {
        return contacts(xs, ys, radii, null);
    }

    public static boolean[] contacts(double[] xs, double[] ys, double[] radii, boolean[] force) {
        return contacts(xs, ys, radii, force, outermost(xs, ys, radii));
    }

    static boolean[] outermost(double[] xs, double[] ys, double[] radii) {
        int count = xs.length;
        boolean[] touched = new boolean[count];
        if (count <= 2) {
            Arrays.fill(touched, true);
            return touched;
        }

        List<double[]> directions = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            for (int j = 0; j < count; j++) {
                if (i == j) {
                    continue;
                }
                for (int side = 1; side >= -1; side -= 2) {
                    double[] run = tangent(xs[i], ys[i], side * radii[i], xs[j], ys[j], side * radii[j]);
                    if (run != null) {
                        directions.add(new double[]{side * run[1] / radii[i], side * run[2] / radii[i]});
                    }
                }
            }
        }

        for (double[] direction : directions) {
            double best = Double.NEGATIVE_INFINITY;
            for (int i = 0; i < count; i++) {
                best = Math.max(best, xs[i] * direction[0] + ys[i] * direction[1] + radii[i]);
            }
            for (int i = 0; i < count; i++) {
                if (xs[i] * direction[0] + ys[i] * direction[1] + radii[i] >= best - CONTACT_REACH) {
                    touched[i] = true;
                }
            }
        }
        return touched;
    }

    static boolean[] contacts(double[] xs, double[] ys, double[] radii, boolean[] force, boolean[] outermost) {
        int count = xs.length;
        boolean[] touched = outermost.clone();
        if (count <= 2) {
            return touched;
        }

        if (force != null) {
            for (int i = 0; i < count; i++) {
                if (force[i]) {
                    touched[i] = true;
                }
            }
        }

        int[] coverer = coverers(xs, ys, radii, COVER_TOLERANCE);
        for (int i = 0; i < count; i++) {
            if (coverer[i] >= 0) {
                touched[i] = false;
            }
        }

        int touchedCount = 0;
        for (boolean flag : touched) {
            if (flag) {
                touchedCount++;
            }
        }
        if (touchedCount < 2) {
            Arrays.fill(touched, true);
        }
        return touched;
    }

    public static int[] sides(double[] xs, double[] ys, double[] radii, boolean[] touched) {
        return sides(xs, ys, radii, touched, null);
    }

    public static int[] sides(double[] xs, double[] ys, double[] radii, boolean[] touched, int[] pinned) {
        int count = xs.length;
        int[] result = new int[count];
        Arrays.fill(result, 1);

        int[] index = hullOrder(xs, ys, radii, touched);
        if (index == null) {
            index = new int[count];
            int found = 0;
            for (int i = 0; i < count; i++) {
                if (touched[i]) {
                    index[found++] = i;
                }
            }
            index = Arrays.copyOf(index, found);
        }
        int size = index.length;
        if (size < 2) {
            return null;
        }

        double[] px = new double[size];
        double[] py = new double[size];
        double[] pr = new double[size];
        int[] pp = new int[size];
        for (int i = 0; i < size; i++) {
            px[i] = xs[index[i]];
            py[i] = ys[index[i]];
            pr[i] = radii[index[i]];
            pp[i] = pinned == null ? 0 : pinned[index[i]];
        }

        int[] solved = solveSides(px, py, pr, pp, null, 0);
        if (solved == null) {
            return null;
        }
        for (int i = 0; i < size; i++) {
            result[index[i]] = solved[i];
        }

        int orientation = 0;
        for (int side : solved) {
            orientation += side;
        }
        int fill = orientation >= 0 ? 1 : -1;
        for (int i = 0; i < count; i++) {
            if (!touched[i]) {
                result[i] = fill;
            }
        }
        int[] coverer = coverers(xs, ys, radii, COVER_TOLERANCE);
        for (int i = 0; i < count; i++) {
            int root = i;
            for (int step = 0; step < count && coverer[root] >= 0; step++) {
                root = coverer[root];
            }
            result[i] = result[root];
        }
        return result;
    }

    static int[] coverers(double[] xs, double[] ys, double[] radii, double tolerance) {
        int count = xs.length;
        int[] coverer = new int[count];
        Arrays.fill(coverer, -1);
        for (int i = 0; i < count; i++) {
            for (int j = 0; j < count; j++) {
                if (i == j) {
                    continue;
                }
                double distance = Math.hypot(xs[i] - xs[j], ys[i] - ys[j]);
                if (distance + radii[i] > radii[j] + tolerance) {
                    continue;
                }
                if (j < i || distance + radii[j] > radii[i] + tolerance) {
                    coverer[i] = j;
                    break;
                }
            }
        }
        return coverer;
    }

    static List<Integer> hullOwners(double[] xs, double[] ys, double[] radii, boolean[] touched) {
        int count = xs.length;
        if (count < 3) {
            return null;
        }

        List<Double> boundaries = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            for (int j = 0; j < count; j++) {
                if (i == j) {
                    continue;
                }
                for (int side = 1; side >= -1; side -= 2) {
                    double[] run = tangent(xs[i], ys[i], side * radii[i], xs[j], ys[j], side * radii[j]);
                    if (run != null) {
                        boundaries.add(Math.atan2(run[2] / radii[i], run[1] / radii[i]));
                    }
                }
            }
        }
        if (boundaries.size() < 2) {
            return null;
        }

        double[] angles = new double[boundaries.size()];
        for (int i = 0; i < angles.length; i++) {
            angles[i] = boundaries.get(i);
        }
        Arrays.sort(angles);

        List<Integer> owners = new ArrayList<>();
        for (int i = 0; i < angles.length; i++) {
            double from = angles[i];
            double to = i + 1 < angles.length ? angles[i + 1] : angles[0] + TAU;
            if (to - from < TANGENT_TOLERANCE) {
                continue;
            }
            double middle = (from + to) * 0.5;
            double ux = Math.cos(middle);
            double uy = Math.sin(middle);
            int owner = -1;
            double best = Double.NEGATIVE_INFINITY;
            for (int node = 0; node < count; node++) {
                if (touched != null && !touched[node]) {
                    continue;
                }
                double support = xs[node] * ux + ys[node] * uy + radii[node];
                if (support > best) {
                    best = support;
                    owner = node;
                }
            }
            if (owner >= 0 && (owners.isEmpty() || owners.get(owners.size() - 1) != owner)) {
                owners.add(owner);
            }
        }
        while (owners.size() > 1 && owners.get(0).equals(owners.get(owners.size() - 1))) {
            owners.remove(owners.size() - 1);
        }
        return owners;
    }

    static int[] hullOrder(double[] xs, double[] ys, double[] radii, boolean[] touched) {
        int count = xs.length;
        List<Integer> owners = hullOwners(xs, ys, radii, touched);
        if (owners == null || owners.size() < 2) {
            return null;
        }

        for (int node = 0; node < count; node++) {
            if (!touched[node] || owners.contains(node)) {
                continue;
            }
            int at = 0;
            double cheapest = Double.MAX_VALUE;
            for (int position = 0; position < owners.size(); position++) {
                int from = owners.get(position);
                int to = owners.get((position + 1) % owners.size());
                double gap = gapToRun(xs, ys, radii, from, to, node);
                if (gap < cheapest) {
                    cheapest = gap;
                    at = position;
                }
            }
            owners.add(at + 1, node);
        }

        int[] order = new int[owners.size()];
        for (int i = 0; i < order.length; i++) {
            order[i] = owners.get(i);
        }
        return order;
    }

    private static int bestGap(double[] xs, double[] ys, double[] radii, int[] sides, List<Integer> sequence, int node) {
        int at = 0;
        long fewest = Long.MAX_VALUE;
        double cheapest = Double.MAX_VALUE;
        for (int position = 0; position < sequence.size(); position++) {
            List<Integer> candidate = new ArrayList<>(sequence);
            candidate.add(position + 1, node);
            long crossed = BntBeltSolver.Path.of(xs, ys, radii, sides, candidate).crossings();
            double gap = gapToRun(xs, ys, radii, sequence.get(position), sequence.get((position + 1) % sequence.size()), node);
            if (crossed < fewest || crossed == fewest && gap < cheapest) {
                fewest = crossed;
                cheapest = gap;
                at = position;
            }
        }
        return at;
    }

    static boolean tangled(double[] xs, double[] ys, double[] radii, int[] sides, int[] sequence) {
        List<Integer> order = new ArrayList<>(sequence.length);
        for (int node : sequence) {
            order.add(node);
        }
        BntBeltSolver.Path path = BntBeltSolver.Path.of(xs, ys, radii, sides, order);
        return retraces(sequence) || path.crossings() > 0 || path.loopsBack()
            || dented(xs, ys, radii, sides, sequence)
            && Path.of(xs, ys, radii, Arrays.stream(sides).map(side -> -side).toArray(), order.reversed()).crossings() > 0;
    }

    private static boolean dented(double[] xs, double[] ys, double[] radii, int[] sides, int[] sequence) {
        int length = sequence.length;
        for (int i = 0; i < length; i++) {
            int previous = sequence[(i - 1 + length) % length];
            int node = sequence[i];
            int next = sequence[(i + 1) % length];
            double[] incoming = tangent(xs[previous], ys[previous], sides[previous] * radii[previous], xs[node], ys[node], sides[node] * radii[node]);
            double[] outgoing = tangent(xs[node], ys[node], sides[node] * radii[node], xs[next], ys[next], sides[next] * radii[next]);
            if (incoming != null && outgoing != null && bend(sides[node], radii[node], incoming, outgoing) < 0.0) {
                return true;
            }
        }
        return false;
    }

    private static boolean retraces(int[] sequence) {
        int length = sequence.length;
        for (int i = 0; i < length; i++) {
            for (int j = i + 1; j < length; j++) {
                if (sequence[i] == sequence[j] && sequence[(i + 1) % length] == sequence[(j + 1) % length]) {
                    return true;
                }
            }
        }
        return false;
    }

    static int folds(double[] xs, double[] ys, double[] radii, int[] sides, int[] sequence) {
        int length = sequence.length;
        int[] visits = new int[xs.length];
        double[][] runs = new double[length][];
        for (int i = 0; i < length; i++) {
            int from = sequence[i];
            int to = sequence[(i + 1) % length];
            visits[from]++;
            runs[i] = tangent(xs[from], ys[from], sides[from] * radii[from], xs[to], ys[to], sides[to] * radii[to]);
            if (runs[i] == null || visits[from] > MOST_VISITS) {
                return Integer.MAX_VALUE;
            }
        }
        int folds = 0;
        for (int i = 0; i < length; i++) {
            int node = sequence[i];
            if (bend(sides[node], radii[node], runs[(i - 1 + length) % length], runs[i]) < -GRAZE_TURN) {
                folds++;
            }
        }
        return folds;
    }

    static int cuts(double[] xs, double[] ys, double[] radii, int[] sides, int[] sequence, double depth) {
        int length = sequence.length;
        double[][] runs = new double[length][];
        for (int i = 0; i < length; i++) {
            int from = sequence[i];
            int to = sequence[(i + 1) % length];
            runs[i] = tangent(xs[from], ys[from], sides[from] * radii[from], xs[to], ys[to], sides[to] * radii[to]);
            if (runs[i] == null) {
                return Integer.MAX_VALUE;
            }
        }
        int[] coverer = coverers(xs, ys, radii, COVER_TOLERANCE);
        int cuts = 0;
        for (int i = 0; i < length; i++) {
            int from = sequence[i];
            int to = sequence[(i + 1) % length];
            double startX = xs[from] + runs[i][1];
            double startY = ys[from] + runs[i][2];
            double endX = xs[to] + runs[i][3];
            double endY = ys[to] + runs[i][4];
            double[] incoming = runs[(i - 1 + length) % length];
            double wrapped = bend(sides[from], radii[from], incoming, runs[i]);
            for (int other = 0; other < xs.length; other++) {
                if (coverer[other] >= 0) {
                    continue;
                }
                if (other != from && other != to
                    && radii[other] - distanceToSegment(xs[other], ys[other], startX, startY, endX, endY) > depth) {
                    cuts++;
                }
                if (other == from || wrapped <= 0.0) {
                    continue;
                }
                double dx = xs[other] - xs[from];
                double dy = ys[other] - ys[from];
                double distance = Math.hypot(dx, dy);
                double nearest = sweep(sides[from], incoming[3], incoming[4], dx, dy) < wrapped
                    ? Math.abs(distance - radii[from])
                    : Math.min(Math.hypot(incoming[3] - dx, incoming[4] - dy), Math.hypot(runs[i][1] - dx, runs[i][2] - dy));
                if (radii[other] - nearest > depth) {
                    cuts++;
                }
            }
        }
        return cuts;
    }

    private static double distanceToSegment(double x, double y, double startX, double startY, double endX, double endY) {
        double dx = endX - startX;
        double dy = endY - startY;
        double lengthSquared = dx * dx + dy * dy;
        double along = lengthSquared < 1.0E-12 ? 0.0 : Math.clamp(((x - startX) * dx + (y - startY) * dy) / lengthSquared, 0.0, 1.0);
        return Math.hypot(x - startX - dx * along, y - startY - dy * along);
    }

    private record Path(double[] xs, double[] ys, double[] radii, int[] sides) {
        static BntBeltSolver.Path of(double[] xs, double[] ys, double[] radii, int[] sides, List<Integer> sequence) {
            int size = sequence.size();
            BntBeltSolver.Path path = new BntBeltSolver.Path(new double[size], new double[size], new double[size], new int[size]);
            for (int i = 0; i < size; i++) {
                int node = sequence.get(i);
                path.xs[i] = xs[node];
                path.ys[i] = ys[node];
                path.radii[i] = radii[node];
                path.sides[i] = sides[node];
            }
            return path;
        }

        long crossings() {
            return BntBeltSolver.crossings(this.xs, this.ys, this.radii, this.sides);
        }

        boolean loopsBack() {
            int count = this.xs.length;
            double[][] runs = new double[count][];
            int chirality = 0;
            for (int i = 0; i < count; i++) {
                int next = (i + 1) % count;
                runs[i] = tangent(this.xs[i], this.ys[i], this.sides[i] * this.radii[i],
                    this.xs[next], this.ys[next], this.sides[next] * this.radii[next]);
                if (runs[i] == null) {
                    return true;
                }
                chirality += this.sides[i];
            }
            int loop = chirality >= 0 ? 1 : -1;
            double turned = 0.0;
            for (int i = 0; i < count; i++) {
                double angle = bend(this.sides[i], this.radii[i], runs[(i - 1 + count) % count], runs[i]);
                turned += this.sides[i] == loop ? angle : -angle;
            }
            return Math.abs(turned - TAU) > Math.PI;
        }
    }

    private static double gapToRun(double[] xs, double[] ys, double[] radii, int from, int to, int node) {
        double dx = xs[to] - xs[from];
        double dy = ys[to] - ys[from];
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length < 1.0E-6) {
            return Math.hypot(xs[node] - xs[from], ys[node] - ys[from]) - radii[node] - radii[from];
        }

        double along = ((xs[node] - xs[from]) * dx + (ys[node] - ys[from]) * dy) / (length * length);
        double clamped = Math.max(0.0, Math.min(1.0, along));
        double outward = ((xs[node] - xs[from]) * dy - (ys[node] - ys[from]) * dx) / length;
        if (along != clamped) {
            outward = Math.min(outward, 0.0);
        }
        double reach = radii[from] + (radii[to] - radii[from]) * clamped;
        return reach - radii[node] - outward + Math.abs(along - clamped) * length;
    }

    public static double[] evaluate(double[] xs, double[] ys, double[] radii, int[] sides) {
        long crossingCount = crossings(xs, ys, radii, sides);
        if (crossingCount == Long.MAX_VALUE) {
            return null;
        }
        double length = beltLength(xs, ys, radii, sides);
        if (length == Double.MAX_VALUE) {
            return null;
        }
        return new double[]{crossingCount, countInside(sides, outerSide(xs, ys)), length};
    }

    static int[] sequenceOf(double[] xs, double[] ys, double[] radii, int[] sides, boolean[] touched, int[] order, Clips clips) {
        int count = xs.length;
        List<Integer> sequence = new ArrayList<>(count);
        for (int node : order == null ? new int[0] : order) {
            if (node >= 0 && node < count && touched[node] && !sequence.contains(node)) {
                sequence.add(node);
            }
        }
        if (sequence.size() < 2) {
            sequence.clear();
            int[] hull = hullOrder(xs, ys, radii, touched);
            if (hull != null) {
                for (int node : hull) {
                    sequence.add(node);
                }
            } else {
                for (int i = 0; i < count; i++) {
                    if (touched[i]) {
                        sequence.add(i);
                    }
                }
            }
        } else {
            for (int node = 0; node < count; node++) {
                if (touched[node] && !sequence.contains(node)) {
                    sequence.add(bestGap(xs, ys, radii, sides, sequence, node) + 1, node);
                }
            }
        }
        if (sequence.size() < 2) {
            sequence.clear();
            for (int i = 0; i < count; i++) {
                sequence.add(i);
            }
        }

        int budget = count * 2 + 4;
        while (budget-- > 0 && insertClippedCog(clips, sides, sequence)) {
            continue;
        }

        int[] indices = new int[sequence.size()];
        for (int i = 0; i < indices.length; i++) {
            indices[i] = sequence.get(i);
        }
        return indices;
    }

    static boolean insertClippedCog(Clips clips, int[] sides, List<Integer> sequence) {
        int size = sequence.size();
        for (int position = 0; position < size; position++) {
            int from = sequence.get(position);
            int to = sequence.get((position + 1) % size);
            int deepest = clips.deepest(from, sides[from], to, sides[to]);
            if (deepest >= 0) {
                sequence.add(position + 1, deepest);
                return true;
            }
        }
        return false;
    }

    static final class Clips {
        private static final int NONE = -1;
        private static final int UNKNOWN = -2;

        private final double[] xs;
        private final double[] ys;
        private final double[] radii;
        private final int[] coverer;
        private final int states;
        private final int[] known;

        Clips(double[] xs, double[] ys, double[] radii) {
            this.xs = xs;
            this.ys = ys;
            this.radii = radii;
            this.coverer = coverers(xs, ys, radii, COVER_TOLERANCE);
            this.states = xs.length * 2;
            this.known = new int[this.states * this.states];
            Arrays.fill(this.known, UNKNOWN);
        }

        int stretches() {
            return this.known.length;
        }

        int stretch(int from, int fromSide, int to, int toSide) {
            return (from * 2 + (fromSide > 0 ? 0 : 1)) * this.states + to * 2 + (toSide > 0 ? 0 : 1);
        }

        int deepest(int from, int fromSide, int to, int toSide) {
            int stretch = this.stretch(from, fromSide, to, toSide);
            int deepest = this.known[stretch];
            if (deepest == UNKNOWN) {
                deepest = this.find(from, fromSide, to, toSide);
                this.known[stretch] = deepest;
            }
            return deepest;
        }

        private int find(int from, int fromSide, int to, int toSide) {
            double[] run = tangent(this.xs[from], this.ys[from], fromSide * this.radii[from],
                this.xs[to], this.ys[to], toSide * this.radii[to]);
            if (run == null) {
                return NONE;
            }

            double startX = this.xs[from] + run[1];
            double startY = this.ys[from] + run[2];
            double dx = this.xs[to] + run[3] - startX;
            double dy = this.ys[to] + run[4] - startY;
            double lengthSquared = dx * dx + dy * dy;
            if (lengthSquared < 1.0E-12) {
                return NONE;
            }

            int deepest = NONE;
            double deepestPenetration = CLIP_TOLERANCE;
            for (int candidate = 0; candidate < this.xs.length; candidate++) {
                if (candidate == from || candidate == to || this.coverer[candidate] >= 0) {
                    continue;
                }
                double along = ((this.xs[candidate] - startX) * dx + (this.ys[candidate] - startY) * dy) / lengthSquared;
                if (along <= 0.0 || along >= 1.0) {
                    continue;
                }
                double offsetX = this.xs[candidate] - (startX + dx * along);
                double offsetY = this.ys[candidate] - (startY + dy * along);
                double penetration = this.radii[candidate] - Math.sqrt(offsetX * offsetX + offsetY * offsetY);
                if (penetration > deepestPenetration) {
                    deepest = candidate;
                    deepestPenetration = penetration;
                }
            }
            return deepest;
        }
    }

    static boolean allowed(int[] pinned, int node, int side) {
        return pinned == null || pinned[node] == 0 || pinned[node] == side;
    }

    public static int[] sidesInOrder(double[] xs, double[] ys, double[] radii, int[] pinned) {
        return sidesInOrder(xs, ys, radii, pinned, null, 0);
    }

    static int[] sidesInOrder(double[] xs, double[] ys, double[] radii, int[] pinned, Turns without, int inserted) {
        return xs.length < 2 ? null : solveSides(xs, ys, radii, pinned, without, inserted);
    }

    private static int[] solveSides(double[] xs, double[] ys, double[] radii, int[] pinned, Turns without, int inserted) {
        if (pinned != null && Arrays.stream(pinned).allMatch(side -> side != 0)) {
            return runsBetween(xs, ys, radii, pinned) ? pinned.clone() : null;
        }
        Turns turns = new Turns(xs, ys, radii, without, inserted);
        long unavoidable = turns.unavoidable(pinned);
        if (without != null && unavoidable > 0 && xs.length > LONG_BELT) {
            return null;
        }
        int[] uniform = solveUniformSides(xs, ys, radii, pinned);
        int[] mixed = solveMixedSides(xs, ys, pinned, turns, unavoidable);
        if (uniform == null) {
            return mixed;
        }
        if (mixed == null) {
            return uniform;
        }
        return cheaper(xs, ys, radii, mixed, uniform) ? mixed : uniform;
    }

    private static boolean runsBetween(double[] xs, double[] ys, double[] radii, int[] sides) {
        for (int i = 0; i < xs.length; i++) {
            int next = (i + 1) % xs.length;
            if (tangent(xs[i], ys[i], sides[i] * radii[i], xs[next], ys[next], sides[next] * radii[next]) == null) {
                return false;
            }
        }
        return true;
    }

    private static boolean cheaper(double[] xs, double[] ys, double[] radii, int[] sides, int[] heldSides) {
        int clipped = clipping(xs, ys, radii, sides);
        if (clipped == Integer.MAX_VALUE || Arrays.equals(sides, heldSides)) {
            return false;
        }
        int heldClipped = clipping(xs, ys, radii, heldSides);
        if (clipped != heldClipped) {
            return clipped < heldClipped;
        }
        double[] candidate = evaluate(xs, ys, radii, sides);
        double[] held = evaluate(xs, ys, radii, heldSides);
        for (int i = 0; i < candidate.length; i++) {
            if (candidate[i] != held[i]) {
                return candidate[i] < held[i];
            }
        }
        return false;
    }

    private static int[] solveUniformSides(double[] xs, double[] ys, double[] radii, int[] pinned) {
        int[] best = null;
        for (int chirality = 1; chirality >= -1; chirality -= 2) {
            int[] candidate = new int[xs.length];
            for (int i = 0; i < candidate.length; i++) {
                candidate[i] = pinned != null && pinned[i] != 0 ? pinned[i] : chirality;
            }
            if (best == null ? runsBetween(xs, ys, radii, candidate) : cheaper(xs, ys, radii, candidate, best)) {
                best = candidate;
            }
        }
        return best;
    }

    static int clipping(double[] xs, double[] ys, double[] radii, int[] sides) {
        int count = xs.length;
        int clipped = 0;
        for (int i = 0; i < count; i++) {
            int next = (i + 1) % count;
            double[] run = tangent(xs[i], ys[i], sides[i] * radii[i],
                xs[next], ys[next], sides[next] * radii[next]);
            if (run == null) {
                return Integer.MAX_VALUE;
            }

            double startX = xs[i] + run[1];
            double startY = ys[i] + run[2];
            double dx = xs[next] + run[3] - startX;
            double dy = ys[next] + run[4] - startY;
            double lengthSquared = dx * dx + dy * dy;
            if (lengthSquared < 1.0E-12) {
                continue;
            }

            for (int candidate = 0; candidate < count; candidate++) {
                if (candidate == i || candidate == next) {
                    continue;
                }
                double along = ((xs[candidate] - startX) * dx + (ys[candidate] - startY) * dy) / lengthSquared;
                if (along <= 0.0 || along >= 1.0) {
                    continue;
                }
                double offsetX = xs[candidate] - (startX + dx * along);
                double offsetY = ys[candidate] - (startY + dy * along);
                if (radii[candidate] - Math.sqrt(offsetX * offsetX + offsetY * offsetY) > CLIP_TOLERANCE) {
                    clipped++;
                }
            }
        }
        return clipped;
    }

    private static int[] solveMixedSides(double[] xs, double[] ys, int[] pinned, Turns turns, long unavoidable) {
        int count = xs.length;
        int outer = outerSide(xs, ys);
        int[] best = null;
        long bestCrossings = Long.MAX_VALUE;
        int bestFlips = Integer.MAX_VALUE;
        double bestLength = Double.MAX_VALUE;

        for (int firstSide = 1; firstSide >= -1; firstSide -= 2) {
            if (!allowed(pinned, 0, firstSide)) {
                continue;
            }
            for (int secondSide = 1; secondSide >= -1; secondSide -= 2) {
                if (!allowed(pinned, 1 % count, secondSide)) {
                    continue;
                }
                int[][] flipsTo = new int[count + 2][4];
                double[][] lengthTo = new double[count + 2][4];
                for (int step = 0; step <= count + 1; step++) {
                    Arrays.fill(flipsTo[step], Integer.MAX_VALUE);
                    Arrays.fill(lengthTo[step], Double.MAX_VALUE);
                }
                int goal = state(firstSide, secondSide);
                flipsTo[count + 1][goal] = 0;
                lengthTo[count + 1][goal] = 0.0;

                for (int step = count; step >= 1; step--) {
                    for (int from = 0; from < 4; from++) {
                        int previousSide = sideOfStateFirst(from);
                        int currentSide = sideOfStateSecond(from);
                        if (!allowed(pinned, (step - 1 + count) % count, previousSide)
                            || !allowed(pinned, step % count, currentSide)) {
                            continue;
                        }
                        for (int nextSide = 1; nextSide >= -1; nextSide -= 2) {
                            if (!allowed(pinned, (step + 1) % count, nextSide)) {
                                continue;
                            }
                            double cost = turns.cost(step, previousSide, currentSide, nextSide);
                            if (Double.isNaN(cost)) {
                                continue;
                            }
                            int to = state(currentSide, nextSide);
                            if (flipsTo[step + 1][to] == Integer.MAX_VALUE) {
                                continue;
                            }
                            int flips = flipsTo[step + 1][to] + (nextSide == outer ? 0 : 1);
                            double length = lengthTo[step + 1][to] + cost;
                            if (flips < flipsTo[step][from]
                                || (flips == flipsTo[step][from] && length < lengthTo[step][from])) {
                                flipsTo[step][from] = flips;
                                lengthTo[step][from] = length;
                            }
                        }
                    }
                }

                if (flipsTo[1][goal] == Integer.MAX_VALUE) {
                    continue;
                }

                PriorityQueue<Branch> queue = new PriorityQueue<>();
                int[] head = new int[count];
                head[0] = firstSide;
                head[1 % count] = secondSide;
                queue.add(new Branch(flipsTo[1][goal], lengthTo[1][goal], 0, 0.0, 1, goal, head));

                int examined = 0;
                while (!queue.isEmpty() && examined < MAX_CANDIDATES) {
                    Branch branch = queue.poll();
                    if (bestCrossings <= unavoidable && (branch.flips > bestFlips
                        || branch.flips == bestFlips && branch.length > bestLength + LENGTH_TOLERANCE)) {
                        break;
                    }

                    int[] sides = branch.sides.clone();
                    sides[branch.step % count] = sideOfStateSecond(branch.state);
                    int state = branch.state;
                    int walkedFlips = branch.walkedFlips;
                    double walkedLength = branch.walkedLength;
                    for (int step = branch.step; step <= count; step++) {
                        int previousSide = sideOfStateFirst(state);
                        int currentSide = sideOfStateSecond(state);
                        Branch taken = null;
                        for (int nextSide = 1; nextSide >= -1; nextSide -= 2) {
                            if (!allowed(pinned, (step + 1) % count, nextSide)) {
                                continue;
                            }
                            double cost = turns.cost(step, previousSide, currentSide, nextSide);
                            int to = state(currentSide, nextSide);
                            if (Double.isNaN(cost) || flipsTo[step + 1][to] == Integer.MAX_VALUE) {
                                continue;
                            }
                            int flips = walkedFlips + (nextSide == outer ? 0 : 1);
                            double length = walkedLength + cost;
                            Branch next = new Branch(flips + flipsTo[step + 1][to], length + lengthTo[step + 1][to],
                                flips, length, step + 1, to, sides);
                            if (taken == null) {
                                taken = next;
                            } else if (next.compareTo(taken) < 0) {
                                queue.add(taken);
                                taken = next;
                            } else {
                                queue.add(next);
                            }
                        }
                        if (step + 1 < count) {
                            sides[step + 1] = sideOfStateSecond(taken.state);
                        }
                        state = taken.state;
                        walkedFlips = taken.walkedFlips;
                        walkedLength = taken.walkedLength;
                    }

                    examined++;
                    long crossings = turns.crossings(sides, bestCrossings);
                    int flips = countInside(sides, outer);
                    double length = turns.length(sides);
                    if (length == Double.MAX_VALUE) {
                        continue;
                    }
                    if (crossings < bestCrossings
                        || (crossings == bestCrossings && flips < bestFlips)
                        || (crossings == bestCrossings && flips == bestFlips && length < bestLength)) {
                        bestCrossings = crossings;
                        bestFlips = flips;
                        bestLength = length;
                        best = sides;
                    }
                    if (crossings <= unavoidable) {
                        break;
                    }
                }
            }
        }
        return best;
    }

    static final class Turns {
        private static final int STATES = 12;
        private static final int RUN = 8;

        private final double[] radii;
        private final int count;
        private final Turns without;
        private final int inserted;
        private final double[][] runs;
        private final double[] wraps;
        private final double[][] parts;
        private final boolean[] grazes;
        private final double[][] boxes;
        private final int[] near;
        private final int[] shared;
        private final int sharedPairs;
        private final byte[] meets;

        Turns(double[] xs, double[] ys, double[] radii, Turns without, int inserted) {
            this.radii = radii;
            this.count = xs.length;
            this.without = without;
            this.inserted = inserted;
            this.runs = new double[this.count * 4][];
            this.wraps = new double[this.count * RUN];
            this.parts = new double[this.count * STATES][];
            this.grazes = new boolean[this.count * RUN];
            for (int i = 0; i < this.count; i++) {
                int next = (i + 1) % this.count;
                if (!this.fresh(i * 2 + 1)) {
                    int known = i < inserted ? i : i - 1;
                    System.arraycopy(without.runs, known * 4, this.runs, i * 4, 4);
                    System.arraycopy(without.parts, known * STATES + RUN, this.parts, i * STATES + RUN, STATES - RUN);
                    continue;
                }
                for (int state = 0; state < 4; state++) {
                    double[] run = tangent(xs[i], ys[i], sideOfStateFirst(state) * radii[i],
                        xs[next], ys[next], sideOfStateSecond(state) * radii[next]);
                    this.runs[i * 4 + state] = run;
                    this.parts[i * STATES + RUN + state] = run == null ? null : new double[]{
                        1.0, xs[i] + run[1], ys[i] + run[2], xs[next] + run[3], ys[next] + run[4]
                    };
                }
            }
            for (int i = 0; i < this.count; i++) {
                if (!this.fresh(i * 2)) {
                    int known = i < inserted ? i : i - 1;
                    System.arraycopy(without.wraps, known * RUN, this.wraps, i * RUN, RUN);
                    System.arraycopy(without.grazes, known * RUN, this.grazes, i * RUN, RUN);
                    System.arraycopy(without.parts, known * STATES, this.parts, i * STATES, RUN);
                    continue;
                }
                for (int turn = 0; turn < RUN; turn++) {
                    double[] incoming = this.runs[(i - 1 + this.count) % this.count * 4 + turn / 2];
                    double[] outgoing = this.runs[i * 4 + turn % 4];
                    if (incoming == null || outgoing == null) {
                        this.wraps[i * RUN + turn] = Double.NaN;
                        continue;
                    }
                    int side = sideOfStateSecond(turn / 2);
                    double angle = bend(side, radii[i], incoming, outgoing);
                    this.wraps[i * RUN + turn] = wrap(angle);
                    this.grazes[i * RUN + turn] = angle < 0.0;
                    this.parts[i * STATES + turn] = new double[]{
                        0.0, xs[i], ys[i], radii[i],
                        Math.atan2(incoming[4], incoming[3]), Math.max(0.0, angle), -side
                    };
                }
            }
            this.boxes = this.boxes();
            this.shared = without == null ? new int[0] : new int[without.near.length];
            int[] known = this.knownPairs();
            this.sharedPairs = known.length;
            this.near = this.withFreshPairs(known);
            this.meets = new byte[(this.near.length - this.sharedPairs) * RUN * RUN];
        }

        private boolean fresh(int primitive) {
            if (this.without == null) {
                return true;
            }
            int node = primitive / 2;
            return node == this.inserted || node == this.inserted - 1
                || primitive % 2 == 0 && node == (this.inserted + 1) % this.count;
        }

        private double[][] boxes() {
            double[][] boxes = new double[this.count * 2][];
            for (int i = 0; i < boxes.length; i++) {
                if (!this.fresh(i)) {
                    boxes[i] = this.without.boxes[i / 2 < this.inserted ? i : i - 2];
                    continue;
                }
                int first = i / 2 * STATES + (i % 2 == 0 ? 0 : RUN);
                int last = first + (i % 2 == 0 ? RUN : STATES - RUN);
                for (int part = first; part < last; part++) {
                    boxes[i] = widened(boxes[i], this.parts[part]);
                }
            }
            return boxes;
        }

        private int[] knownPairs() {
            int primitives = this.count * 2;
            int[] pairs = new int[this.shared.length];
            int size = 0;
            for (int pair = 0; pair < pairs.length; pair++) {
                int i = this.without.near[pair] / (primitives - 2);
                int j = this.without.near[pair] % (primitives - 2);
                i = i / 2 < this.inserted ? i : i + 2;
                j = j / 2 < this.inserted ? j : j + 2;
                if (!this.fresh(i) && !this.fresh(j)) {
                    this.shared[size] = pair;
                    pairs[size++] = i * primitives + j;
                }
            }
            return Arrays.copyOf(pairs, size);
        }

        private int[] withFreshPairs(int[] known) {
            int primitives = this.count * 2;
            int[] pairs = Arrays.copyOf(known, known.length + primitives * 4);
            int size = known.length;
            for (int i = 0; i < primitives; i++) {
                boolean fresh = this.fresh(i);
                for (int j = i + 2; j < primitives; j++) {
                    double[] a = this.boxes[i];
                    double[] b = this.boxes[j];
                    if (!fresh && !this.fresh(j) || i == 0 && j == primitives - 1
                        || a == null || b == null || a[0] > b[2] || b[0] > a[2] || a[1] > b[3] || b[1] > a[3]) {
                        continue;
                    }
                    if (size == pairs.length) {
                        pairs = Arrays.copyOf(pairs, size * 2);
                    }
                    pairs[size++] = i * primitives + j;
                }
            }
            return Arrays.copyOf(pairs, size);
        }

        private static double[] widened(double[] box, double[] part) {
            if (part == null) {
                return box;
            }
            double[] wide = box != null ? box : new double[]{
                Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY
            };
            for (int axis = 0; axis < 2; axis++) {
                wide[axis] = Math.min(wide[axis], low(part, axis) - APART_TOLERANCE);
                wide[2 + axis] = Math.max(wide[2 + axis], high(part, axis) + APART_TOLERANCE);
            }
            return wide;
        }

        private static int turn(int previousSide, int currentSide, int nextSide) {
            return state(previousSide, currentSide) * 2 + (nextSide > 0 ? 0 : 1);
        }

        private int turnAt(int[] sides, int node) {
            return turn(sides[(node - 1 + this.count) % this.count], sides[node], sides[(node + 1) % this.count]);
        }

        double cost(int step, int previousSide, int currentSide, int nextSide) {
            int node = step % this.count;
            double wrap = this.wraps[node * RUN + turn(previousSide, currentSide, nextSide)];
            return Double.isNaN(wrap) ? wrap : wrap * this.radii[node] + this.runs[node * 4 + state(currentSide, nextSide)][0];
        }

        double length(int[] sides) {
            double total = 0.0;
            for (int i = 0; i < this.count; i++) {
                double[] run = this.runs[i * 4 + state(sides[i], sides[(i + 1) % this.count])];
                if (run == null) {
                    return Double.MAX_VALUE;
                }
                total += run[0];
            }
            for (int i = 0; i < this.count; i++) {
                total += this.wraps[i * RUN + this.turnAt(sides, i)] * this.radii[i];
            }
            return total;
        }

        long crossings(int[] sides, long limit) {
            int primitives = this.count * 2;
            int[] ids = new int[primitives];
            boolean[] grazed = new boolean[this.count];
            for (int i = 0; i < this.count; i++) {
                int run = state(sides[i], sides[(i + 1) % this.count]);
                if (this.runs[i * 4 + run] == null) {
                    return Long.MAX_VALUE;
                }
                int turn = this.turnAt(sides, i);
                ids[i * 2] = i * STATES + turn;
                ids[i * 2 + 1] = i * STATES + RUN + run;
                grazed[i] = this.grazes[i * RUN + turn];
            }
            long found = 0;
            for (int pair = 0; pair < this.near.length; pair++) {
                int i = this.near[pair] / primitives;
                int j = this.near[pair] % primitives;
                if (this.meets(pair, ids[i], ids[j]) && !bridged(i, j, grazed, primitives) && ++found > limit) {
                    return found;
                }
            }
            return found;
        }

        private boolean meets(int pair, int first, int second) {
            boolean known = pair < this.sharedPairs;
            byte[] table = known ? this.without.meets : this.meets;
            int row = known ? this.shared[pair] : pair - this.sharedPairs;
            int slot = (row * RUN + first % STATES % RUN) * RUN + second % STATES % RUN;
            byte met = table[slot];
            if (met == 0) {
                met = (byte)(intersects(this.parts[first], this.parts[second]) ? 1 : -1);
                table[slot] = met;
            }
            return met > 0;
        }

        long unavoidable(int[] pinned) {
            int primitives = this.count * 2;
            int[][] open = new int[primitives][];
            for (int i = 0; i < primitives; i++) {
                open[i] = this.open(i, pinned);
            }
            long found = 0;
            for (int pair = 0; pair < this.near.length; pair++) {
                int i = this.near[pair] / primitives;
                int j = this.near[pair] % primitives;
                boolean joined = i % 2 == 1 && j % 2 == 1 && (j == i + 2 || i == 1 && j == primitives - 1);
                if (!joined && this.alwaysMeets(pair, open[i], open[j])) {
                    found++;
                }
            }
            return found;
        }

        private boolean alwaysMeets(int pair, int[] first, int[] second) {
            for (int a : first) {
                for (int b : second) {
                    if (!this.meets(pair, a, b)) {
                        return false;
                    }
                }
            }
            return true;
        }

        private int[] open(int primitive, int[] pinned) {
            int node = primitive / 2;
            int before = (node - 1 + this.count) % this.count;
            int after = (node + 1) % this.count;
            boolean arc = primitive % 2 == 0;
            int[] open = new int[arc ? RUN : STATES - RUN];
            int size = 0;
            for (int choice = 0; choice < open.length; choice++) {
                int part = node * STATES + (arc ? choice : RUN + choice);
                boolean fits = arc
                    ? allowed(pinned, before, sideOfStateFirst(choice / 2)) && allowed(pinned, node, sideOfStateSecond(choice / 2))
                        && allowed(pinned, after, sideOfStateSecond(choice))
                    : allowed(pinned, node, sideOfStateFirst(choice)) && allowed(pinned, after, sideOfStateSecond(choice));
                if (fits && this.parts[part] != null) {
                    open[size++] = part;
                }
            }
            return Arrays.copyOf(open, size);
        }
    }

    private static double beltLength(double[] xs, double[] ys, double[] radii, int[] sides) {
        int count = xs.length;
        double total = 0.0;
        double[][] runs = new double[count][];
        for (int i = 0; i < count; i++) {
            int next = (i + 1) % count;
            runs[i] = tangent(xs[i], ys[i], sides[i] * radii[i], xs[next], ys[next], sides[next] * radii[next]);
            if (runs[i] == null) {
                return Double.MAX_VALUE;
            }
            total += runs[i][0];
        }
        for (int i = 0; i < count; i++) {
            total += wrap(bend(sides[i], radii[i], runs[(i - 1 + count) % count], runs[i])) * radii[i];
        }
        return total;
    }

    public static double tautLength(double[] xs, double[] ys, double[] radii, int[] sides) {
        int count = xs.length;
        if (count < 2) {
            return Double.MAX_VALUE;
        }

        double total = 0.0;
        double[][] runs = new double[count][];
        for (int i = 0; i < count; i++) {
            int next = (i + 1) % count;
            runs[i] = tangent(xs[i], ys[i], sides[i] * radii[i], xs[next], ys[next], sides[next] * radii[next]);
            if (runs[i] == null) {
                return Double.MAX_VALUE;
            }
            total += runs[i][0];
        }

        for (int i = 0; i < count; i++) {
            total += bend(sides[i], radii[i], runs[(i - 1 + count) % count], runs[i]) * radii[i];
        }
        return total;
    }

    private static int countInside(int[] sides, int outer) {
        int inside = 0;
        for (int side : sides) {
            if (side != outer) {
                inside++;
            }
        }
        return inside;
    }

    static int outerSide(double[] xs, double[] ys) {
        double area = 0.0;
        for (int i = 0; i < xs.length; i++) {
            int next = (i + 1) % xs.length;
            area += xs[i] * ys[next] - xs[next] * ys[i];
        }
        return area < 0.0 ? 1 : -1;
    }

    static double[] tangent(double xi, double yi, double ai, double xj, double yj, double aj) {
        double dx = xj - xi;
        double dy = yj - yi;
        double distance = Math.sqrt(dx * dx + dy * dy);
        double delta = aj - ai;
        if (distance <= Math.abs(delta) + TANGENT_TOLERANCE) {
            return null;
        }
        double ux = dx / distance;
        double uy = dy / distance;
        double cos = delta / distance;
        double sin = Math.sqrt(Math.max(0.0, 1.0 - cos * cos));
        double mx = -cos * ux - sin * uy;
        double my = -cos * uy + sin * ux;
        return new double[]{
            Math.sqrt(distance * distance - delta * delta),
            ai * mx, ai * my, aj * mx, aj * my
        };
    }

    public static double bend(int side, double radius, double[] incoming, double[] outgoing) {
        double angle = sweep(side, incoming[3], incoming[4], outgoing[1], outgoing[2]);
        double missing = TAU - angle;
        return angle > PHANTOM_ARC && radius * Math.tan(missing * 0.5) < Math.min(incoming[0], outgoing[0]) ? -missing : angle;
    }

    static double wrap(double bend) {
        return bend >= 0.0 ? bend : bend > -GRAZE_TURN ? 0.0 : bend + TAU;
    }

    static double sweep(int side, double entryX, double entryY, double exitX, double exitY) {
        double angle = (Math.atan2(exitY, exitX) - Math.atan2(entryY, entryX)) * -side;
        angle %= TAU;
        return angle < 0.0 ? angle + TAU : angle;
    }

    static long crossings(double[] xs, double[] ys, double[] radii, int[] sides) {
        return crossings(xs, ys, radii, sides, Long.MAX_VALUE);
    }

    private static long crossings(double[] xs, double[] ys, double[] radii, int[] sides, long limit) {
        int count = xs.length;
        double[][] runs = new double[count][];
        for (int i = 0; i < count; i++) {
            int next = (i + 1) % count;
            runs[i] = tangent(xs[i], ys[i], sides[i] * radii[i], xs[next], ys[next], sides[next] * radii[next]);
            if (runs[i] == null) {
                return Long.MAX_VALUE;
            }
        }

        int primitives = count * 2;
        double[][] parts = new double[primitives][];
        boolean[] grazed = new boolean[count];
        for (int i = 0; i < count; i++) {
            double[] incoming = runs[(i - 1 + count) % count];
            double angle = bend(sides[i], radii[i], incoming, runs[i]);
            grazed[i] = angle < 0.0;
            parts[i * 2] = new double[]{
                0.0, xs[i], ys[i], radii[i],
                Math.atan2(incoming[4], incoming[3]), Math.max(0.0, angle), -sides[i]
            };
        }
        for (int i = 0; i < count; i++) {
            int next = (i + 1) % count;
            parts[i * 2 + 1] = new double[]{
                1.0, xs[i] + runs[i][1], ys[i] + runs[i][2],
                xs[next] + (grazed[next] ? runs[next][1] : runs[i][3]), ys[next] + (grazed[next] ? runs[next][2] : runs[i][4])
            };
        }

        long found = 0;
        for (int i = 0; i < primitives; i++) {
            for (int j = i + 1; j < primitives; j++) {
                if (j == i + 1 || (i == 0 && j == primitives - 1)) {
                    continue;
                }
                if (intersects(parts[i], parts[j]) && ++found > limit) {
                    return found;
                }
            }
        }
        return found;
    }

    private static boolean bridged(int i, int j, boolean[] grazed, int primitives) {
        if ((i & 1) == 0 || (j & 1) == 0) {
            return false;
        }
        return j == i + 2 ? grazed[(i + 1) / 2] : i == 1 && j == primitives - 1 && grazed[0];
    }

    private static boolean apart(double[] a, double[] b, int axis) {
        return low(a, axis) > high(b, axis) + APART_TOLERANCE || low(b, axis) > high(a, axis) + APART_TOLERANCE;
    }

    private static double low(double[] part, int axis) {
        return part[0] == 1.0 ? Math.min(part[1 + axis], part[3 + axis]) : part[1 + axis] - part[3];
    }

    private static double high(double[] part, int axis) {
        return part[0] == 1.0 ? Math.max(part[1 + axis], part[3 + axis]) : part[1 + axis] + part[3];
    }

    private static boolean intersects(double[] a, double[] b) {
        if (apart(a, b, 0) || apart(a, b, 1)) {
            return false;
        }
        if (a[0] == 1.0 && b[0] == 1.0) {
            return segmentsCross(a[1], a[2], a[3], a[4], b[1], b[2], b[3], b[4]);
        }
        if (a[0] == 1.0) {
            return segmentCrossesArc(a, b);
        }
        if (b[0] == 1.0) {
            return segmentCrossesArc(b, a);
        }
        return arcsCross(a, b);
    }

    private static double cross(double ox, double oy, double ax, double ay, double bx, double by) {
        return (ax - ox) * (by - oy) - (ay - oy) * (bx - ox);
    }

    private static boolean segmentsCross(double px, double py, double qx, double qy,
                                         double rx, double ry, double sx, double sy) {
        double d1 = cross(rx, ry, sx, sy, px, py);
        double d2 = cross(rx, ry, sx, sy, qx, qy);
        double d3 = cross(px, py, qx, qy, rx, ry);
        double d4 = cross(px, py, qx, qy, sx, sy);
        double eps = 1.0E-9;
        return ((d1 > eps && d2 < -eps) || (d1 < -eps && d2 > eps))
            && ((d3 > eps && d4 < -eps) || (d3 < -eps && d4 > eps));
    }

    private static boolean onArc(double[] arc, double angle) {
        double relative = (angle - arc[4]) * arc[6];
        relative %= TAU;
        if (relative < 0.0) {
            relative += TAU;
        }
        return relative > 1.0E-7 && relative < arc[5] - 1.0E-7;
    }

    private static boolean segmentCrossesArc(double[] segment, double[] arc) {
        double dx = segment[3] - segment[1];
        double dy = segment[4] - segment[2];
        double fx = segment[1] - arc[1];
        double fy = segment[2] - arc[2];
        double a = dx * dx + dy * dy;
        double b = 2.0 * (fx * dx + fy * dy);
        double c = fx * fx + fy * fy - arc[3] * arc[3];
        double discriminant = b * b - 4.0 * a * c;
        if (a < 1.0E-12 || discriminant <= 1.0E-12) {
            return false;
        }
        double root = Math.sqrt(discriminant);
        for (int sign = -1; sign <= 1; sign += 2) {
            double t = (-b + sign * root) / (2.0 * a);
            if (t <= 1.0E-7 || t >= 1.0 - 1.0E-7) {
                continue;
            }
            double x = segment[1] + t * dx - arc[1];
            double y = segment[2] + t * dy - arc[2];
            if (onArc(arc, Math.atan2(y, x))) {
                return true;
            }
        }
        return false;
    }

    private static boolean arcsCross(double[] first, double[] second) {
        double dx = second[1] - first[1];
        double dy = second[2] - first[2];
        double distance = Math.sqrt(dx * dx + dy * dy);
        if (distance < 1.0E-9
            || distance > first[3] + second[3] - 1.0E-9
            || distance < Math.abs(first[3] - second[3]) + 1.0E-9) {
            return false;
        }
        double along = (distance * distance + first[3] * first[3] - second[3] * second[3]) / (2.0 * distance);
        double heightSquared = first[3] * first[3] - along * along;
        if (heightSquared <= 1.0E-12) {
            return false;
        }
        double height = Math.sqrt(heightSquared);
        double midX = first[1] + along * dx / distance;
        double midY = first[2] + along * dy / distance;
        for (int sign = -1; sign <= 1; sign += 2) {
            double x = midX + sign * height * -dy / distance;
            double y = midY + sign * height * dx / distance;
            if (onArc(first, Math.atan2(y - first[2], x - first[1]))
                && onArc(second, Math.atan2(y - second[2], x - second[1]))) {
                return true;
            }
        }
        return false;
    }

    private static int state(int firstSide, int secondSide) {
        return (firstSide > 0 ? 0 : 1) * 2 + (secondSide > 0 ? 0 : 1);
    }

    private static int sideOfStateFirst(int state) {
        return state < 2 ? 1 : -1;
    }

    private static int sideOfStateSecond(int state) {
        return (state & 1) == 0 ? 1 : -1;
    }

    private static final class Branch implements Comparable<Branch> {
        private final int flips;
        private final double length;
        private final int walkedFlips;
        private final double walkedLength;
        private final int step;
        private final int state;
        private final int[] sides;

        private Branch(int flips, double length, int walkedFlips, double walkedLength,
                       int step, int state, int[] sides) {
            this.flips = flips;
            this.length = length;
            this.walkedFlips = walkedFlips;
            this.walkedLength = walkedLength;
            this.step = step;
            this.state = state;
            this.sides = sides;
        }

        @Override
        public int compareTo(Branch other) {
            if (this.flips != other.flips) {
                return Integer.compare(this.flips, other.flips);
            }
            return Double.compare(this.length, other.length);
        }
    }
}
