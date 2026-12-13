package dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain;

import dev.qwxon.bitsntracks.content.BntCogwheels;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public final class BntTrackRoll {
    private BntTrackRoll() {
    }

    public static boolean applies(Level level, BlockPos pos) {
        return BntTrackPlane.onTrack(level, pos) || BntTires.wrapped(level, pos);
    }

    public static boolean rolls(Level level, BlockPos pos) {
        BntFlangedCogwheelBlockEntity tire = BntTires.owner(level, pos);
        if (tire != null) {
            return tire.trackRolls();
        }
        BlockPos controller = BntBeltTension.trackController(level, pos);
        return level.getBlockEntity(controller == null ? pos : controller) instanceof BntFlangedCogwheelBlockEntity cogwheel
            && cogwheel.trackRolls();
    }

    public static boolean toggle(Level level, BlockPos pos) {
        BntFlangedCogwheelBlockEntity tire = BntTires.owner(level, pos);
        if (tire != null) {
            tire.setTrackRolls(!tire.trackRolls());
            tire.setChanged();
            tire.sendData();
            return true;
        }
        BlockPos controller = BntBeltTension.trackController(level, pos);
        if (controller == null || !BntCogwheels.isOwnChain(level, controller)) {
            return false;
        }
        boolean rolls = !rolls(level, pos);
        for (BlockPos nodePos : BntBeltTension.chainPositions(level, pos)) {
            if (level.getBlockEntity(nodePos) instanceof BntFlangedCogwheelBlockEntity cogwheel) {
                cogwheel.setTrackRolls(rolls);
                cogwheel.setChanged();
                cogwheel.sendData();
            }
        }
        return true;
    }
}
