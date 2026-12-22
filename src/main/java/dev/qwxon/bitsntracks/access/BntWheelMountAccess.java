package dev.qwxon.bitsntracks.access;

import dev.qwxon.bitsntracks.physics.BntTuning;

public interface BntWheelMountAccess {
    int bnt$getMountTuning(BntTuning setting);

    void bnt$setMountTuning(BntTuning setting, int level);

    float bnt$getWheelOut();

    float bnt$getWheelUp();

    float bnt$getWheelAcross();

    void bnt$setWheelOffset(float out, float up, float across);

    boolean bnt$isWheelWhole();

    void bnt$setWheelWhole(boolean whole);

    int bnt$getHiddenParts();

    void bnt$setHiddenParts(int parts);

    int bnt$getWheelSize();

    void bnt$setWheelSize(int size);

    int bnt$getSteeringLeft();

    int bnt$getSteeringRight();

    double bnt$getLerpedYaw(float partialTicks);
}
