package dev.qwxon.bitsntracks.physics;

import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltPart;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.callback.BlockSubLevelCollisionCallback;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public final class BntBeltRoller {
    private static final double END_FACE = 0.4;
    private static final double TIP = 0.5;
    private static final double CORNER = 7.0 / 16.0;
    private static final double BOTTOM = 3.0 / 16.0;
    private static final double[] ACROSS = {-6.0 / 16.0, 0.0, 6.0 / 16.0};
    private static final double STEP = 0.5 + 1.0 / 16.0;
    private static final double EDGE = 0.03;
    private static final double CLEAR = 0.01;
    private static final double REACH = 0.1;
    private static final double BEHIND = 0.05;
    private static final double SETTLED = 0.002;
    private static final double LAND_SPEED = 0.1;
    private static final double CLIMB_SPEED = 2.0;
    private static final double HOLD_RATE = 10.0;
    private static final double LIFT = 0.75;
    private static final Map<ServerLevel, Map<BlockPos, Lift>> LIFTS = new WeakHashMap<>();
    private static final Map<ServerLevel, Set<ServerSubLevel>> MOVING = new WeakHashMap<>();

    private static final class Lift {
        final ServerSubLevel subLevel;
        final Direction out;
        @Nullable
        final ServerSubLevel ground;
        double speed;
        boolean raised;

        Lift(ServerSubLevel subLevel, Direction out, @Nullable ServerSubLevel ground) {
            this.subLevel = subLevel;
            this.out = out;
            this.ground = ground;
        }
    }

    private BntBeltRoller() {
    }

    public static BlockSubLevelCollisionCallback.CollisionResult touch(
        ServerLevel level, BlockPos pos, @Nullable BlockPos other, Vector3d point, BlockSubLevelCollisionCallback.CollisionResult result
    ) {
        if (!BntPhysicsTuning.isCreateBeltClimbingEnabled() || result.tangentMotion().lengthSquared() == 0.0
            ||!(Sable.HELPER.getContaining(level, pos) instanceof ServerSubLevel subLevel) || subLevel.isRemoved()) {
            return result;
        }
        MOVING.computeIfAbsent(level, ignored -> new ReferenceOpenHashSet<>()).add(subLevel);
        if (other == null || !(level.getBlockEntity(pos) instanceof BeltBlockEntity belt)) {
            return result;
        }
        Direction out = end(belt.getBlockState());
        if (out == null || (point.x - pos.getX() - 0.5) * out.getStepX() + (point.z - pos.getZ() - 0.5) * out.getStepZ() < END_FACE) {
            return result;
        }
        Map<BlockPos, Lift> lifts = LIFTS.computeIfAbsent(level, ignored -> new HashMap<>());
        Lift lift = lifts.get(pos);
        if (lift == null) {
            lift = new Lift(subLevel, out, Sable.HELPER.getContaining(level, other) instanceof ServerSubLevel ground ? ground : null);
            if (!aim(level, pos, belt, lift)) {
                return result;
            }
            lifts.put(pos.immutable(), lift);
        }
        return new BlockSubLevelCollisionCallback.CollisionResult(new Vector3d(result.tangentMotion()).add(0.0, -Math.max(0.0, lift.speed), 0.0), result.removeCollision());
    }

    public static void lift(SubLevelPhysicsSystem physicsSystem, ServerLevel level, double timeStep) {
        if (!BntPhysicsTuning.isCreateBeltClimbingEnabled()) {
            MOVING.remove(level);
            LIFTS.remove(level);
            return;
        }
        Set<ServerSubLevel> moving = MOVING.get(level);
        if (moving != null && !moving.isEmpty()) {
            for (ServerSubLevel subLevel : moving) {
                if (!subLevel.isRemoved()) {
                    physicsSystem.getPipeline().wakeUp(subLevel);
                }
            }
            moving.clear();
        }
        Map<BlockPos, Lift> lifts = LIFTS.get(level);
        if (lifts == null || lifts.isEmpty()) {
            return;
        }
        double gravity = DimensionPhysicsData.getGravity(level).length();
        Iterator<Map.Entry<BlockPos, Lift>> iterator = lifts.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<BlockPos, Lift> entry = iterator.next();
            BlockPos pos = entry.getKey();
            Lift lift = entry.getValue();
            RigidBodyHandle handle = lift.subLevel.isRemoved() || lift.ground != null && lift.ground.isRemoved() ? null : RigidBodyHandle.of(lift.subLevel);
            if (handle == null || !handle.isValid() || !(level.getBlockEntity(pos) instanceof BeltBlockEntity belt)
                || end(belt.getBlockState()) != lift.out || !aim(level, pos, belt, lift)) {
                iterator.remove();
                continue;
            }
            MassData mass = lift.subLevel.getMassTracker();
            Vector3d point = local(pos, lift.out, CORNER, 0.0);
            Vector3d up = lift.subLevel.logicalPose().transformNormalInverse(new Vector3d(0.0, 1.0, 0.0));
            double speed = Sable.HELPER.getVelocity(level, new Vector3d(point)).y();
            double impulse = Math.min((lift.speed - speed + gravity * timeStep) / mass.getInverseNormalMass(point, up), LIFT * mass.getMass() * gravity * timeStep);
            if (impulse > 0.0 && Double.isFinite(impulse)) {
                handle.applyImpulseAtPoint(point, up.mul(impulse));
            }
        }
    }

    private static boolean aim(ServerLevel level, BlockPos pos, BeltBlockEntity belt, Lift lift) {
        double turning = turning(belt, lift.out);
        if (turning <= 0.0) {
            return false;
        }
        double rise = Double.NEGATIVE_INFINITY;
        double gap = Double.POSITIVE_INFINITY;
        for (double across : ACROSS) {
            Vector3d corner = seen(lift, local(pos, lift.out, CORNER, across));
            double edge = surface(level, seen(lift, local(pos, lift.out, TIP + REACH, across)));
            double under = surface(level, seen(lift, local(pos, lift.out, CORNER - BEHIND, across)));
            double height = edge - corner.y;
            if (height <= STEP && edge - under >= EDGE) {
                rise = Math.max(rise, height);
            }
            gap = Math.min(gap, corner.y - under);
        }
        if (rise >= -EDGE) {
            double left = rise + CLEAR;
            double hop = Math.sqrt(2.0 * DimensionPhysicsData.getGravity(level).length() * Math.max(0.0, left));
            lift.speed = Mth.clamp(left * HOLD_RATE, 0.0, Math.min(Math.min(turning, CLIMB_SPEED), hop));
            lift.raised = true;
            return true;
        }
        if (!lift.raised || gap <= SETTLED || gap > EDGE) {
            return false;
        }
        lift.speed = -Math.min(gap * HOLD_RATE, LAND_SPEED);
        return true;
    }

    private static double turning(BeltBlockEntity belt, Direction out) {
        double speed = belt.getBeltMovementSpeed() * 20.0;
        return out.getAxisDirection().getStep() * (out.getAxis() == Direction.Axis.X ? -speed : speed);
    }

    private static Vector3d local(BlockPos pos, Direction out, double ahead, double across) {
        return new Vector3d(
            pos.getX() + 0.5 + out.getStepX() * ahead + out.getStepZ() * across,
            pos.getY() + BOTTOM,
            pos.getZ() + 0.5 + out.getStepZ() * ahead + out.getStepX() * across);
    }

    private static Vector3d seen(Lift lift, Vector3d point) {
        Vector3d at = lift.subLevel.logicalPose().transformPosition(point);
        return lift.ground == null ? at : lift.ground.logicalPose().transformPositionInverse(at);
    }

    private static double surface(ServerLevel level, Vector3d at) {
        BlockPos pos = BlockPos.containing(at.x, at.y, at.z);
        double x = at.x - pos.getX();
        double z = at.z - pos.getZ();
        for (int down = 0; down < 3; down++) {
            double top = column(level, pos.below(down), x, z);
            if (top > 0.0) {
                double over = down == 0 && top >= 1.0 ? column(level, pos.above(), x, z) : 0.0;
                return pos.getY() - down + (over > 0.0 ? 1.0 + over : top);
            }
        }
        return Double.NEGATIVE_INFINITY;
    }

    private static double column(ServerLevel level, BlockPos pos, double x, double z) {
        VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
        return shape.isEmpty() ? Double.NEGATIVE_INFINITY : shape.max(Direction.Axis.Y, z, x);
    }

    @Nullable
    private static Direction end(BlockState state) {
        if (state.getValue(BeltBlock.SLOPE) != BeltSlope.HORIZONTAL || state.getValue(BeltBlock.CASING)) {
            return null;
        }
        Direction facing = state.getValue(BeltBlock.HORIZONTAL_FACING);
        BeltPart part = state.getValue(BeltBlock.PART);
        return part == BeltPart.END ? facing : part == BeltPart.START ? facing.getOpposite() : null;
    }
}
