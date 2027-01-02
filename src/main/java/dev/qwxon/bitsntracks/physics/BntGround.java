package dev.qwxon.bitsntracks.physics;

import com.kipti.bnb.content.kinetics.cogwheel_chain.types.CogwheelChainType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import dev.qwxon.bitsntracks.BitsNTracks;
import dev.qwxon.bitsntracks.compat.BntToolgun;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.types.BntCogwheelChainTypes;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyHelper;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public final class BntGround {
    private static final double SLIPPERY_FLOOR = 0.1;
    private static final double BELT_HARD = 1.0;
    private static final double BELT_SOFT = 0.85;
    private static final double TREAD_HARD = 0.9;
    private static final double TREAD_SOFT = 1.15;
    private static final double GROUSER_HARD = 0.95;
    private static final double GROUSER_SOFT = 1.1;
    private static final double GROUSER_FLOOR = 0.4;
    private static final double SINK = 1.0 / 16.0;
    private static final double MIN_SPREAD = 0.75;
    private static final double MAX_SPREAD = 1.3;
    private static final double FACING_UP = 0.5;
    private static final double EMBED_PROBE = 0.01;

    public record Grip(Optional<Double> grip, boolean soft) {
        public static final Codec<Grip> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.optionalFieldOf("grip").forGetter(Grip::grip),
            Codec.BOOL.optionalFieldOf("soft", false).forGetter(Grip::soft)
        ).apply(instance, Grip::new));
    }

    public record Surface(double grip, boolean soft) {
    }

    public static final DataMapType<Block, Grip> GRIP = DataMapType.builder(BitsNTracks.asResource("ground"), Registries.BLOCK, Grip.CODEC).build();
    public static final Surface UNKNOWN = new Surface(1.0, false);
    public static final TagKey<Block> SPARKS = TagKey.create(Registries.BLOCK, BitsNTracks.asResource("sparks"));

    private BntGround() {
    }

    public static void register(RegisterDataMapTypesEvent event) {
        event.register(GRIP);
    }

    public static Surface of(BlockState state) {
        double friction = PhysicsBlockPropertyHelper.getFriction(state);
        double sable = friction < 1.0 ? SLIPPERY_FLOOR + (1.0 - SLIPPERY_FLOOR) * friction : friction;
        Grip mapped = state.getBlockHolder().getData(GRIP);
        return mapped == null ? new Surface(sable, false) : new Surface(mapped.grip().orElse(sable), mapped.soft());
    }

    public static Surface of(Level level, BlockPos pos) {
        Surface surface = of(level.getBlockState(pos));
        BlockPos above = pos.above();
        if (!surface.soft() || !level.isRainingAt(above) || Sable.HELPER.getContaining(level, Vec3.atCenterOf(pos)) != null) {
            return surface;
        }
        double wet = 1.0 - (1.0 - BntPhysicsTuning.getWetSoftGrip()) * level.getRainLevel(1.0F);
        return new Surface(surface.grip() * wet, true);
    }

    @Nullable
    public static Vector3d upwardFace(Level level, BlockHitResult hit) {
        Vector3d normal = face(level, hit);
        return normal.y >= FACING_UP ? normal : null;
    }

    @Nullable
    public static Vector3d upwardFace(Level level, BlockHitResult hit, Vector3dc up) {
        Vector3d normal = face(level, hit);
        return floor(normal, up) ? normal : null;
    }

    @Nullable
    public static Vector3d sideFace(Level level, BlockHitResult hit, Vector3dc up) {
        Vector3d normal = face(level, hit);
        return floor(normal, up) ? null : normal;
    }

    private static boolean floor(Vector3dc normal, Vector3dc up) {
        return normal.dot(up) >= FACING_UP && (normal.y() >= FACING_UP || up.y() < FACING_UP);
    }

    public static boolean embedded(Level level, Vec3 point, Vector3dc up, Predicate<SubLevel> ignored) {
        if (up.y() < FACING_UP) {
            return false;
        }
        ClipContext clipContext = new ClipContext(point, point.add(up.x() * EMBED_PROBE, up.y() * EMBED_PROBE, up.z() * EMBED_PROBE),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty());
        ((ClipContextExtension)clipContext).sable$setSubLevelIgnoring(ignored.or(BntToolgun::passable));
        BlockHitResult hit = level.clip(clipContext);
        return hit.getType() != HitResult.Type.MISS && hit.isInside();
    }

    @Nullable
    public static Vector3d tiltedFace(Level level, BlockHitResult hit, Vector3dc up, double limit) {
        Vector3d normal = face(level, hit);
        return normal.dot(up) < limit ? normal : null;
    }

    private static Vector3d face(Level level, BlockHitResult hit) {
        Direction face = hit.getDirection();
        Vector3d normal = new Vector3d(face.getStepX(), face.getStepY(), face.getStepZ());
        SubLevel subLevel = Sable.HELPER.getContaining(level, hit.getLocation());
        if (subLevel != null) {
            subLevel.logicalPose().transformNormal(normal);
        }
        return normal;
    }

    public static Vector3d carry(Level level, @Nullable SubLevel ground, Vector3dc worldPoint) {
        return ground == null || ground.isRemoved()
            ? new Vector3d()
            : Sable.HELPER.getVelocity(level, ground, ground.logicalPose().transformPositionInverse(worldPoint, new Vector3d()), new Vector3d());
    }

    public static Vector3d flow(Level level, @Nullable BlockPos pos, @Nullable Direction face) {
        Vector3d flow = new Vector3d();
        if (pos == null || face == null || !(level.getBlockState(pos).getBlock() instanceof BeltBlock)
            || !(level.getBlockEntity(pos) instanceof BeltBlockEntity belt) || belt.getBeltMovementSpeed() == 0.0F) {
            return flow;
        }
        BlockState state = belt.getBlockState();
        BeltSlope slope = state.getValue(BeltBlock.SLOPE);
        Direction facing = state.getValue(BeltBlock.HORIZONTAL_FACING);
        boolean flat = slope == BeltSlope.HORIZONTAL;
        if (!flat && !slope.isDiagonal() || flat && face.getAxis() != Direction.Axis.Y || face.getAxis() == facing.getClockWise().getAxis()) {
            return flow;
        }
        Direction along = belt.getMovementFacing();
        double speed = Math.abs(belt.getBeltMovementSpeed()) * 20.0;
        double rise = flat ? 0.0 : along == facing == (slope == BeltSlope.UPWARD) ? speed : -speed;
        flow.set(along.getStepX() * speed, rise, along.getStepZ() * speed);
        boolean returning = flat ? face == Direction.DOWN
            : face == Direction.DOWN || face == (slope == BeltSlope.UPWARD ? facing : facing.getOpposite());
        if (returning) {
            flow.negate();
        }
        SubLevel subLevel = Sable.HELPER.getContaining(level, pos);
        if (subLevel != null) {
            subLevel.logicalPose().transformNormal(flow);
        }
        return flow;
    }

    public static boolean sparks(BlockState state) {
        return state.is(SPARKS) && !state.is(BlockTags.ICE);
    }

    public static double patch(double radius) {
        return 2.0 * Math.sqrt(2.0 * Math.max(radius, 0.0) * SINK);
    }

    public static double spread(double pressure) {
        return pressure > 0.0
            ? Mth.clamp(Math.sqrt(BntPhysicsTuning.getSoftGroundPressure() / pressure), MIN_SPREAD, MAX_SPREAD)
            : 1.0;
    }

    public static double grip(Surface surface, @Nullable CogwheelChainType type, boolean grousers) {
        if (grousers) {
            return Math.max(surface.grip(), GROUSER_FLOOR) * (surface.soft() ? GROUSER_SOFT : GROUSER_HARD);
        }
        boolean tread = type == BntCogwheelChainTypes.TANK_TREAD_CHAIN.get();
        return surface.grip() * (surface.soft() ? (tread ? TREAD_SOFT : BELT_SOFT) : (tread ? TREAD_HARD : BELT_HARD));
    }
}
