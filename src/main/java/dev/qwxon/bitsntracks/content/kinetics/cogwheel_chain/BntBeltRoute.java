package dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

final class BntBeltRoute {
    static final double LEAVE_SLACK = 0.25;
    static final double TOP_SLACK = 3.0 / 64.0;
    private static final double UNDERSIDE = -0.5;
    private static final double HIGH_MARGIN = 1.0 / 16.0;
    private static final double CLIP_TOLERANCE = 1.0E-4;
    private static final double END_REACH = 1.0E-3;
    private static final int POKE_DIRECTIONS = 64;

    private BntBeltRoute() {
    }

    record Break(String reason, int node, int from, int to, double amount) {
    }

    private record Slot(int node, int edge, double along, double gap) {
    }

    static Break broken(double[] xs, double[] ys, double[] radii, int[] sides, int[] sequence,
                        double upX, double upY, boolean routed) {
        int count = xs.length;
        int length = sequence.length;
        boolean[] onPath = new boolean[count];
        int chirality = 0;
        for (int node : sequence) {
            onPath[node] = true;
            chirality += sides[node];
        }
        chirality = chirality >= 0 ? 1 : -1;
        double[] slack = slack(xs, ys, upX, upY);

        for (int position = 0; position < length; position++) {
            int node = sequence[position];
            int previous = sequence[(position - 1 + length) % length];
            int next = sequence[(position + 1) % length];
            if (previous == node || next == node || previous == next || sides[node] != chirality
                || underside(xs, ys, radii, sides, previous, next, upX, upY)) {
                continue;
            }
            double clearance = clearance(xs, ys, radii, sides, previous, next, node);
            if (clearance < -slack[node]) {
                return new Break("lifts off", node, previous, next, clearance);
            }
        }

        int[] coverer = BntBeltSolver.coverers(xs, ys, radii, BntBeltSolver.COVER_TOLERANCE);
        for (int position = 0; position < length; position++) {
            int from = sequence[position];
            int to = sequence[(position + 1) % length];
            if (from == to) {
                continue;
            }
            double[] run = BntBeltSolver.tangent(xs[from], ys[from], sides[from] * radii[from],
                xs[to], ys[to], sides[to] * radii[to]);
            if (run == null) {
                return new Break("has no run", from, from, to, 0.0);
            }
            double startX = xs[from] + run[1];
            double startY = ys[from] + run[2];
            double dx = xs[to] + run[3] - startX;
            double dy = ys[to] + run[4] - startY;
            double lengthSquared = dx * dx + dy * dy;
            if (lengthSquared < 1.0E-12) {
                continue;
            }
            for (int candidate = 0; candidate < count; candidate++) {
                if (candidate == from || candidate == to || coverer[candidate] >= 0 && !onPath[candidate]) {
                    continue;
                }
                double along = ((xs[candidate] - startX) * dx + (ys[candidate] - startY) * dy) / lengthSquared;
                if (along <= 0.0 || along >= 1.0) {
                    continue;
                }
                double offsetX = xs[candidate] - (startX + dx * along);
                double offsetY = ys[candidate] - (startY + dy * along);
                double reach = onPath[candidate] ? -BntBeltSolver.CONTACT_REACH : BntBeltSolver.CONTACT_REACH;
                double penetration = radii[candidate] - Math.sqrt(offsetX * offsetX + offsetY * offsetY);
                if (penetration > -reach) {
                    return new Break("touches", candidate, from, to, penetration);
                }
            }
        }

        if (!routed && uniform(sides, sequence)) {
            for (int node = 0; node < count; node++) {
                double poke = onPath[node] || coverer[node] >= 0 ? 0.0 : poke(xs, ys, radii, sequence, node);
                if (poke > BntBeltSolver.CONTACT_REACH) {
                    return new Break("sticks out", node, node, node, poke);
                }
            }
        }
        return length > 2 && BntBeltSolver.tangled(xs, ys, radii, sides, sequence)
            ? new Break("tangles", sequence[0], sequence[0], sequence[1], 0.0)
            : null;
    }

