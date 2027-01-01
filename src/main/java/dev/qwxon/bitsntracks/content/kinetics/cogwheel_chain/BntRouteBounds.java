package dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

final class BntRouteBounds {
    private final double[] xs;
    private final double[] ys;
    private final double[] radii;
    private final BntBeltSolver.Clips clips;
    private final int[] rest;
    private final int node;
    private final int[] pins;
    private final double[] target;
    private final boolean[] used;
    private final boolean known;
    private final boolean[] explored;
    private final ArrayDeque<int[]> stretches = new ArrayDeque<>();
    private final double[] passing = {Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
    private int last = -1;
    private int walked;

    BntRouteBounds(double[] xs, double[] ys, double[] radii, BntBeltSolver.Clips clips, int[] rest, int node,
                   boolean[] touched, int[] pins, double[] target) {
        this.xs = xs;
        this.ys = ys;
        this.radii = radii;
        this.clips = clips;
        this.rest = rest;
        this.node = node;
        this.pins = pins;
        this.target = target;
        this.used = new boolean[rest.length];
        this.known = touched[node] && this.findUsed(touched);
        this.explored = this.known ? new boolean[clips.stretches()] : null;
    }

    private boolean findUsed(boolean[] touched) {
        boolean[] ordered = new boolean[touched.length];
        int found = 0;
        for (int at = 0; at < this.rest.length; at++) {
            int other = this.rest[at];
            this.used[at] = touched[other] && !ordered[other];
            if (this.used[at]) {
                ordered[other] = true;
                found++;
            }
        }
        for (int other = 0; other < touched.length; other++) {
            if (touched[other] && other != this.node && !ordered[other]) {
                return false;
            }
        }
        return found >= 2;
    }

    double ceiling(int at, int side) {
        if (!this.known) {
            return Double.POSITIVE_INFINITY;
        }
        for (; this.walked <= at; this.walked++) {
            if (!this.used[this.walked]) {
                continue;
            }
            if (this.last >= 0) {
                this.addStretches(this.rest[this.last], this.rest[this.walked]);
            }
            this.last = this.walked;
        }

        int before = at;
        while (!this.used[before]) {
            before = before == 0 ? this.rest.length - 1 : before - 1;
        }
        int after = (at + 1) % this.rest.length;
        while (!this.used[after]) {
            after = (after + 1) % this.rest.length;
        }
        double here = this.best(this.ends(this.rest[before], 0, side, true), this.ends(this.rest[after], 0, side, false), side);
        this.explore();
        return Math.max(here, this.passing[side > 0 ? 0 : 1]);
    }

    private void addStretches(int from, int to) {
        for (int fromSide = 1; fromSide >= -1; fromSide -= 2) {
            for (int toSide = 1; toSide >= -1; toSide -= 2) {
                if (BntBeltSolver.allowed(this.pins, from, fromSide) && BntBeltSolver.allowed(this.pins, to, toSide)) {
                    this.stretches.add(new int[]{from, fromSide, to, toSide});
                }
            }
        }
    }

    private void explore() {
        while (!this.stretches.isEmpty()) {
            int[] stretch = this.stretches.poll();
            int from = stretch[0];
            int fromSide = stretch[1];
            int to = stretch[2];
            int toSide = stretch[3];
            int id = this.clips.stretch(from, fromSide, to, toSide);
            if (this.explored[id]) {
                continue;
            }
            this.explored[id] = true;
            int hit = this.clips.deepest(from, fromSide, to, toSide);
            if (hit < 0) {
                continue;
            }
            for (int side = 1; side >= -1; side -= 2) {
                if (hit == this.node) {
                    int slot = side > 0 ? 0 : 1;
                    this.passing[slot] = Math.max(this.passing[slot],
                        this.best(this.ends(from, fromSide, side, true), this.ends(to, toSide, side, false), side));
                } else if (BntBeltSolver.allowed(this.pins, hit, side)) {
                    this.stretches.add(new int[]{from, fromSide, hit, side});
                    this.stretches.add(new int[]{hit, side, to, toSide});
                }
            }
        }
    }

    private double best(List<double[]> incoming, List<double[]> outgoing, int side) {
        double best = Double.NEGATIVE_INFINITY;
        for (double[] in : incoming) {
            for (double[] out : outgoing) {
                double[] face = BntChainGeometry.wrappedFace(in, out, side, this.radii[this.node]);
                if (face != null) {
                    best = Math.max(best, face[0] * this.target[0] + face[1] * this.target[1]);
                }
            }
        }
        return best;
    }

    private List<double[]> ends(int other, int otherSide, int side, boolean before) {
        boolean[] met = new boolean[this.xs.length * 2];
        ArrayDeque<Integer> open = new ArrayDeque<>();
        for (int end = 1; end >= -1; end -= 2) {
            if (otherSide == 0 ? BntBeltSolver.allowed(this.pins, other, end) : otherSide == end) {
                int state = other * 2 + (end > 0 ? 0 : 1);
                met[state] = true;
                open.add(state);
            }
        }

        List<double[]> ends = new ArrayList<>();
        while (!open.isEmpty()) {
            int state = open.poll();
            int at = state / 2;
            int atSide = state % 2 == 0 ? 1 : -1;
            int hit = before
                ? this.clips.deepest(at, atSide, this.node, side)
                : this.clips.deepest(this.node, side, at, atSide);
            if (hit < 0) {
                double reach = atSide * this.radii[at];
                double[] run = before
                    ? BntBeltSolver.tangent(this.xs[at], this.ys[at], reach, this.xs[this.node], this.ys[this.node], side * this.radii[this.node])
                    : BntBeltSolver.tangent(this.xs[this.node], this.ys[this.node], side * this.radii[this.node], this.xs[at], this.ys[at], reach);
                if (run != null) {
                    ends.add(run);
                }
                continue;
            }
            for (int hitSide = 1; hitSide >= -1; hitSide -= 2) {
                if (!BntBeltSolver.allowed(this.pins, hit, hitSide)) {
                    continue;
                }
                if (before) {
                    this.stretches.add(new int[]{at, atSide, hit, hitSide});
                }
                int next = hit * 2 + (hitSide > 0 ? 0 : 1);
                if (!met[next]) {
                    met[next] = true;
                    open.add(next);
                }
            }
        }
        return ends;
    }
}
