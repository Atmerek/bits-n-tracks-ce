package dev.qwxon.bitsntracks.physics;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.compat.BntToolgun;
import dev.qwxon.bitsntracks.content.BntCogwheels;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.BlockSubLevelLiftProvider;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.physics.callback.BlockSubLevelCollisionCallback;
import dev.ryanhcode.sable.api.physics.mass.MassTracker;
import dev.ryanhcode.sable.api.sublevel.KinematicContraption;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.physics.floating_block.FloatingClusterContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public final class BntOffsetCollider implements KinematicContraption {
    public static final BlockSubLevelCollisionCallback CALLBACK = BntOffsetCollider::touch;

    private static final BlockSubLevelCollisionCallback.CollisionResult MOVED_AWAY =
        new BlockSubLevelCollisionCallback.CollisionResult(JOMLConversion.ZERO, true);
    private static final BlockPos CELL = new BlockPos(0, 4096, 0);
    private static final Map<KineticBlockEntity, BntOffsetCollider> ACTIVE = new WeakHashMap<>();

    private final PhysicsPipeline pipeline;
    @Nullable
    private final ServerSubLevel subLevel;
    private final BlockState state;
    private final Vector3d position = new Vector3d();
    private final MassTracker massTracker = new Weightless();
    private final FloatingClusterContainer floating = new FloatingClusterContainer();
    private final BlockGetter blocks;
    private boolean valid = true;

    private BntOffsetCollider(PhysicsPipeline pipeline, @Nullable ServerSubLevel subLevel, ServerLevel level, BlockState state) {
        this.pipeline = pipeline;
        this.subLevel = subLevel;
        this.state = state;
        this.blocks = new SingleBlock(level, state);
    }

    public static void tick(KineticBlockEntity be) {
        BntOffsetCollider current = ACTIVE.get(be);
        if (!BntCogwheels.shifted(be)) {
            release(be);
            return;
        }
        if (!(be.getLevel() instanceof ServerLevel level)) {
            return;
        }
        ServerSubLevel subLevel = Sable.HELPER.getContaining(be) instanceof ServerSubLevel containing && !containing.isRemoved() ? containing : null;
        if (BntToolgun.passable(subLevel)) {
            release(be);
            return;
        }
        Vec3 centre = Vec3.atCenterOf(be.getBlockPos()).add(BntCogwheels.getModelTranslation(be, 1.0F));
        if (current != null && current.valid && current.state == be.getBlockState() && current.subLevel == subLevel) {
            current.moveTo(centre);
            return;
        }
        release(be);
        SubLevelPhysicsSystem system = SubLevelPhysicsSystem.get(level);
        if (system == null) {
            return;
        }
        BntOffsetCollider collider = new BntOffsetCollider(system.getPipeline(), subLevel, level, be.getBlockState());
        collider.position.set(centre.x, centre.y, centre.z);
        if (subLevel != null) {
            subLevel.getPlot().addContraption(collider);
        }
        collider.pipeline.add(collider);
        collider.wake();
        ACTIVE.put(be, collider);
    }

    public static void release(KineticBlockEntity be) {
        BntOffsetCollider collider = ACTIVE.remove(be);
        if (collider != null && collider.valid) {
            collider.detach();
            collider.wake();
        }
    }

    public static void releaseAll(ServerSubLevel subLevel) {
        for (KinematicContraption contraption : List.copyOf(subLevel.getPlot().getContraptions())) {
            if (contraption instanceof BntOffsetCollider collider) {
                collider.detach();
            }
        }
    }

    private void detach() {
        this.valid = false;
        if (this.subLevel != null) {
            this.subLevel.getPlot().removeContraption(this);
        }
        this.pipeline.remove(this);
    }

    private static BlockSubLevelCollisionCallback.CollisionResult touch(BlockPos pos, @Nullable BlockPos other, Vector3d point, double impact) {
        ServerLevel level = SubLevelPhysicsSystem.getCurrentlySteppingSystem().getLevel();
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof KineticBlockEntity be && ACTIVE.containsKey(be)
            ? MOVED_AWAY
            : BlockSubLevelCollisionCallback.CollisionResult.NONE;
    }

    private void moveTo(Vec3 centre) {
        if (this.position.x != centre.x || this.position.y != centre.y || this.position.z != centre.z) {
            this.position.set(centre.x, centre.y, centre.z);
            this.wake();
        }
    }

    private void wake() {
        if (this.subLevel != null && !this.subLevel.isRemoved()) {
            this.pipeline.wakeUp(this.subLevel);
        }
    }

    @Override
    public void sable$getLocalBounds(BoundingBox3i bounds) {
        bounds.set(CELL.getX(), CELL.getY(), CELL.getZ(), CELL.getX(), CELL.getY(), CELL.getZ());
    }

    @Override
    public BlockGetter sable$blockGetter() {
        return this.blocks;
    }

    @Override
    public MassTracker sable$getMassTracker() {
        return this.massTracker;
    }

    @Override
    public Vector3dc sable$getPosition(double partialTick) {
        return this.position;
    }

    @Override
    public Quaterniond sable$getOrientation(double partialTick) {
        return new Quaterniond();
    }

    @Override
    public Map<BlockPos, BlockSubLevelLiftProvider.LiftProviderContext> sable$liftProviders() {
        return Map.of();
    }

    @Override
    public FloatingClusterContainer sable$getFloatingClusterContainer() {
        return this.floating;
    }

    @Override
    public boolean sable$shouldCollide() {
        return true;
    }

    @Override
    public boolean sable$isValid() {
        return this.valid;
    }

    private static final class Weightless extends MassTracker {
        private static final Vector3dc CENTRE = new Vector3d(CELL.getX() + 0.5, CELL.getY() + 0.5, CELL.getZ() + 0.5);

        @Override
        public Vector3dc getCenterOfMass() {
            return CENTRE;
        }
    }

    private record SingleBlock(ServerLevel level, BlockState state) implements BlockGetter {
        @Nullable
        @Override
        public BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return CELL.equals(pos) ? this.state : Blocks.AIR.defaultBlockState();
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return this.getBlockState(pos).getFluidState();
        }

        @Override
        public int getHeight() {
            return this.level.getHeight();
        }

        @Override
        public int getMinBuildHeight() {
            return this.level.getMinBuildHeight();
        }
    }
}