    private static double[] slack(double[] xs, double[] ys, double upX, double upY) {
        int count = xs.length;
        double mean = 0.0;
        for (int node = 0; node < count; node++) {
            mean += (xs[node] * upX + ys[node] * upY) / count;
        }
        double[] slack = new double[count];
        for (int node = 0; node < count; node++) {
            boolean high = upX == 0.0 && upY == 0.0 || xs[node] * upX + ys[node] * upY > mean + HIGH_MARGIN;
            slack[node] = high ? LEAVE_SLACK : TOP_SLACK;
        }
        return slack;
    }

    static boolean uniform(int[] sides, int[] sequence) {
        for (int node : sequence) {
            if (sides[node] != sides[sequence[0]]) {
                return false;
            }
        }
        return true;
    }

    static boolean[] undersides(double[] xs, double[] ys, double[] radii, int[] sides, int[] sequence, double upX, double upY) {
        boolean[] under = new boolean[xs.length];
        int length = sequence.length;
        for (int position = 0; position < length; position++) {
            int node = sequence[position];
            int previous = sequence[(position - 1 + length) % length];
            int next = sequence[(position + 1) % length];
            if (previous != node && next != node && previous != next
                && underside(xs, ys, radii, sides, previous, next, upX, upY)) {
                under[node] = true;
            }
        }
        return under;
    }

    static int[] settle(double[] xs, double[] ys, double[] radii, int side, boolean[] under, boolean[] kept, double upX, double upY) {
        int count = xs.length;
        int[] coverer = BntBeltSolver.coverers(xs, ys, radii, BntBeltSolver.COVER_TOLERANCE);
        boolean[] usable = new boolean[count];
        for (int node = 0; node < count; node++) {
            usable[node] = coverer[node] < 0;
        }
        List<Integer> owners = BntBeltSolver.hullOwners(xs, ys, radii, usable);
        if (owners == null || owners.size() < 2) {
            return null;
        }

        int[] outline = owners.stream().mapToInt(Integer::intValue).toArray();
        int[] sides = new int[count];
        Arrays.fill(sides, -1);
        dropGrazes(xs, ys, radii, sides, owners, upX, upY);

        int size = owners.size();
        double[][] edges = new double[size][];
        boolean[] low = new boolean[size];
        boolean[] owned = new boolean[count];
        boolean[] ownedBelow = new boolean[count];
        for (int position = 0; position < size; position++) {
            int from = owners.get(position);
            int to = owners.get((position + 1) % size);
            edges[position] = BntBeltSolver.tangent(xs[from], ys[from], -radii[from], xs[to], ys[to], -radii[to]);
            if (edges[position] == null) {
                return null;
            }
            low[position] = (edges[position][1] * upX + edges[position][2] * upY) / radii[from] < UNDERSIDE;
            owned[from] = true;
            if (low[position]) {
                ownedBelow[from] = true;
                ownedBelow[to] = true;
            }
        }

        double[] slack = slack(xs, ys, upX, upY);
        List<Slot> slots = new ArrayList<>();
        for (int node = 0; node < count; node++) {
            if (!usable[node] || ownedBelow[node]) {
                continue;
            }
            int below = -1;
            int nearest = -1;
            double belowGap = Double.MAX_VALUE;
            double nearestGap = Double.MAX_VALUE;
            double[] along = new double[size];
            for (int position = 0; position < size; position++) {
                int from = owners.get(position);
                int to = owners.get((position + 1) % size);
                if (from == node || to == node) {
                    continue;
                }
                double[] edge = edges[position];
                double startX = xs[from] + edge[1];
                double startY = ys[from] + edge[2];
                double dx = xs[to] + edge[3] - startX;
                double dy = ys[to] + edge[4] - startY;
                double lengthSquared = dx * dx + dy * dy;
                along[position] = lengthSquared < 1.0E-12 ? -1.0
                    : ((xs[node] - startX) * dx + (ys[node] - startY) * dy) / lengthSquared;
                if (along[position] < -END_REACH || along[position] > 1.0 + END_REACH) {
                    continue;
                }
                double gap = -((xs[node] - startX) * edge[1] + (ys[node] - startY) * edge[2]) / radii[from] - radii[node];
                if (low[position] && gap < belowGap) {
                    below = position;
                    belowGap = gap;
                }
                if (gap < nearestGap) {
                    nearest = position;
                    nearestGap = gap;
                }
            }

            int chosen = -1;
            boolean carried = under[node] || kept[node] && (slack[node] < LEAVE_SLACK || below == nearest);
            if (below >= 0 && (belowGap <= BntBeltSolver.CONTACT_REACH || carried && (!owned[node] || belowGap <= LEAVE_SLACK))) {
                chosen = below;
            } else if (!owned[node] && nearest >= 0
                && nearestGap <= (kept[node] ? slack[node] : BntBeltSolver.CONTACT_REACH)) {
                chosen = nearest;
            }
            if (chosen >= 0) {
                slots.add(new Slot(node, chosen, along[chosen], chosen == below ? belowGap : nearestGap));
            }
        }
        slots.sort(Comparator.comparingInt(Slot::edge).thenComparingDouble(Slot::along).thenComparingInt(Slot::node));

        BntBeltSolver.Clips clips = new BntBeltSolver.Clips(xs, ys, radii);
        while (true) {
            int[] settled = thread(xs, ys, radii, sides, owners, slots, usable, clips);
            if (!BntBeltSolver.tangled(xs, ys, radii, sides, settled)) {
                return side < 0 ? settled : reversed(settled);
            }
            Slot deepest = slots.stream().max(Comparator.comparingDouble(Slot::gap)).orElse(null);
            if (deepest == null) {
                return side < 0 ? outline : reversed(outline);
            }
            slots.remove(deepest);
        }
    }

