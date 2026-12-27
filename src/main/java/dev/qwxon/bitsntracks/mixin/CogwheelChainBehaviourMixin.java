package dev.qwxon.bitsntracks.mixin;

import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviour;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PathedCogwheelNode;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import dev.qwxon.bitsntracks.access.BntChainGeometryRefresh;
import dev.qwxon.bitsntracks.access.BntChainRenderAccess;
import dev.qwxon.bitsntracks.access.TrackModelBehaviourAccess;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import dev.qwxon.bitsntracks.content.BntVisualized;
import dev.qwxon.bitsntracks.content.BntCogwheels;
import dev.qwxon.bitsntracks.content.BntPaint;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltLinks;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainEngagement;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChains;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntGrousers;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntTrackPaint;
import dev.qwxon.bitsntracks.physics.CogwheelSizeHelper;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.BlockEvent.BreakEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
    value = {CogwheelChainBehaviour.class},
    remap = false
)
public abstract class CogwheelChainBehaviourMixin implements TrackModelBehaviourAccess, BntChainRenderAccess {
    @Unique
    private boolean bnt$controlsChain;

    @Unique
    private volatile int bnt$renderDecision = -1;

    @Unique
    private volatile boolean bnt$renderRefreshQueued;

    @Unique
    private volatile long bnt$decisionTick = Long.MIN_VALUE;

    @Override
    public int bnt$renderDecision() {
        return this.bnt$renderDecision;
    }

    @Override
    public void bnt$setRenderDecision(int decision) {
        this.bnt$renderDecision = decision;
    }

    @Override
    public long bnt$decisionTick() {
        return this.bnt$decisionTick;
    }

    @Override
    public void bnt$setDecisionTick(long tick) {
        this.bnt$decisionTick = tick;
    }

    @Override
    public boolean bnt$queueRenderRefresh() {
        if (this.bnt$renderRefreshQueued) {
            return false;
        }
        this.bnt$renderRefreshQueued = true;
        return true;
    }

    @Override
    public void bnt$renderRefreshDone() {
        this.bnt$renderRefreshQueued = false;
    }

    @Override
    public boolean bnt$isTrackModel() {
        CogwheelChainBehaviour self = (CogwheelChainBehaviour)(Object)this;
        Level level = self.getLevel();
        BlockPos controllerPos = BntChains.controllerPos(self);
        return level != null && controllerPos != null
            && BntChains.chainOf(self) instanceof BntChainGeometryRefresh chain && chain.bnt$claim(level, controllerPos);
    }

    @Inject(
        method = {"remove"},
        at = {@At("HEAD")},
        cancellable = true,
        remap = false
    )
    private void bnt$preventDestroyOnSwap(CallbackInfo ci) {
        if (BntCogwheels.isSuppressingChainDestroy()) {
            ci.cancel();
        }
    }

    @Inject(
        method = {"destroyChain"},
        at = {@At("HEAD")}
    )
    private void bnt$dropGrousers(boolean drop, boolean effects, CallbackInfoReturnable<ItemStack> cir) {
        BntGrousers.destroyed((CogwheelChainBehaviour)(Object)this);
        BntTrackPaint.destroyed((CogwheelChainBehaviour)(Object)this);
    }

    @WrapMethod(method = "tryReplaceWithResidualChain")
    private boolean bnt$keepTrackPaint(boolean isCreative, Operation<Boolean> original) {
        CogwheelChainBehaviour self = (CogwheelChainBehaviour)(Object)this;
        Level level = self.getLevel();
        BlockPos controllerPos = BntChains.controllerPos(self);
        int paint = level == null || controllerPos == null ? BntPaint.NONE : BntTrackPaint.at(level, controllerPos);
        List<BlockPos> remaining = new ArrayList<>();
        if (paint != BntPaint.NONE) {
            for (PathedCogwheelNode node : BntChains.nodes(level, controllerPos)) {
                BlockPos nodePos = controllerPos.offset(node.localPos());
                if (!nodePos.equals(self.getPos())) {
                    remaining.add(nodePos);
                }
            }
        }
        boolean replaced = original.call(isCreative);
        if (replaced && !remaining.isEmpty()) {
            BntTrackPaint.write(level, remaining.get(0), paint);
        }
        return replaced;
    }

