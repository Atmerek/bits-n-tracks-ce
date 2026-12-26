package dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain;

import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviour;
import dev.qwxon.bitsntracks.content.BntCogwheels;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import dev.qwxon.bitsntracks.content.BntPaint;
import dev.qwxon.bitsntracks.interaction.BntReach;
import dev.qwxon.bitsntracks.interaction.BntTrackPaintPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public final class BntTrackPaint {
    private BntTrackPaint() {
    }

    public static int of(@Nullable BlockEntity be) {
        return be instanceof BntFlangedCogwheelBlockEntity cogwheel ? cogwheel.trackPaint() : BntPaint.NONE;
    }

    public static int at(Level level, BlockPos pos) {
        BlockPos controllerPos = BntChains.controllerPos(level, pos);
        return controllerPos == null ? BntPaint.NONE : of(level.getBlockEntity(controllerPos));
    }

    public static void write(Level level, BlockPos pos, int colour) {
        for (BlockPos nodePos : BntBeltTension.chainPositions(level, pos)) {
            if (level.getBlockEntity(nodePos) instanceof BntFlangedCogwheelBlockEntity cogwheel && cogwheel.trackPaint() != colour) {
                cogwheel.setTrackPaint(colour);
            }
        }
    }

    public static void destroyed(CogwheelChainBehaviour behaviour) {
        Level level = behaviour.getLevel();
        BlockPos controllerPos = BntChains.controllerPos(behaviour);
        if (level != null && !level.isClientSide && controllerPos != null && BntChains.chainAt(level, controllerPos) != null) {
            write(level, controllerPos, BntPaint.NONE);
        }
    }

    public static void applyFromClient(Player player, BntTrackPaintPayload payload) {
        if (player == null) {
            return;
        }
        Level level = player.level();
        BlockPos controllerPos = payload.controllerPos();
        ItemStack held = player.getMainHandItem();
        if (level.isClientSide || !level.isLoaded(controllerPos) || !BntCogwheels.isOwnChain(level, controllerPos)
            || !BntReach.track(level, player, controllerPos) || !BntPaint.handles(held)) {
            return;
        }
        int colour = BntPaint.colour(held);
        if (at(level, controllerPos) == colour) {
            return;
        }
        write(level, controllerPos, colour);
        BntPaint.spend(held, level, controllerPos, player, InteractionHand.MAIN_HAND);
    }

    @Nullable
    public static ItemInteractionResult applyToTire(
        ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit
    ) {
        BntFlangedCogwheelBlockEntity owner = BntTires.owner(level, pos);
        if (owner == null || hit.getDirection().getAxis() == owner.getBlockState().getValue(BlockStateProperties.AXIS)) {
            return null;
        }
        int colour = BntPaint.colour(stack);
        if (owner.trackPaint() == colour) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (!BntReach.block(level, player, pos)) {
            return ItemInteractionResult.CONSUME;
        }
        owner.setTrackPaint(colour);
        BntPaint.spend(stack, level, pos, player, hand);
        return ItemInteractionResult.SUCCESS;
    }
}
