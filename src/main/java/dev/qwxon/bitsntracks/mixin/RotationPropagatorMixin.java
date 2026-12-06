package dev.qwxon.bitsntracks.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.RotationPropagator;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainEngagement;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChains;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainStops;
import dev.qwxon.bitsntracks.physics.BntTransmission;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({RotationPropagator.class})
public class RotationPropagatorMixin {
    @Unique
    private static final ThreadLocal<Map<KineticBlockEntity, Integer>> bnt$onStack = ThreadLocal.withInitial(IdentityHashMap::new);

    @Inject(
        method = {"getRotationSpeedModifier(Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;)F"},
        at = {@At("HEAD")},
        cancellable = true,
        remap = false
    )
    private static void bnt$interceptGetRotationSpeedModifier(KineticBlockEntity from, KineticBlockEntity to, CallbackInfoReturnable<Float> cir) {
        if (BntChainEngagement.sharesShaft(from, to)) {
            return;
        }
        if (BntChainEngagement.sharesChain(from, to)) {
            if (!BntChainEngagement.isEngaged(BntChains.behaviour(from)) || !BntChainEngagement.isEngaged(BntChains.behaviour(to))) {
                cir.setReturnValue(0.0F);
            }
            return;
        }
        if (BntChainEngagement.cutOffFromNeighbour(from, to) || BntChainEngagement.meshingWouldFightChain(from, to)) {
            cir.setReturnValue(0.0F);
        }
    }

    @Inject(
        method = {"getRotationSpeedModifier(Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;)F"},
        at = {@At("RETURN")},
        cancellable = true,
        remap = false
    )
    private static void bnt$transmission(KineticBlockEntity from, KineticBlockEntity to, CallbackInfoReturnable<Float> cir) {
        float modifier = cir.getReturnValue();
        if (modifier != 0.0F) {
            float scaled = BntTransmission.scale(from, to, modifier);
            if (scaled != modifier) {
                cir.setReturnValue(scaled);
            }
        }
    }

    @WrapOperation(
        method = {"propagateNewSource(Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;)V"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;destroyBlock(Lnet/minecraft/core/BlockPos;Z)Z",
            ordinal = 0
        ),
        require = 0,
        remap = false
    )
    private static boolean bnt$delayOverspeedBreak(Level level, BlockPos pos, boolean drop, Operation<Boolean> original) {
        if (level.getBlockEntity(pos) instanceof KineticBlockEntity kinetic && BntChainStops.overspeed(level, kinetic)) {
            return false;
        }
        return original.call(level, pos, drop);
    }

    @ModifyExpressionValue(
        method = {"propagateNewSource(Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;)V"},
        at = @At(
            value = "INVOKE",
            target = "Ljava/lang/Integer;intValue()I"
        ),
        require = 0,
        remap = false
    )
    private static int bnt$overspeedLimit(int limit, @Local(argsOnly = true) KineticBlockEntity current) {
        return BntChainStops.speedLimit(current, limit);
    }

    @WrapOperation(
        method = {"propagateNewSource(Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;)V"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/simibubi/create/content/kinetics/RotationPropagator;getConveyedSpeed(Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;)F"
        ),
        require = 0,
        remap = false
    )
    private static float bnt$settleConveyed(KineticBlockEntity from, KineticBlockEntity to, Operation<Float> original) {
        return BntChainEngagement.settleConveyed(from, to, original.call(from, to));
    }

    @WrapOperation(
        method = {"propagateNewSource(Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;)V"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/simibubi/create/content/kinetics/RotationPropagator;propagateNewSource(Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;)V"
        ),
        require = 0,
        remap = false
    )
    private static void bnt$cutRunawayResourcing(KineticBlockEntity next, Operation<Void> original) {
        Map<KineticBlockEntity, Integer> onStack = bnt$onStack.get();
        int entries = onStack.merge(next, 1, Integer::sum);
        try {
            if (entries > BntChainStops.RUNAWAY_REENTRIES) {
                BntChainStops.runaway(next.getLevel(), next);
                return;
            }
            original.call(next);
        } finally {
            if (entries == 1) {
                onStack.remove(next);
            } else {
                onStack.put(next, entries - 1);
            }
        }
    }
}