    @Inject(
        method = {"onBlockBroken"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void bnt$preventBreakOnSwap(BreakEvent event, CallbackInfo ci) {
        if (BntCogwheels.isSuppressingChainDestroy()) {
            ci.cancel();
        }
    }

    @Inject(
        method = {"propagateRotationTo"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void bnt$blockDisengagedCogwheels(KineticBlockEntity target, BlockState stateFrom, BlockState stateTo, BlockPos diff,
                                              boolean connectedViaAxes, boolean connectedViaCogs, CallbackInfoReturnable<Float> cir) {
        CogwheelChainBehaviour self = (CogwheelChainBehaviour)(Object)this;
        if (!bnt$isEngaged(self)) {
            cir.setReturnValue(0.0F);
            return;
        }

        if (target instanceof SmartBlockEntity smartBe
            && smartBe.getBehaviour(CogwheelChainBehaviour.TYPE) instanceof CogwheelChainBehaviour targetBehaviour
            && !bnt$isEngaged(targetBehaviour)) {
            cir.setReturnValue(0.0F);
        }
    }

    @Inject(
        method = {"propagateRotationTo"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void bnt$rejectUnusableRatio(KineticBlockEntity target, BlockState stateFrom, BlockState stateTo, BlockPos diff,
                                         boolean connectedViaAxes, boolean connectedViaCogs, CallbackInfoReturnable<Float> cir) {
        if (!Float.isFinite(cir.getReturnValueF())) {
            cir.setReturnValue(0.0F);
        }
    }

    @Inject(
        method = {"getChainRotationFactor"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void bnt$sizeRotationFactor(CallbackInfoReturnable<Float> cir) {
        float factor = cir.getReturnValueF();
        BlockEntity be = ((CogwheelChainBehaviour)(Object)this).getBlockEntity();
        if (factor == 0.0F || be == null) {
            return;
        }
        Block block = be.getBlockState().getBlock();
        if (CogwheelSizeHelper.sizedByBlock(block)) {
            cir.setReturnValue((float)(Math.signum(factor) * CogwheelSizeHelper.getChainRadius(block)));
        }
    }

    @Unique
    private static boolean bnt$isEngaged(CogwheelChainBehaviour behaviour) {
        return BntChainEngagement.isEngaged(behaviour);
    }

    @Inject(
        method = {"checkIntegrity"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void bnt$awaitPrintedTrack(CallbackInfo ci) {
        CogwheelChainBehaviour self = (CogwheelChainBehaviour)(Object)this;
        if (!(self.getBlockEntity() instanceof BntFlangedCogwheelBlockEntity cogwheel) || !cogwheel.awaitingTrack()) {
            return;
        }
        if (bnt$printedTrackComplete(self)) {
            cogwheel.trackSettled();
        } else {
            ci.cancel();
        }
    }

    @Unique
    private static boolean bnt$printedTrackComplete(CogwheelChainBehaviour self) {
        Level level = self.getLevel();
        BlockPos controllerPos = BntChains.controllerPos(self);
        if (level == null || controllerPos == null) {
            return true;
        }
        CogwheelChain chain = BntChains.chainAt(level, controllerPos);
        return chain != null && chain.checkIntegrity(level, controllerPos);
    }

    @Inject(
        method = {"lazyTick"},
        at = {@At("TAIL")}
    )
    private void bnt$verifyChainKinetics(CallbackInfo ci) {
        CogwheelChainBehaviour self = (CogwheelChainBehaviour)(Object)this;
        Level level = self.getLevel();
        if (level == null || level.isClientSide || !self.isController() || self.getBlockEntity() == null
            || self.getBlockEntity() instanceof BntFlangedCogwheelBlockEntity cogwheel && cogwheel.awaitingTrack()) {
            return;
        }

        if (self.getControlledChain() instanceof BntChainGeometryRefresh chain) {
            chain.bnt$verifyKinetics(level, self.getBlockEntity().getBlockPos());
            if (chain.bnt$isOwn()) {
                BntBeltLinks.latchIfUnset(level, self.getBlockEntity().getBlockPos());
            }
        }
    }

    @Inject(
        method = {"read"},
        at = {@At("RETURN")}
    )
    private void bnt$redrawNewChain(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        CogwheelChainBehaviour self = (CogwheelChainBehaviour)(Object)this;
        boolean controls = self.getControlledChain() != null;
        boolean appeared = controls && !this.bnt$controlsChain;
        this.bnt$controlsChain = controls;
        BlockEntity be = self.getBlockEntity();
        Level level = be == null ? null : be.getLevel();
        if (appeared && clientPacket && level != null && level.isClientSide && !BntVisualized.ownType(be)) {
            level.sendBlockUpdated(be.getBlockPos(), be.getBlockState(), be.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }
}
