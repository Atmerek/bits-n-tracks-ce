package dev.qwxon.bitsntracks.access;

public interface BntWheelMountAccess {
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
