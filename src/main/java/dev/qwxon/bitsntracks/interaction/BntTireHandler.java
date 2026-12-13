package dev.qwxon.bitsntracks.interaction;

import com.kipti.bnb.content.kinetics.cogwheel_chain.types.CogwheelChainType;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import dev.qwxon.bitsntracks.content.BntCogwheels;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntTires;
import dev.qwxon.bitsntracks.index.BitsNTracksAdvancements;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class BntTireHandler {
    private BntTireHandler() {
    }

    public static void wrapFromClient(Player player, BntTirePayload payload) {
        if (player == null) {
            return;
        }
        Level level = player.level();
        BlockPos pos = payload.pos();
        ItemStack held = player.getItemInHand(payload.offhand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (level.isClientSide || !level.isLoaded(pos) || held.isEmpty() || !BntCogwheels.isOwnCogwheel(level, pos)
            || !BntReach.block(level, player, pos)) {
            return;
        }
        CogwheelChainType type = CogwheelChainType.COGWHEEL_TYPE_BY_ITEM.get(held.getItem());
        if (BntTires.refusal(level, pos, type) != null
            || !player.hasInfiniteMaterials() && !ChainConveyorBlockEntity.getChainsFromInventory(player, held, 1, true)) {
            BntToolSounds.refuse(player);
            return;
        }
        ItemStack taken = held.copyWithCount(1);
        if (!player.hasInfiniteMaterials()) {
            ChainConveyorBlockEntity.getChainsFromInventory(player, held, 1, false);
        }
        if (BntTires.wrap(level, pos, taken.getItem())) {
            BitsNTracksAdvancements.TRACK.award(player);
        } else if (!player.hasInfiniteMaterials()) {
            player.getInventory().placeItemBackInInventory(taken);
        }
    }
}
