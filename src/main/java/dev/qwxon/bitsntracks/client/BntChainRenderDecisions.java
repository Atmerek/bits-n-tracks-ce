package dev.qwxon.bitsntracks.client;

import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviour;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.qwxon.bitsntracks.access.BntChainRenderAccess;
import dev.qwxon.bitsntracks.access.TrackModelBehaviourAccess;
import dev.qwxon.bitsntracks.content.BntCogwheels;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

@OnlyIn(Dist.CLIENT)
public final class BntChainRenderDecisions {
    public static final int TRACK_MODEL = 1;
    public static final int FORCE_DYNAMIC = 2;
    private static final Queue<CogwheelChainBehaviour> PENDING = new ConcurrentLinkedQueue<>();

    private BntChainRenderDecisions() {
    }

    public static int of(CogwheelChainBehaviour behaviour) {
        if (!(behaviour instanceof BntChainRenderAccess access)) {
            return 0;
        }
        int known = access.bnt$renderDecision();
        Level level = behaviour.getLevel();
        if (known >= 0 && level != null && access.bnt$decisionTick() == level.getGameTime()) {
            return known;
        }
        if (RenderSystem.isOnRenderThread()) {
            return refresh(behaviour, access);
        }
        if (access.bnt$queueRenderRefresh()) {
            PENDING.add(behaviour);
        }
        return Math.max(access.bnt$renderDecision(), 0);
    }

    public static boolean rendersDynamic(CogwheelChainBehaviour behaviour) {
        return rendersDynamic(behaviour, of(behaviour));
    }

    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        CogwheelChainBehaviour behaviour;
        while ((behaviour = PENDING.poll()) != null) {
            if (behaviour instanceof BntChainRenderAccess access) {
                access.bnt$renderRefreshDone();
                refresh(behaviour, access);
            }
        }
    }

    private static int refresh(CogwheelChainBehaviour behaviour, BntChainRenderAccess access) {
        int previous = Math.max(access.bnt$renderDecision(), 0);
        BlockEntity be = behaviour.getBlockEntity();
        Level level = be == null ? null : be.getLevel();
        if (level == null || be.isRemoved()) {
            return previous;
        }
        int decision = (behaviour instanceof TrackModelBehaviourAccess track && track.bnt$isTrackModel() ? TRACK_MODEL : 0)
            | (BntCogwheels.shouldForceDynamicRenderer(behaviour) ? FORCE_DYNAMIC : 0);
        access.bnt$setRenderDecision(decision);
        access.bnt$setDecisionTick(level.getGameTime());
        if (rendersDynamic(behaviour, decision) != rendersDynamic(behaviour, previous)) {
            level.sendBlockUpdated(be.getBlockPos(), be.getBlockState(), be.getBlockState(), Block.UPDATE_CLIENTS);
        }
        return decision;
    }

    private static boolean rendersDynamic(CogwheelChainBehaviour behaviour, int decision) {
        return (decision & TRACK_MODEL) != 0 || behaviour.getControlledChain() != null && (decision & FORCE_DYNAMIC) != 0;
    }
}
