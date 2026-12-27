package dev.qwxon.bitsntracks.content.conveyor;

import net.minecraft.nbt.CompoundTag;

public final class BntLiftState {
    private static final String PHASE = "BntCleatPhase";
    private static final String SPIN = "BntSpin";
    private static final String STALLED = "BntStalled";

    public float phase;
    public int spin;
    public boolean stalled;
    public float moved;
    public float drift;
    public float run = Float.NaN;
    public float anchor;

    public void copy(BntLiftState other) {
        phase = other.phase;
        spin = other.spin;
        stalled = other.stalled;
    }

    public void write(CompoundTag tag) {
        tag.putFloat(PHASE, phase);
        tag.putInt(SPIN, spin);
        tag.putBoolean(STALLED, stalled);
    }

    public void read(CompoundTag tag) {
        phase = tag.getFloat(PHASE);
        spin = tag.getInt(SPIN);
        stalled = tag.getBoolean(STALLED);
    }
}
