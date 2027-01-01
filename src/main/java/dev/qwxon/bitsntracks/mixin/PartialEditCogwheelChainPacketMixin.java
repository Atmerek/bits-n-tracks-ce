package dev.qwxon.bitsntracks.mixin;

import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviour;
import com.kipti.bnb.content.kinetics.cogwheel_chain.edit.CogwheelChainPartialEditInsertionPlanner;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.segment.CogwheelChainSegment;
import com.kipti.bnb.network.packets.from_client.PartialEditCogwheelChainPacket;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import dev.qwxon.bitsntracks.access.BntChainGeometryRefresh;
import dev.qwxon.bitsntracks.compat.BntClaims;
import dev.qwxon.bitsntracks.content.BntCogwheels;
import dev.qwxon.bitsntracks.content.BntPaint;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainEdit;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainGeometry;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChains;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntTrackPaint;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(
    value = {PartialEditCogwheelChainPacket.class},
    remap = false
)
public abstract class PartialEditCogwheelChainPacketMixin {
    @Redirect(
        method = {"resolveEditContext"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/kipti/bnb/content/kinetics/cogwheel_chain/edit/CogwheelChainPartialEditInsertionPlanner;resolveBetweenNodesSegment(Lcom/kipti/bnb/content/kinetics/cogwheel_chain/graph/CogwheelChain;I)Lcom/kipti/bnb/content/kinetics/cogwheel_chain/segment/CogwheelChainSegment;"
        )
    )
    private CogwheelChainSegment bnt$resolveRunForNode(CogwheelChain chain, int nodeIndex) {
        if (!(chain instanceof BntChainGeometryRefresh own) || !own.bnt$isOwn()) {
            return CogwheelChainPartialEditInsertionPlanner.resolveBetweenNodesSegment(chain, nodeIndex);
        }
        return BntChainEdit.segmentForNodeIndex(
            chain, nodeIndex, ((PartialEditCogwheelChainPacket)(Object)this).chainPosition());
    }

    @WrapMethod(
        method = "handle"
    )
    private void bnt$withPlacementLevel(ServerPlayer player, Operation<Void> original) {
        Level level = player.level();
        BlockPos controllerPos = ((PartialEditCogwheelChainPacket)(Object)this).controllerPos();
        boolean own = level.isLoaded(controllerPos) && level.getBlockEntity(controllerPos) instanceof SmartBlockEntity smart
            && smart.getBehaviour(CogwheelChainBehaviour.TYPE) instanceof CogwheelChainBehaviour behaviour
            && behaviour.getControlledChain() instanceof BntChainGeometryRefresh chain
            && (chain.bnt$isOwn() || BntCogwheels.isOwnChain(level, controllerPos));
        int paint = own ? BntTrackPaint.at(level, controllerPos) : BntPaint.NONE;
        BlockPos newPos = ((PartialEditCogwheelChainPacket)(Object)this).newCogwheelPos();
        if (own && level.isLoaded(newPos)
            && (!BntClaims.mayEdit(level, player, controllerPos, true) || !BntClaims.mayEdit(level, player, newPos, true))) {
            return;
        }
        BlockState before = level.isLoaded(newPos) ? level.getBlockState(newPos) : null;
        InteractionHand hand = InteractionHand.values()[Mth.clamp(((PartialEditCogwheelChainPacket)(Object)this).hand(), 0, 1)];
        ItemStack held = player.getItemInHand(hand).copy();
        BntCogwheels.setPlacementLevel(level);
        boolean previous = BntChainGeometry.beginOwn(own);
        try {
            original.call(player);
            if (before != null && !BntCogwheels.isOwnCogwheel(before)) {
                bnt$finishPlacement(level, newPos, player, held);
            }
            if (paint != BntPaint.NONE) {
                BntTrackPaint.write(level, controllerPos, paint);
            }
        } finally {
            BntChainGeometry.endOwn(previous);
            BntCogwheels.setPlacementLevel(null);
        }
    }

    @Unique
    private static void bnt$finishPlacement(Level level, BlockPos pos, ServerPlayer player, ItemStack held) {
        BlockState state = level.getBlockState(pos);
        if (!BntCogwheels.isOwnCogwheel(state) || !(level.getBlockEntity(pos) instanceof SmartBlockEntity cogwheel)
            || BntChains.controllerPos(cogwheel) == null) {
            return;
        }
        cogwheel.applyComponentsFromItemStack(held);
        cogwheel.setChanged();
        cogwheel.sendData();
        state.getBlock().setPlacedBy(level, pos, state, player, held);
    }
}
