package dev.qwxon.bitsntracks.compat;

import edn.lakeopossmc.drivebysable.compat.CableRedstoneCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

public final class BntDriveBySable {
    private static final boolean LOADED = ModList.get().isLoaded("drivebysable");

    private BntDriveBySable() {
    }

    public static boolean loaded() {
        return LOADED;
    }

    public static int cable(Level level, BlockPos pos) {
        return LOADED && !level.isClientSide ? Cables.anyFace(level, pos) : 0;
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
