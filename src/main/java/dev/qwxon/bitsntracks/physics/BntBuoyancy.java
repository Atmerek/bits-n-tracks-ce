package dev.qwxon.bitsntracks.physics;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.access.KineticBlockEntityPhysicsAccess;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.force.ForceTotal;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.physics.chunk.VoxelNeighborhoodState;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyHelper;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.joml.Vector3d;

public final class BntBuoyancy {
    private static final double LIFT = 10.5;
    private static final double DRAG = 1.7;
    private static final double HALF = 0.25;
    private static final double REACH = HALF * Math.sqrt(3.0) + HALF;

    private BntBuoyancy() {
    }

    public static boolean wet(Level level, ServerSubLevel subLevel, List<KineticBlockEntity> wheels) {
        Pose3d pose = subLevel.logicalPose();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        Vector3d centre = new Vector3d();
        for (KineticBlockEntity wheel : wheels) {
            BlockPos pos = wheel.getBlockPos();
            pose.transformPosition(centre.set(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
            for (int x = Mth.floor(centre.x - REACH); x <= Mth.floor(centre.x + REACH); x++) {
                for (int y = Mth.floor(centre.y - REACH); y <= Mth.floor(centre.y + REACH); y++) {
                    for (int z = Mth.floor(centre.z - REACH); z <= Mth.floor(centre.z + REACH); z++) {
                        if (VoxelNeighborhoodState.isLiquid(level.getBlockState(cursor.set(x, y, z)))) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    public static void apply(Level level, ServerSubLevel subLevel, List<KineticBlockEntity> wheels, double timeStep) {
        Pose3d pose = subLevel.logicalPose();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        List<BlockPos> water = new ArrayList<>();
        Vector3d centre = new Vector3d();
        Vector3d world = new Vector3d();
        for (KineticBlockEntity wheel : wheels) {
            BlockPos pos = wheel.getBlockPos();
            pose.transformPosition(new Vector3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5), centre);
            water.clear();
            for (int x = Mth.floor(centre.x - REACH); x <= Mth.floor(centre.x + REACH); x++) {
                for (int y = Mth.floor(centre.y - REACH); y <= Mth.floor(centre.y + REACH); y++) {
                    for (int z = Mth.floor(centre.z - REACH); z <= Mth.floor(centre.z + REACH); z++) {
                        if (VoxelNeighborhoodState.isLiquid(level.getBlockState(cursor.set(x, y, z)))) {
                            water.add(cursor.immutable());
                        }
                    }
                }
            }
            if (water.isEmpty()) {
                continue;
            }

            double volume = PhysicsBlockPropertyHelper.getVolume(wheel.getBlockState());
            KineticBlockEntityPhysicsAccess mixin = (KineticBlockEntityPhysicsAccess)wheel;
            ForceTotal total = mixin.bnt$getForceTotal();
            boolean pushed = false;
            for (int i = 0; i < 8; i++) {
                Vector3d local = new Vector3d(
                    pos.getX() + 0.5 + ((i & 1) * 2 - 1) * HALF,
                    pos.getY() + 0.5 + (((i >> 1) & 1) * 2 - 1) * HALF,
                    pos.getZ() + 0.5 + (((i >> 2) & 1) * 2 - 1) * HALF);
                pose.transformPosition(local, world);
                double submerged = 0.0;
                for (BlockPos cell : water) {
                    submerged += overlap(world, cell);
                }
                if (submerged <= 0.0) {
                    continue;
                }
                Vector3d force = new Vector3d(Sable.HELPER.getVelocity(level, new Vector3d(local)))
                    .mul(-DRAG * submerged)
                    .add(0.0, LIFT * submerged * volume, 0.0)
                    .mul(timeStep);
                total.applyImpulseAtPoint(subLevel, local, pose.transformNormalInverse(force));
                pushed = true;
            }
            if (pushed) {
                mixin.bnt$markQueuedForForceApplication();
            }
        }
    }

    private static double overlap(Vector3d point, BlockPos cell) {
        double x = Math.min(point.x + HALF, cell.getX() + 1.0) - Math.max(point.x - HALF, cell.getX());
        double y = Math.min(point.y + HALF, cell.getY() + 1.0) - Math.max(point.y - HALF, cell.getY());
        double z = Math.min(point.z + HALF, cell.getZ() + 1.0) - Math.max(point.z - HALF, cell.getZ());
        return x <= 0.0 || y <= 0.0 || z <= 0.0 ? 0.0 : x * y * z;
    }
}
