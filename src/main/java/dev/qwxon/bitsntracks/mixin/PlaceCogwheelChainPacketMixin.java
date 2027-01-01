package dev.qwxon.bitsntracks.mixin;

import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PlacingCogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PlacingCogwheelNode;
import com.kipti.bnb.network.packets.from_client.PlaceCogwheelChainPacket;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.qwxon.bitsntracks.compat.BntClaims;
import dev.qwxon.bitsntracks.content.BntCogwheels;
import dev.qwxon.bitsntracks.content.BntPaint;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainGeometry;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChains;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntGrousers;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntTrackPaint;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.types.BntCogwheelChainTypes;
import dev.qwxon.bitsntracks.index.BitsNTracksAdvancements;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = PlaceCogwheelChainPacket.class, remap = false)
public abstract class PlaceCogwheelChainPacketMixin {
    @Shadow
    public abstract PlacingCogwheelChain worldSpacePartialChain();

    @WrapMethod(method = "handle")
    private void bnt$placeAsOwn(ServerPlayer player, Operation<Void> original) {
        Level level = player.level();
        boolean own = BntChainGeometry.ownNodes(level, this.worldSpacePartialChain().getVisitedNodes());
        if (own) {
            for (PlacingCogwheelNode node : this.worldSpacePartialChain().getVisitedNodes()) {
                if (!BntClaims.mayEdit(level, player, node.pos(), true)) {
                    return;
                }
            }
        }
        CogwheelChain before = bnt$placedChain(level);
        BntCogwheels.setPlacementLevel(level);
        boolean previous = BntChainGeometry.beginOwn(own);
        try {
            original.call(player);
        } finally {
            BntChainGeometry.endOwn(previous);
            BntCogwheels.setPlacementLevel(null);
        }
        CogwheelChain placed = bnt$placedChain(level);
        if (placed != null && placed != before) {
            BlockPos nodePos = this.worldSpacePartialChain().getVisitedNodes().get(0).pos();
            BntTrackPaint.write(level, nodePos, BntPaint.NONE);
            if (BntGrousers.at(level, nodePos) > 0) {
                BntGrousers.write(level, nodePos, 0);
            }
            bnt$award(player, placed);
        }
    }

    @Unique
    private CogwheelChain bnt$placedChain(Level level) {
        List<PlacingCogwheelNode> nodes = this.worldSpacePartialChain().getVisitedNodes();
        BlockPos controllerPos = nodes.isEmpty() || !level.isLoaded(nodes.get(0).pos()) ? null : BntChains.controllerPos(level, nodes.get(0).pos());
        return controllerPos == null || !BntCogwheels.isOwnChain(level, controllerPos) ? null : BntChains.chainAt(level, controllerPos);
    }

    @Unique
    private void bnt$award(ServerPlayer player, CogwheelChain chain) {
        BitsNTracksAdvancements.TRACK.award(player);
        if (chain.getChainType() == BntCogwheelChainTypes.INDUSTRIAL_BELT_CHAIN.get()) {
            BitsNTracksAdvancements.INDUSTRIAL_BELT.award(player);
        } else if (chain.getChainType() == BntCogwheelChainTypes.TANK_TREAD_CHAIN.get()) {
            BitsNTracksAdvancements.TANK_TREAD.award(player);
        }
    }
}
