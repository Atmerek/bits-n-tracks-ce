package dev.qwxon.bitsntracks.interaction;

import dev.qwxon.bitsntracks.compat.BntClaims;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltTension;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class BntReach {
    private static final double MARGIN = 3.0;

    private BntReach() {
    }

    public static boolean block(Level level, Player player, BlockPos pos) {
        return near(level, player, pos) && BntClaims.mayEdit(level, player, pos, true);
    }

    public static boolean mayUse(Level level, Player player, BlockPos pos) {
        return open(level, player, pos) && BntClaims.mayEdit(level, player, pos, true);
    }

    private static boolean near(Level level, Player player, BlockPos pos) {
        double reach = player.blockInteractionRange() + MARGIN;
        return player.getEyePosition().distanceToSqr(inWorld(level, pos)) <= reach * reach && player.mayBuild() && open(level, player, pos);
    }

    private static boolean open(Level level, Player player, BlockPos pos) {
        return level.mayInteract(player, BlockPos.containing(inWorld(level, pos)));
    }

    private static Vec3 inWorld(Level level, BlockPos pos) {
        Vec3 centre = Vec3.atCenterOf(pos);
        SubLevel subLevel = Sable.HELPER.getContaining(level, centre);
        return subLevel == null ? centre : subLevel.logicalPose().transformPosition(centre);
    }

    public static boolean track(Level level, Player player, BlockPos controller) {
        for (BlockPos pos : BntBeltTension.chainPositions(level, controller)) {
            if (near(level, player, pos) && BntClaims.mayEdit(level, player, pos, false)) {
                return true;
            }
        }
        return false;
    }
}
