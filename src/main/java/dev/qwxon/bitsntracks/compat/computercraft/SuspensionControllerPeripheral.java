package dev.qwxon.bitsntracks.compat.computercraft;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dev.qwxon.bitsntracks.content.suspension.BntSuspensionControllerBlockEntity;
import dev.qwxon.bitsntracks.content.suspension.BntSuspensionControllerBlockEntity.Channel;
import org.jetbrains.annotations.Nullable;

public final class SuspensionControllerPeripheral implements IPeripheral {
    private final BntSuspensionControllerBlockEntity controller;

    public SuspensionControllerPeripheral(BntSuspensionControllerBlockEntity controller) {
        this.controller = controller;
    }

    @Override
    public String getType() {
        return "suspension_controller";
    }

    @Override
    public Object getTarget() {
        return this.controller;
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof SuspensionControllerPeripheral peripheral && peripheral.controller == this.controller;
    }

    @Override
    public void detach(IComputerAccess computer) {
        this.controller.releaseProgram(computer);
    }

    @LuaFunction
    public double getHeight() {
        return this.controller.actuator(Channel.HEIGHT);
    }

    @LuaFunction
    public double getPitch() {
        return this.controller.actuator(Channel.PITCH);
    }

    @LuaFunction
    public double getRoll() {
        return this.controller.actuator(Channel.ROLL);
    }

    @LuaFunction("getTarget")
    public MethodResult targets() {
        return MethodResult.of(
            (double)this.controller.value(Channel.HEIGHT),
            (double)this.controller.value(Channel.PITCH),
            (double)this.controller.value(Channel.ROLL));
    }

    @LuaFunction
    public void setHeight(IComputerAccess computer, double value) throws LuaException {
        this.controller.program(computer, Channel.HEIGHT, BntPeripherals.finite(value));
    }

    @LuaFunction
    public void setPitch(IComputerAccess computer, double value) throws LuaException {
        this.controller.program(computer, Channel.PITCH, BntPeripherals.finite(value));
    }

    @LuaFunction
    public void setRoll(IComputerAccess computer, double value) throws LuaException {
        this.controller.program(computer, Channel.ROLL, BntPeripherals.finite(value));
    }

    @LuaFunction
    public void release(IComputerAccess computer) {
        this.controller.releaseProgram(computer);
    }

    @LuaFunction
    public boolean isMoving() {
        return this.controller.isAdjusting();
    }
}
