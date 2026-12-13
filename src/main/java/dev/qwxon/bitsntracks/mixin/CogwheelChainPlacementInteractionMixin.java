package dev.qwxon.bitsntracks.mixin;

import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChainCandidate;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PlacingCogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.placement.ChainInteractionFailedException;
import com.kipti.bnb.content.kinetics.cogwheel_chain.placement.CogwheelChainPlacementInteraction;
import com.kipti.bnb.content.kinetics.cogwheel_chain.types.CogwheelChainType;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.kinetics.simpleRelays.CogWheelBlock;
import dev.qwxon.bitsntracks.content.BntCogwheels;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntTires;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.types.BntCogwheelChainTypes;
import dev.qwxon.bitsntracks.interaction.BntTirePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
    value = {CogwheelChainPlacementInteraction.class},
    remap = false
)
public abstract class CogwheelChainPlacementInteractionMixin {
    @Shadow
    private static PlacingCogwheelChain currentBuildingChain;

    @Inject(
        method = {"onRightClick"},
        at = {@At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;displayClientMessage(Lnet/minecraft/network/chat/Component;Z)V"
        )},
        cancellable = true
    )
    private static void bnt$leaveOtherBlocksAlone(InteractionKeyMappingTriggered event, CallbackInfoReturnable<Boolean> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (currentBuildingChain == null && mc.level != null && mc.hitResult instanceof BlockHitResult hit
            && !(mc.level.getBlockState(hit.getBlockPos()).getBlock() instanceof CogWheelBlock)) {
            cir.setReturnValue(false);
        }
    }

    @WrapMethod(
        method = "rightClickForChain"
    )
    private static void bnt$aroundRightClickForChain(
        InteractionKeyMappingTriggered event,
        ClientLevel level,
        BlockPos hitPos,
        BlockState targetedState,
        CogwheelChainCandidate targetedCandidate,
        CogwheelChainType heldChainType,
        ItemStack chainItemInHand,
        LocalPlayer player,
        Operation<Void> original
    ) {
        String refused = BntCogwheelChainTypes.refusal(heldChainType, level, hitPos, targetedState);
        if (refused != null) {
            player.displayClientMessage(new ChainInteractionFailedException(refused).getComponent(), true);
            return;
        }
        if (bnt$wrapsTire(level, hitPos, targetedState, heldChainType, chainItemInHand, player)) {
            return;
        }

        BntCogwheels.setPlacementLevel(level);

        try {
            original.call(event, level, hitPos, targetedState, targetedCandidate, heldChainType, chainItemInHand, player);
        } finally {
            BntCogwheels.setPlacementLevel(null);
        }
    }

    @Unique
    private static boolean bnt$wrapsTire(
        ClientLevel level, BlockPos hitPos, BlockState targetedState, CogwheelChainType type, ItemStack chainItemInHand, LocalPlayer player
    ) {
        PlacingCogwheelChain chain = currentBuildingChain;
        if (chain == null || chain.getSize() != 1 || !chain.getLastNode().pos().equals(hitPos)
            || !level.dimension().equals(CogwheelChainPlacementInteraction.getCurrentChainLevel()) || !BntCogwheels.isOwnCogwheel(targetedState)) {
            return false;
        }
        CogwheelChainPlacementInteraction.clearPlacingChain();
        String refused = BntTires.refusal(level, hitPos, type);
        if (refused != null) {
            player.displayClientMessage(new ChainInteractionFailedException(refused).getComponent(), true);
            return true;
        }
        boolean offhand = chainItemInHand != player.getMainHandItem();
        PacketDistributor.sendToServer(new BntTirePayload(hitPos, offhand));
        player.swing(offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        return true;
    }
}
