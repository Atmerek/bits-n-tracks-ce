package dev.qwxon.bitsntracks.compat;

import dev.ftb.mods.ftbchunks.api.FTBChunksAPI;
import dev.ftb.mods.ftbchunks.api.Protection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import xaero.pac.common.server.api.OpenPACServerAPI;

public final class BntClaims {
    private static final boolean FTB_CHUNKS = ModList.get().isLoaded("ftbchunks");
    private static final boolean OPEN_PARTIES = ModList.get().isLoaded("openpartiesandclaims");

    private BntClaims() {
    }

    public static boolean mayEdit(Level level, Player player, BlockPos pos, boolean tell) {
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return true;
        }
        return (!FTB_CHUNKS || !FtbChunks.prevents(serverPlayer, pos))
            && (!OPEN_PARTIES || !OpenParties.prevents(serverLevel, serverPlayer, pos, tell));
    }

    private static final class FtbChunks {
        static boolean prevents(ServerPlayer player, BlockPos pos) {
            FTBChunksAPI.API api = FTBChunksAPI.api();
            return api.isManagerLoaded()
                && api.getManager().shouldPreventInteraction(player, InteractionHand.MAIN_HAND, pos, Protection.EDIT_BLOCK, null);
        }
    }

    private static final class OpenParties {
        static boolean prevents(ServerLevel level, ServerPlayer player, BlockPos pos, boolean tell) {
            return OpenPACServerAPI.get(level.getServer()).getChunkProtection().onBlockInteraction(
                player, InteractionHand.MAIN_HAND, player.getMainHandItem(), level, pos, Direction.UP, true, tell, true);
        }
    }
}