    private static int[] thread(double[] xs, double[] ys, double[] radii, int[] sides, List<Integer> owners, List<Slot> slots,
                                boolean[] usable, BntBeltSolver.Clips clips) {
        List<Integer> sequence = new ArrayList<>();
        for (int position = 0; position < owners.size(); position++) {
            sequence.add(owners.get(position));
            for (Slot slot : slots) {
                if (slot.edge() == position) {
                    sequence.add(slot.node());
                }
            }
        }
        int budget = xs.length * 2 + 4;
        while (budget-- > 0 && (BntBeltSolver.insertClippedCog(clips, sides, sequence)
            || insertTouching(xs, ys, radii, sides, sequence, usable))) {
            continue;
        }
        int[] threaded = new int[sequence.size()];
        for (int i = 0; i < threaded.length; i++) {
            threaded[i] = sequence.get(i);
        }
        return threaded;
    }

    private static boolean insertTouching(double[] xs, double[] ys, double[] radii, int[] sides, List<Integer> sequence, boolean[] usable) {
        for (int node = 0; node < xs.length; node++) {
            if (!usable[node] || sequence.contains(node)) {
                continue;
            }
            for (int position = 0; position < sequence.size(); position++) {
                int from = sequence.get(position);
                int to = sequence.get((position + 1) % sequence.size());
                double clearance = clearance(xs, ys, radii, sides, from, to, node);
                if (clearance > -BntBeltSolver.CONTACT_REACH) {
                    sequence.add(position + 1, node);
                    return true;
                }
            }
        }
        return false;
    }

    static int[] reversed(int[] sequence) {
        int[] order = new int[sequence.length];
        for (int i = 0; i < sequence.length; i++) {
            order[i] = sequence[(sequence.length - i) % sequence.length];
        }
        return order;
    }

