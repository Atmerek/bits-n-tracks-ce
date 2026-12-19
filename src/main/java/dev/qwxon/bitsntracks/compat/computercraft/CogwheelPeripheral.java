package dev.qwxon.bitsntracks.compat.computercraft;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dev.qwxon.bitsntracks.content.BntCogwheelPairing;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChains;
import dev.qwxon.bitsntracks.content.suspension.BntSuspension;
import dev.qwxon.bitsntracks.interaction.BntTuningHandler;
import dev.qwxon.bitsntracks.physics.BntTuning;
import dev.ryanhcode.sable.Sable;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

public final class CogwheelPeripheral implements IPeripheral {
    private final BntFlangedCogwheelBlockEntity cogwheel;

    public CogwheelPeripheral(BntFlangedCogwheelBlockEntity cogwheel) {
        this.cogwheel = cogwheel;
    }

    @Override
    public String getType() {
        return "flanged_cogwheel";
    }

    @Override
    public Object getTarget() {
        return this.cogwheel;
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof CogwheelPeripheral peripheral && peripheral.cogwheel == this.cogwheel;
    }

    @Override
    public void detach(IComputerAccess computer) {
        this.cogwheel.releaseProgram(computer);
    }

    @LuaFunction
    public float getSpeed() {
        return this.cogwheel.getSpeed();
    }

    @LuaFunction
    public double getStress() {
        return this.cogwheel.stressCharge();
    }

    @LuaFunction
    public int getBrake() {
        return this.cogwheel.transmissionSignal();
    }

    @LuaFunction
    public void setBrake(IComputerAccess computer, int signal) {
        this.cogwheel.programBrake(computer, signal);
    }

    @LuaFunction(mainThread = true)
    public boolean isInTrack() {
        return BntChains.controllerPos(BntCogwheelPairing.beltTwin(this.cogwheel)) != null;
    }

    @LuaFunction(mainThread = true)
    public boolean isOnGround() {
        return this.cogwheel.bnt$isPhysicsEnabled() && !this.cogwheel.bnt$isLiftedUp() && Sable.HELPER.getContaining(this.cogwheel) != null;
    }

    @LuaFunction(mainThread = true)
    public boolean hasSuspension() {
        return BntSuspension.hasPiece(this.cogwheel);
    }

    @LuaFunction(mainThread = true)
    public double getTravel() throws LuaException {
        this.requireSuspension();
        return -this.cogwheel.bnt$getExtension();
    }

    @LuaFunction(mainThread = true)
    public MethodResult getTravelRange() throws LuaException {
        this.requireSuspension();
        BntSuspension.Arm arm = BntSuspension.arm(this.cogwheel);
        double travel = BntSuspension.travel(this.cogwheel);
        return MethodResult.of(-arm.downTravel(travel), arm.upTravel(travel));
    }

    @LuaFunction(mainThread = true)
    public int getTuning(String setting) throws LuaException {
        this.requireSuspension();
        return this.cogwheel.bnt$getTuning(setting(setting));
    }

    @LuaFunction(mainThread = true)
    public void setTuning(String setting, int level, Optional<Boolean> wholeTrack) throws LuaException {
        this.requireSuspension();
        BntTuning tuning = setting(setting);
        int value = BntTuning.clamp(level);
        boolean track = wholeTrack.orElse(false);
        if (track || this.cogwheel.bnt$getTuning(tuning) != value) {
            BntTuningHandler.tune(this.cogwheel.getLevel(), this.cogwheel.getBlockPos(), tuning, value, track);
        }
    }

    private void requireSuspension() throws LuaException {
        if (!BntSuspension.hasPiece(this.cogwheel)) {
            throw new LuaException("this cogwheel has no Suspension Piece");
        }
    }

    private static BntTuning setting(String name) throws LuaException {
        return switch (name) {
            case "stiffness" -> BntTuning.STIFFNESS;
            case "damping" -> BntTuning.DAMPING;
            case "travel" -> BntTuning.TRAVEL;
            case "strength" -> BntTuning.SUPPORT;
            default -> throw new LuaException("unknown setting '" + name + "', expected stiffness, damping, travel or strength");
        };
    }
}
