package dev.qwxon.bitsntracks.physics;

import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PathedCogwheelNode;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.compat.BntDriveBySable;
import dev.qwxon.bitsntracks.content.BntCogwheelPairing;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChains;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

public final class BntBrakes {
    public static final int MAX = 15;

    private BntBrakes() {
    }

    public static int read(Level level, BlockPos pos) {
        int signal = level.getSignal(pos.above(), Direction.UP);
        return Math.min(MAX, Math.max(signal, BntDriveBySable.cable(level, pos)));
    }

    public static int stored(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BntFlangedCogwheelBlockEntity cogwheel ? cogwheel.brakeSignal() : 0;
    }

    public static double track(Level level, KineticBlockEntity track) {
        BlockPos controllerPos = BntChains.controllerPos(track);
        if (controllerPos == null) {
            return bare(level, track.getBlockPos());
        }
        int signal = 0;
        for (PathedCogwheelNode node : BntChains.beltOrder(level, controllerPos)) {
            BlockPos nodePos = controllerPos.offset(node.localPos());
            signal = Math.max(signal, stored(level, nodePos));
            BlockPos partnerPos = BntCogwheelPairing.partnerPos(level, nodePos);
            if (partnerPos != null) {
                signal = Math.max(signal, stored(level, partnerPos));
            }
        }
        return signal / (double)MAX;
    }

    public static double bare(Level level, BlockPos pos) {
        int signal = stored(level, pos);
        BlockPos partnerPos = BntCogwheelPairing.partnerPos(level, pos);
        if (partnerPos != null) {
            signal = Math.max(signal, stored(level, partnerPos));
        }
        return signal / (double)MAX;
    }

    public static double of(KineticBlockEntity cogwheel) {
        Level level = cogwheel.getLevel();
        if (level == null) {
            return 0.0;
        }
        KineticBlockEntity track = BntCogwheelPairing.beltTwin(cogwheel);
        return BntChains.controllerPos(track) != null ? track(level, track) : bare(level, cogwheel.getBlockPos());
    }
}
