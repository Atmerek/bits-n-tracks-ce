package dev.qwxon.bitsntracks.client;

import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviour;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PathedCogwheelNode;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.content.BntCogwheelPairing;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import dev.qwxon.bitsntracks.content.CogwheelSize;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainEngagement;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChains;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntTires;
import dev.qwxon.bitsntracks.content.suspension.BntSuspension;
import dev.qwxon.bitsntracks.physics.BntPhysicsEvents;
import dev.qwxon.bitsntracks.physics.CogwheelSizeHelper;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public final class BntRolling {
    public static final float COASTING = Float.NaN;
    private static final double BLOCKS_PER_SECOND_PER_RPM_RADIUS = Math.PI * 2.0 / 60.0;
    private static final double STILL = 0.01;
    private static final Map<Level, Map<BlockPos, Belt>> BELTS = new WeakHashMap<>();

    private BntRolling() {
    }

    public static float freeRpm(BntFlangedCogwheelBlockEntity be, SubLevel subLevel, float current, @Nullable BntPhysicsEvents.GroundContact known) {
        Level level = be.getLevel();
        if (level == null || be.getSpeed() != 0.0F || !be.getBlockState().hasProperty(BlockStateProperties.AXIS) || far(subLevel)) {
            return 0.0F;
        }
        KineticBlockEntity track = BntCogwheelPairing.beltTwin(be);
        CogwheelChainBehaviour behaviour = track.getBehaviour(CogwheelChainBehaviour.TYPE);
        if (behaviour == null || !behaviour.isPartOfChain()) {
            BntFlangedCogwheelBlockEntity tire = BntTires.owner(level, be.getBlockPos());
            if (tire != null && !tire.trackRolls()) {
                return 0.0F;
            }
            double speed = along(level, subLevel, be.getBlockPos(), be.getBlockState().getValue(BlockStateProperties.AXIS), BntSuspension.up(be));
            if (Math.abs(speed) < STILL && current == 0.0F) {
                return 0.0F;
            }
            BntPhysicsEvents.GroundContact contact = known != null ? known : BntPhysicsEvents.groundContact(be, subLevel);
            if (contact == null || !contact.grounded()) {
                return COASTING;
            }
            speed -= along(subLevel, contact.flow(), be.getBlockState().getValue(BlockStateProperties.AXIS), BntSuspension.up(be));
            if (Math.abs(speed) < STILL) {
                return 0.0F;
            }
            Block block = be.getBlockState().getBlock();
            double radius = tire != null ? BntTires.radius(block) : CogwheelSize.of(block).rollingRadius();
            return (float)(speed / (radius * BLOCKS_PER_SECOND_PER_RPM_RADIUS));
        }
        BlockPos controllerPos = BntChains.controllerPos(track);
        CogwheelChain chain = controllerPos == null ? null : BntChains.chainAt(level, controllerPos);
        if (chain == null || !(level.getBlockEntity(controllerPos) instanceof BntFlangedCogwheelBlockEntity controller) || !controller.trackRolls()) {
            return 0.0F;
        }
        PathedCogwheelNode own = node(chain, track.getBlockPos().subtract(controllerPos));
        if (own == null) {
            return 0.0F;
        }
        Belt belt = belt(level, subLevel, controllerPos, chain);
        if (Math.abs(belt.speed) < STILL && current == 0.0F) {
            return 0.0F;
        }
        if (!belt.touching(level, subLevel)) {
            return COASTING;
        }
        double speed = belt.speed - belt.carried;
        if (Math.abs(speed) < STILL) {
            return 0.0F;
        }
        double radius = CogwheelSizeHelper.getChainRadius(track.getBlockState().getBlock());
        return radius < 1.0E-6 ? 0.0F : (float)(own.side() * speed / (radius * BLOCKS_PER_SECOND_PER_RPM_RADIUS));
    }

    private static boolean far(SubLevel subLevel) {
        int distance = BntClientConfig.animationDistance();
        if (distance <= 0) {
            return false;
        }
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vector3dc position = subLevel.logicalPose().position();
        return camera.distanceToSqr(position.x(), position.y(), position.z()) > (double)distance * distance;
    }

    private static Belt belt(Level level, SubLevel subLevel, BlockPos controllerPos, CogwheelChain chain) {
        long now = level.getGameTime();
        Map<BlockPos, Belt> belts = BELTS.computeIfAbsent(level, ignored -> new HashMap<>());
        Belt cached = belts.get(controllerPos);
        if (cached != null && cached.tick == now) {
            return cached;
        }
        PathedCogwheelNode lowest = null;
        List<BlockPos> engaged = new ArrayList<>();
        for (PathedCogwheelNode node : chain.getChainPathCogwheelNodes()) {
            BlockPos nodePos = controllerPos.offset(node.localPos());
            if (!(level.getBlockEntity(nodePos) instanceof KineticBlockEntity kinetic)
                || !BntChainEngagement.isEngaged(kinetic.getBehaviour(CogwheelChainBehaviour.TYPE))) {
                continue;
            }
            engaged.add(nodePos);
            if (lowest == null || node.localPos().getY() < lowest.localPos().getY()) {
                lowest = node;
            }
        }
        double speed = 0.0;
        if (lowest != null) {
            BlockPos lowestPos = controllerPos.offset(lowest.localPos());
            speed = lowest.side() * along(level, subLevel, lowestPos, lowest.rotationAxis(), Direction.UP);
        }
        if (belts.size() > 512) {
            belts.clear();
        }
        Belt result = new Belt(now, speed, lowest, engaged);
        belts.put(controllerPos, result);
        return result;
    }

    private static double along(Level level, SubLevel subLevel, BlockPos pos, Axis axis, Direction up) {
        Vector3d centre = new Vector3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        return along(subLevel, Sable.HELPER.getVelocity(level, centre), axis, up);
    }

    private static double along(SubLevel subLevel, Vector3dc motion, Axis axis, Direction up) {
        Vector3d velocity = subLevel.logicalPose().transformNormalInverse(new Vector3d(motion));
        Vec3 travel = BntSuspension.along(axis).cross(BntSuspension.vector(up));
        if (travel.lengthSqr() >= 0.25) {
            return velocity.x * travel.x + velocity.y * travel.y + velocity.z * travel.z;
        }
        Vec3i side = Direction.get(AxisDirection.POSITIVE, axis).getNormal();
        return axis == Axis.Y ? velocity.x : -side.getZ() * velocity.x + side.getX() * velocity.z;
    }

    private static PathedCogwheelNode node(CogwheelChain chain, BlockPos localPos) {
        for (PathedCogwheelNode node : chain.getChainPathCogwheelNodes()) {
            if (node.localPos().equals(localPos)) {
                return node;
            }
        }
        return null;
    }

    private static final class Belt {
        private final long tick;
        private final double speed;
        @Nullable
        private final PathedCogwheelNode lowest;
        private final List<BlockPos> engaged;
        private Boolean touching;
        private double carried;

        private Belt(long tick, double speed, @Nullable PathedCogwheelNode lowest, List<BlockPos> engaged) {
            this.tick = tick;
            this.speed = speed;
            this.lowest = lowest;
            this.engaged = engaged;
        }

        private boolean touching(Level level, SubLevel subLevel) {
            if (this.touching == null) {
                this.touching = false;
                for (BlockPos pos : this.engaged) {
                    if (!(level.getBlockEntity(pos) instanceof KineticBlockEntity kinetic)) {
                        continue;
                    }
                    BntPhysicsEvents.GroundContact contact = BntPhysicsEvents.groundContact(kinetic, subLevel);
                    if (contact != null && contact.grounded()) {
                        this.touching = true;
                        this.carried = this.lowest == null ? 0.0
                            : this.lowest.side() * along(subLevel, contact.flow(), this.lowest.rotationAxis(), Direction.UP);
                        break;
                    }
                }
            }
            return this.touching;
        }
    }
}
