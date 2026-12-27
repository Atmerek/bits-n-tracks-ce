package dev.qwxon.bitsntracks.client;

import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviour;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PathedCogwheelNode;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.client.flywheel.BntFlywheel;
import dev.qwxon.bitsntracks.content.BntCogwheelWidth;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltDrape;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltLinks;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltTension;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainEngagement;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntTrackPaint;
import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

public final class BntTrackCache {
    private static final long REFRESH_TICKS = 20L;
    private static final double NEAR_SQR = 32.0 * 32.0;
    private static final double MID_SQR = 64.0 * 64.0;
    private static final double SHAPE_STEPS = 1024.0;
    private static final long SECOND_NANOS = 1_000_000_000L;
    private static final ThreadLocal<Map<BlockEntity, BntTrackCache>> CACHES = ThreadLocal.withInitial(WeakHashMap::new);
    private static final ThreadLocal<BntRecordedMesh> RECORDING = new ThreadLocal<>();

    private final BntRecordedMesh mesh = new BntRecordedMesh();
    private boolean built;
    private CogwheelChain chain;
    private int key;
    private int signature;
    private boolean signed;
    private float rotation;
    private float builtAt;
    private long builtTick;
    private long nextCheck;

    public static BntTrackCache of(KineticBlockEntity be, int key) {
        Level level = be.getLevel();
        if (level == null || level != Minecraft.getInstance().level || BntShaderHand.shadowPass() && !CACHES.get().containsKey(be)) {
            return null;
        }
        BntTrackCache cache = CACHES.get().computeIfAbsent(be, ignored -> new BntTrackCache());
        if (cache.key != key) {
            cache.key = key;
            cache.built = false;
        }
        return cache;
    }

    public static void rate(float scrollV) {
        BntRecordedMesh mesh = RECORDING.get();
        if (mesh != null) {
            mesh.rate(scrollV);
        }
    }

    public boolean fresh(KineticBlockEntity be, CogwheelChain chain) {
        if (!built || chain != this.chain) {
            return false;
        }
        if (BntShaderHand.shadowPass()) {
            return true;
        }
        float rotation = rotation(be);
        if (rotation != 0.0F) {
            return !mesh.geometryMoves() && this.rotation != 0.0F && Util.getNanos() < nextCheck;
        }
        if (this.rotation != 0.0F) {
            return false;
        }
        long now = Util.getNanos();
        if (now < nextCheck) {
            return true;
        }
        nextCheck = now + interval(be);
        long tick = be.getLevel().getGameTime();
        return signed && tick - builtTick < REFRESH_TICKS && shape(be, chain) == signature;
    }

    public MultiBufferSource begin(CogwheelChain chain) {
        mesh.clear();
        this.chain = chain;
        RECORDING.set(mesh);
        return mesh;
    }

    public void end(KineticBlockEntity be) {
        RECORDING.remove();
        rotation = rotation(be);
        builtAt = renderTime(be);
        builtTick = be.getLevel().getGameTime();
        nextCheck = Util.getNanos() + interval(be);
        signed = rotation == 0.0F;
        if (signed) {
            signature = shape(be, chain);
        }
        mesh.finish();
        built = true;
    }

    public void abandon() {
        RECORDING.remove();
        built = false;
    }

    public void replay(KineticBlockEntity be, PoseStack.Pose pose, MultiBufferSource buffer) {
        float elapsed = rotation == 0.0F ? 0.0F : renderTime(be) - builtAt;
        mesh.replay(pose, true, buffer, (float)(2.0 * Math.PI * rotation) * elapsed);
    }

    public static boolean parked(KineticBlockEntity be) {
        return rotation(be) == 0.0F;
    }

    private static float rotation(KineticBlockEntity be) {
        if (!(be.getBehaviour(CogwheelChainBehaviour.TYPE) instanceof CogwheelChainBehaviour behaviour)) {
            return 0.0F;
        }
        float speed = be instanceof BntFlangedCogwheelBlockEntity cogwheel ? cogwheel.visualSpeed() : be.getSpeed();
        return behaviour.getChainRotationFactor() * speed / 1200.0F;
    }

    private static float renderTime(KineticBlockEntity be) {
        return AnimationTickHolder.getRenderTime(be.getLevel());
    }

    private long interval(KineticBlockEntity be) {
        int rate = BntClientConfig.trackUpdateRate();
        if (rate <= 0) {
            return 0L;
        }
        long near = SECOND_NANOS / rate;
        double distanceSqr = BntFlywheel.distanceSqr(be, chain.getRenderBounds());
        return distanceSqr < NEAR_SQR ? near : distanceSqr < MID_SQR ? near * 2L : near * 3L;
    }

    public static int shape(KineticBlockEntity be, CogwheelChain chain) {
        Level level = be.getLevel();
        int hash = 1;
        for (PathedCogwheelNode node : chain.getChainPathCogwheelNodes()) {
            Vec3 shift = BntClientCompat.getNodeDisplacement(be, node.localPos());
            hash = 31 * hash + Long.hashCode(Math.round(shift.x * SHAPE_STEPS));
            hash = 31 * hash + Long.hashCode(Math.round(shift.y * SHAPE_STEPS));
            hash = 31 * hash + Long.hashCode(Math.round(shift.z * SHAPE_STEPS));
            BlockPos nodePos = be.getBlockPos().offset(node.localPos());
            Direction route = BntChainEngagement.routeSide(level, nodePos);
            hash = 31 * hash + (route == null ? -1 : route.ordinal());
            hash = 31 * hash + BntCogwheelWidth.quarters(level.getBlockState(nodePos));
            hash = 31 * hash + node.side();
        }
        hash = 31 * hash + BntCogwheelWidth.chainQuarters(be);
        hash = 31 * hash + BntTrackPaint.of(be);
        hash = 31 * hash + BntBeltLinks.at(level, be.getBlockPos());
        hash = 31 * hash + Float.hashCode(BntBeltTension.at(level, be.getBlockPos()));
        hash = 31 * hash + Double.hashCode(BntBeltLinks.steerKey(level, be.getBlockPos()));
        return 31 * hash + Arrays.hashCode(BntBeltDrape.surfaceKey(level, be.getBlockPos()));
    }
}
