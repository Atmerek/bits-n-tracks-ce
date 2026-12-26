package dev.qwxon.bitsntracks.client;

import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.RenderedChainPathNode;
import com.kipti.bnb.content.kinetics.cogwheel_chain.render.CogwheelChainRenderGeometryBuilder.ChainSegment;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.content.BntCogwheelPairing;
import dev.qwxon.bitsntracks.content.BntCogwheels;
import dev.qwxon.bitsntracks.content.suspension.BntSuspension;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltLinks;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntTrackPlane;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class BntClientCompat {
    private static final String STRUTS_LIGHTER = "com.cake.struts.content.IAntiClippedShadowLighter";
    private static final int UNLIT = Integer.MIN_VALUE;
    private static final ThreadLocal<ChainLights> CHAIN_LIGHTS = ThreadLocal.withInitial(ChainLights::new);

    public static Pose3dc drawnPose(SubLevel subLevel) {
        return subLevel instanceof ClientSubLevel client
            ? client.renderPose(getPartialTick())
            : subLevel.logicalPose();
    }

    public static int trackViewDistance() {
        return Math.max(Minecraft.getInstance().options.getEffectiveRenderDistance() * 16, 64);
    }

    public static void beginChainLight(BlockEntity be) {
        ChainLights lights = CHAIN_LIGHTS.get();
        ChainLight cache = lights.byChain.computeIfAbsent(be, ignored -> new ChainLight());
        int tick = be.getLevel() == null ? AnimationTickHolder.getTicks() : AnimationTickHolder.getTicks(be.getLevel());
        if (cache.tick != tick) {
            cache.tick = tick;
            cache.cells.clear();
        }
        lights.current = cache;
        lights.vehicle = Sable.HELPER.getContainingClient(be);
    }

    public static void endChainLight() {
        ChainLights lights = CHAIN_LIGHTS.get();
        lights.current = null;
        lights.vehicle = null;
    }

    public static int chainLight(BlockEntity be, Function<Vector3f, Integer> lighter, Vector3f point) {
        ChainLights lights = CHAIN_LIGHTS.get();
        return BntLight.aboard(lights.vehicle, plotLight(lights, be, lighter, point));
    }

    private static int plotLight(ChainLights lights, BlockEntity be, Function<Vector3f, Integer> lighter, Vector3f point) {
        ChainLight cache = lights.current;
        if (cache == null || be == null || be.getLevel() == null || !lights.isStruts(lighter)) {
            return lighter.apply(point);
        }

        int x = Mth.floor(point.x);
        int y = Mth.floor(point.y);
        int z = Mth.floor(point.z);
        int[] cell = cache.cells.computeIfAbsent(BlockPos.asLong(x, y, z), key -> {
            int[] sides = new int[27];
            Arrays.fill(sides, UNLIT);
            return sides;
        });

        int sideX = BntLight.side(point.x);
        int sideY = BntLight.side(point.y);
        int sideZ = BntLight.side(point.z);
        int slot = sideX * 9 + sideY * 3 + sideZ;
        if (cell[slot] == UNLIT) {
            cell[slot] = BntLight.near(be.getLevel(), be.getBlockPos().offset(x, y, z), sideX, sideY, sideZ);
        }
        return cell[slot];
    }

    public static float getPartialTick() {
        return Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
    }

    public static Vec3 getTransformedPosition(BlockEntity controllerBe, Vec3 localPos, BlockPos relativePos) {
        Level level = controllerBe.getLevel();
        if (level == null) {
            return localPos;
        }
        BlockPos nodePos = controllerBe.getBlockPos().offset(relativePos);
        return localPos
            .add(BntCogwheelPairing.seamOffset(level.getBlockState(nodePos)))
            .add(getNodeDisplacement(controllerBe, relativePos));
    }

    public static Vec3 getNodeDisplacement(BlockEntity controllerBe, BlockPos relativePos) {
        Level level = controllerBe.getLevel();
        if (level == null) {
            return Vec3.ZERO;
        }
        BlockEntity nodeBe = level.getBlockEntity(controllerBe.getBlockPos().offset(relativePos));
        if (nodeBe == null) {
            return Vec3.ZERO;
        }

        Vec3 displacement = BntTrackPlane.alignment(level, controllerBe.getBlockPos(), nodeBe);

        if (level.isClientSide && BntCogwheels.isPhysicsEnabled(nodeBe)) {
            float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
            displacement = displacement.add(BntSuspension.displacement(nodeBe, BntCogwheels.getHeldVisualDrop(nodeBe, partialTick)));
        }

        return displacement;
    }

    public static List<ChainSegment> transformChainSegments(List<ChainSegment> segments, CogwheelChain chain, KineticBlockEntity be) {
        if (chain != null && segments != null && !segments.isEmpty()) {
            List<RenderedChainPathNode> pathNodes = chain.getChainPathNodes();
            int size = pathNodes.size();
            if (size != segments.size()) {
                return segments;
            } else {
                Vec3[] shifts = nodeShifts(be, pathNodes);
                Vec3[][] points = new Vec3[size][];
                double[] lengths = new double[size];
                double drawn = 0.0;
                for (int i = 0; i < size; i++) {
                    ChainSegment segment = segments.get(i);
                    Vec3 tPreFrom = segment.preFrom().add(shifts[(i + 2) % size]);
                    Vec3 tFrom = segment.from().add(shifts[(i + 1) % size]);
                    Vec3 tTo = segment.to().add(shifts[i]);
                    Vec3 tPostTo = segment.postTo().add(shifts[(i - 1 + size) % size]);
                    points[i] = new Vec3[]{tPreFrom, tFrom, tTo, tPostTo};
                    lengths[i] = tFrom.distanceTo(tTo);
                    drawn += lengths[i];
                }

                List<ChainSegment> transformed = new ArrayList<>(size);
                BntBeltLinks.beginSpans();
                double start = 0.0;
                for (int i = 0; i < size; i++) {
                    ChainSegment segment = segments.get(i);
                    Vec3[] point = points[i];
                    transformed.add(new ChainSegment(
                        point[0], point[1], point[2], point[3], segment.fromCogwheelAxis(), segment.toCogwheelAxis(), start, lengths[i]
                    ));
                    BntBeltLinks.addSpan(point[2], start, lengths[i]);
                    start += lengths[i];
                }
                BntBeltLinks.setDrawnLength(drawn);
                return transformed;
            }
        } else {
            return segments;
        }
    }

    private static Vec3[] nodeShifts(KineticBlockEntity be, List<RenderedChainPathNode> pathNodes) {
        int size = pathNodes.size();
        Vec3[] shifts = new Vec3[size];
        Level level = be.getLevel();
        if (level == null) {
            Arrays.fill(shifts, Vec3.ZERO);
            return shifts;
        }

        Map<BlockPos, Vec3> byCogwheel = new HashMap<>();
        for (int i = 0; i < size; i++) {
            BlockPos relativePos = pathNodes.get(i).relativePos();
            Vec3 shift = byCogwheel.get(relativePos);
            if (shift == null) {
                BlockPos nodePos = be.getBlockPos().offset(relativePos);
                shift = BntCogwheelPairing.seamOffset(level.getBlockState(nodePos)).add(getNodeDisplacement(be, relativePos));
                byCogwheel.put(relativePos, shift);
            }
            shifts[i] = shift;
        }
        return shifts;
    }

    private static final class ChainLights {
        private final Map<BlockEntity, ChainLight> byChain = new WeakHashMap<>();
        private ChainLight current;
        private ClientSubLevel vehicle;
        private Class<?> struts;

        private boolean isStruts(Object lighter) {
            Class<?> type = lighter.getClass();
            if (type == this.struts) {
                return true;
            }
            if (!type.getName().startsWith(STRUTS_LIGHTER)) {
                return false;
            }
            this.struts = type;
            return true;
        }
    }

    private static final class ChainLight {
        private final Long2ObjectOpenHashMap<int[]> cells = new Long2ObjectOpenHashMap<>();
        private int tick;
    }
}
