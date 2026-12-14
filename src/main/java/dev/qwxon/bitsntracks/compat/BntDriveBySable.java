package dev.qwxon.bitsntracks.compat;

import dev.qwxon.bitsntracks.BitsNTracks;
import edn.lakeopossmc.drivebysable.cable.CableNetworkManager;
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
            BitsNTracks.LOGGER.error("Drive By Sable cable braking is off: this Drive By Sable version is not supported", error);
            return 0;
        }
    }

    public static int cableOnFace(Level level, BlockPos pos, Direction face) {
        if (!LOADED || broken || level.isClientSide) {
            return -1;
        }
        try {
            return Cables.onFace(level, pos, face);
        } catch (LinkageError error) {
            broken = true;
            BitsNTracks.LOGGER.error("Drive By Sable cables are off: this Drive By Sable version is not supported", error);
            return -1;
        }
    }

    private static final class Cables {
        private Cables() {
        }

        static int onFace(Level level, BlockPos pos, Direction face) {
            CableNetworkManager manager = CableNetworkManager.get(level);
            int signal = manager.getSignalAt(pos, face);
            if (signal > 0) {
                return signal;
            }
            for (CableNetworkManager.IncomingConnection connection : manager.getIncoming(pos)) {
                if (connection.direction() == face) {
                    return 0;
                }
            }
            return -1;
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
