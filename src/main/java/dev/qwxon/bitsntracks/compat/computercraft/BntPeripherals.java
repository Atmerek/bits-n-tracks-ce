package dev.qwxon.bitsntracks.compat.computercraft;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import dev.qwxon.bitsntracks.index.BitsNTracksBlockEntityTypes;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class BntPeripherals {
    private BntPeripherals() {
    }

    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(PeripheralCapability.get(), BitsNTracksBlockEntityTypes.SIMPLE_KINETIC.get(),
            (cogwheel, side) -> new CogwheelPeripheral(cogwheel));
        event.registerBlockEntity(PeripheralCapability.get(), BitsNTracksBlockEntityTypes.SUSPENSION_CONTROLLER.get(),
            (controller, side) -> new SuspensionControllerPeripheral(controller));
    }

    static double finite(double value) throws LuaException {
        if (!Double.isFinite(value)) {
            throw new LuaException("number expected, got " + (Double.isNaN(value) ? "nan" : "inf"));
        }
        return value;
    }
}
