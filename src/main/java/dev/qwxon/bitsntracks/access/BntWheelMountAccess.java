package dev.qwxon.bitsntracks.access;

import dev.qwxon.bitsntracks.physics.BntTuning;

public interface BntWheelMountAccess {
    int bnt$getMountTuning(BntTuning setting);

    void bnt$setMountTuning(BntTuning setting, int level);

    float bnt$getWheelOut();

    float bnt$getWheelUp();

    float bnt$getWheelAcross();

    void bnt$setWheelOffset(float out, float up, float across);

    boolean bnt$isSpringHidden();

    void bnt$setSpringHidden(boolean hidden);

    int bnt$getSteeringLeft();

    int bnt$getSteeringRight();

    double bnt$getLerpedYaw(float partialTicks);
}
