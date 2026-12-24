package dev.qwxon.bitsntracks.interaction;

import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviour;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.qwxon.bitsntracks.access.KineticBlockEntityPhysicsAccess;
import dev.qwxon.bitsntracks.content.BntCogwheelPairing;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlock;
import dev.qwxon.bitsntracks.content.BntLeverMode;
import dev.qwxon.bitsntracks.content.CogAlignmentLeverItem;
import dev.qwxon.bitsntracks.content.BntCogwheels;
import dev.qwxon.bitsntracks.content.BntWheelMounts;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltRefit;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainEngagement;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChains;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntGrousers;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntTires;
import dev.qwxon.bitsntracks.index.BitsNTracksAdvancements;
import dev.qwxon.bitsntracks.index.BitsNTracksItems;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.neoforged.neoforge.event.level.BlockEvent.BreakEvent;

@EventBusSubscriber
public class BntCogwheelInteraction {
    public static void alignmentModeFromClient(Player player, BntAlignmentModePayload payload) {
        if (player == null) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof CogAlignmentLeverItem) {
            CogAlignmentLeverItem.setMode(stack, BntLeverMode.byIndex(payload.mode()));
            CogAlignmentLeverItem.setWholeTrack(stack, payload.wholeTrack());
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(LeftClickBlock event) {
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        if (event.getEntity() != null && event.getItemStack().is(BitsNTracksItems.COG_ALIGNMENT_LEVER.get())
            && (BntCogwheels.isOwnCogwheel(level, pos) || BntWheelMounts.is(level, pos))) {
            event.setCanceled(true);
        }
    }

    public static boolean canTogglePhysics(Level level, BlockPos pos) {
        return BntCogwheels.isOwnCogwheel(level, pos);
    }

    public static void togglePhysics(Level level, Player player, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BntFlangedCogwheelBlock)) {
            return;
        }

        boolean newState = !state.getValue(BntFlangedCogwheelBlock.PHYSICS);
        BlockPos partnerPos = BntCogwheelPairing.partnerPos(level, pos);
        Map<BlockPos, Integer> engagementBefore = BntChainEngagement.snapshot(level, pos);
        BntFlangedCogwheelBlock.setPhysics(level, pos, newState);
        if (partnerPos != null) {
            BntFlangedCogwheelBlock.setPhysics(level, partnerPos, newState);
        }

        BntChainEngagement.refresh(level, pos, engagementBefore);
        BntBeltRefit.refit(level, pos);
        BntToolSounds.physics(level, pos, newState);
        if (newState) {
            BitsNTracksAdvancements.PHYSICS.award(player);
        }
        Component status = trackStatus(level, pos);
        if (status != null) {
            BntToolMessages.send(player, status);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BreakEvent event) {
        if (event.getPlayer() != null && event.getPlayer().getMainHandItem().is(BitsNTracksItems.COG_ALIGNMENT_LEVER.get())
            && (BntCogwheels.isOwnCogwheel(event.getLevel(), event.getPos()) || BntWheelMounts.is(event.getLevel(), event.getPos()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(RightClickBlock event) {
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        Player player = event.getEntity();
        Block block = level.getBlockState(pos).getBlock();
        boolean wrench = AllItems.WRENCH.isIn(player.getMainHandItem()) || AllItems.WRENCH.isIn(player.getOffhandItem());
        if (wrench && BntCogwheels.isOwnCogwheel(level, pos) && BntTires.wrapped(level, pos)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (!level.isClientSide && BntReach.block(level, player, pos)) {
                BntTires.strip(level, pos, player);
            }
            return;
        }
        if (!BntCogwheels.isOwnOrLegacyCogwheel(block) || !wrench
            || !(BlockEntityBehaviour.get(level, pos, CogwheelChainBehaviour.TYPE) instanceof CogwheelChainBehaviour chain)
            || !chain.isPartOfChain()) {
            return;
        }

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        BlockPos controllerPos = BntChains.controllerPos(chain);
        if (!level.isClientSide && BntReach.block(level, player, pos)
            && (controllerPos == null || !BntGrousers.strip(level, controllerPos, player))) {
            chain.destroyChain(!player.isCreative(), true);
        }
    }

    public static void routeFromClient(Player player, BntRouteSidePayload payload) {
        if (player == null) {
            return;
        }

        Level level = player.level();
        BlockPos pos = payload.pos();
        if (level.isClientSide || !level.isLoaded(pos) || !player.getMainHandItem().is(BitsNTracksItems.COG_ALIGNMENT_LEVER.get())
            || !BntReach.block(level, player, pos)) {
            return;
        }

        BlockState state = level.getBlockState(pos);
        if (!BntCogwheels.isOwnCogwheel(level, pos) || !state.hasProperty(BlockStateProperties.AXIS)
            || !(level.getBlockEntity(pos) instanceof KineticBlockEntityPhysicsAccess access)) {
            return;
        }
        Direction zone = payload.zone() < 0 || payload.zone() >= Direction.values().length
            ? null
            : Direction.values()[payload.zone()];
        int side = zone == null || zone.ordinal() == access.bnt$getTrackRouteSide() ? -1 : zone.ordinal();
        if (side >= 0) {
            BntChainEngagement.Reach reach = BntChainEngagement.routeSides(level, pos).get(zone);
            boolean met = reach == BntChainEngagement.Reach.MET;
            if (reach == null || met && access.bnt$getTrackRouteSide() < 0) {
                BntToolMessages.send(player, Component.translatable(met
                    ? "bits_n_tracks.tool_panel.message.route_met"
                    : "bits_n_tracks.tool_panel.message.route_unreachable"));
                BntToolSounds.refuse(player);
                return;
            }
            side = met ? -1 : side;
        }
        Map<BlockPos, Integer> engagementBefore = BntChainEngagement.snapshot(level, pos);
        setRouteAt(level, pos, side);
        BlockPos partnerPos = BntCogwheelPairing.partnerPos(level, pos);
        if (partnerPos != null) {
            setRouteAt(level, partnerPos, side);
        }

        BntChainEngagement.refresh(level, pos, engagementBefore);
        BntBeltRefit.refit(level, pos);
        BntToolSounds.toggle(level, pos, side >= 0);
        if (side >= 0) {
            BitsNTracksAdvancements.ROUTE.award(player);
        }
    }

    public static Component trackStatus(Level level, BlockPos pos) {
        Boolean engaged = BntChainEngagement.engagementAt(level, pos);
        if (engaged == null) {
            return null;
        }
        return Component.translatable(engaged ? "bits_n_tracks.tool_panel.message.on_track" : "bits_n_tracks.tool_panel.message.off_track");
    }

    private static void setRouteAt(Level level, BlockPos pos, int side) {
        if (level.getBlockEntity(pos) instanceof KineticBlockEntity kinetic
            && kinetic instanceof KineticBlockEntityPhysicsAccess access) {
            access.bnt$setTrackRouteSide(side);
            kinetic.setChanged();
            kinetic.sendData();
        }
    }
}
