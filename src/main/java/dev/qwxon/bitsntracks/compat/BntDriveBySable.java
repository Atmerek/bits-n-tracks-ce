package dev.qwxon.bitsntracks.compat;

import dev.qwxon.bitsntracks.physics.BntDebugLog;
import edn.lakeopossmc.drivebysable.compat.CableRedstoneCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

public final class BntDriveBySable {
    private static final boolean LOADED = ModList.get().isLoaded("drivebysable");
    private static boolean broken;

    private BntDriveBySable() {
    }

    public static boolean loaded() {
        return LOADED;
    }

    public static int cable(Level level, BlockPos pos) {
        if (!LOADED || broken || level.isClientSide) {
            return 0;
        }
        try {
            return Cables.anyFace(level, pos);
        } catch (LinkageError error) {
            broken = true;
            BntDebugLog.LOG.error("Drive By Sable cable braking is off: this Drive By Sable version is not supported", error);
            return 0;
        }
    }

    private static final class Cables {
        private Cables() {
        }

        static int anyFace(Level level, BlockPos pos) {
            int signal = 0;
            for (Direction face : Direction.values()) {
                signal = Math.max(signal, CableRedstoneCompat.cableSignalOnFace(level, pos, face));
            }
            return signal;
        }
    }
}