    static double exposedLength(double[] xs, double[] ys, double[] radii, int[] sides) {
        int[] loop = new int[xs.length];
        for (int i = 0; i < loop.length; i++) {
            loop[i] = i;
        }
        int size = loop.length;
        for (int at = 0; at < size && size > 2; at++) {
            int next = (at + 1) % size;
            int a = loop[at];
            int b = loop[next];
            if (BntBeltSolver.tangent(xs[a], ys[a], sides[a] * radii[a], xs[b], ys[b], sides[b] * radii[b]) != null
                || sides[a] != sides[b]) {
                continue;
            }
            int hidden = radii[a] < radii[b] ? at : next;
            System.arraycopy(loop, hidden + 1, loop, hidden, size - hidden - 1);
            size--;
            at = Math.max(-1, at - 2);
        }
        double[] px = new double[size];
        double[] py = new double[size];
        double[] pr = new double[size];
        int[] ps = new int[size];
        for (int i = 0; i < size; i++) {
            px[i] = xs[loop[i]];
            py[i] = ys[loop[i]];
            pr[i] = radii[loop[i]];
            ps[i] = sides[loop[i]];
        }
        return BntBeltSolver.tautLength(px, py, pr, ps);
    }

    static double clearance(double[] xs, double[] ys, double[] radii, int[] sides, int from, int to, int node) {
        double[] run = BntBeltSolver.tangent(xs[from], ys[from], sides[from] * radii[from],
            xs[to], ys[to], sides[to] * radii[to]);
        if (run == null) {
            return Double.NaN;
        }

        double startX = xs[from] + run[1];
        double startY = ys[from] + run[2];
        double dx = xs[to] + run[3] - startX;
        double dy = ys[to] + run[4] - startY;
        double lengthSquared = dx * dx + dy * dy;
        if (lengthSquared < 1.0E-12) {
            return Double.NaN;
        }

        double along = ((xs[node] - startX) * dx + (ys[node] - startY) * dy) / lengthSquared;
        if (along <= 0.0 || along >= 1.0) {
            return Double.NaN;
        }

        double offsetX = xs[node] - (startX + dx * along);
        double offsetY = ys[node] - (startY + dy * along);
        return radii[node] + sides[node] * sides[from] * (offsetX * run[1] + offsetY * run[2]) / radii[from];
    }

    private static boolean underside(double[] xs, double[] ys, double[] radii, int[] sides, int from, int to, double upX, double upY) {
        double[] run = BntBeltSolver.tangent(xs[from], ys[from], sides[from] * radii[from],
            xs[to], ys[to], sides[to] * radii[to]);
        return run != null && (run[1] * upX + run[2] * upY) / radii[from] < UNDERSIDE;
    }

    private static void dropGrazes(double[] xs, double[] ys, double[] radii, int[] sides, List<Integer> owners, double upX, double upY) {
        for (int position = 0; position < owners.size() && owners.size() > 2; position++) {
            int size = owners.size();
            int node = owners.get(position);
            int previous = owners.get((position - 1 + size) % size);
            int next = owners.get((position + 1) % size);
            if (previous == next || underside(xs, ys, radii, sides, previous, next, upX, upY)
                || owners.indexOf(node) == owners.lastIndexOf(node)) {
                continue;
            }
            if (clearance(xs, ys, radii, sides, previous, next, node) < CLIP_TOLERANCE) {
                owners.remove(position--);
            }
        }
    }

    private static double poke(double[] xs, double[] ys, double[] radii, int[] sequence, int node) {
        double poke = Double.NEGATIVE_INFINITY;
        for (int step = 0; step < POKE_DIRECTIONS; step++) {
            double angle = Math.PI * 2.0 * step / POKE_DIRECTIONS;
            poke = Math.max(poke, excess(xs, ys, radii, sequence, node, Math.cos(angle), Math.sin(angle)));
        }
        for (int other : sequence) {
            double dx = xs[node] - xs[other];
            double dy = ys[node] - ys[other];
            double distance = Math.hypot(dx, dy);
            if (distance > 1.0E-6) {
                poke = Math.max(poke, excess(xs, ys, radii, sequence, node, dx / distance, dy / distance));
            }
        }
        return poke;
    }

    private static double excess(double[] xs, double[] ys, double[] radii, int[] sequence, int node, double ux, double uy) {
        double best = Double.NEGATIVE_INFINITY;
        for (int other : sequence) {
            best = Math.max(best, xs[other] * ux + ys[other] * uy + radii[other]);
        }
        return xs[node] * ux + ys[node] * uy + radii[node] - best;
    }
}
