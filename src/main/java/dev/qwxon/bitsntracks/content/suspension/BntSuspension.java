package dev.qwxon.bitsntracks.content.suspension;

import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviour;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.access.KineticBlockEntityPhysicsAccess;
import dev.qwxon.bitsntracks.content.BntCogwheelPairing;
import dev.qwxon.bitsntracks.content.BntCogwheelShafts;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlock;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import dev.qwxon.bitsntracks.content.BntWideSide;
import dev.qwxon.bitsntracks.content.CogwheelSize;
import dev.qwxon.bitsntracks.index.BitsNTracksItems;
import dev.qwxon.bitsntracks.physics.BntPonderPhysics;
import dev.qwxon.bitsntracks.physics.CogwheelSizeHelper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

public final class BntSuspension {
    public static final int BOGIE = 2;
    public static final int WIDE_BOGIE = 3;
    public static final double PIVOT = 0.5;
    private static final double BOGIE_RISE = 0.5 * Math.tan(Math.PI / 8.0);
    private static final double LARGE_BOGIE_RISE = 0.25;
    private static final double SAG = 0.1;

    private BntSuspension() {
    }

    public static boolean supports(BlockState state) {
        return BntFlangedCogwheelBlock.physics(state);
    }

    public static boolean needsPhysics(BlockState state) {
        return state.getBlock() instanceof BntFlangedCogwheelBlock && !BntFlangedCogwheelBlock.physics(state);
    }

    public static Direction up(BlockEntity be) {
        return be instanceof KineticBlockEntityPhysicsAccess access && access.bnt$getSuspensionSide() != 0
            ? access.bnt$getSuspensionUp()
            : Direction.UP;
    }

    public static Vec3 vector(Direction direction) {
        return Vec3.atLowerCornerOf(direction.getNormal());
    }

    public static boolean fits(Axis axis, Direction up) {
        return up.getAxis() != axis;
    }

    public static List<Direction> ups(Level level, BlockPos pos, Axis axis) {
        if (level.getBlockEntity(pos) instanceof KineticBlockEntity kinetic && inTrack(kinetic)) {
            return axis == Axis.Y ? List.of() : List.of(Direction.UP);
        }
        return axis != Axis.Y ? List.of(Direction.UP, Direction.DOWN)
            : List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST);
    }

    public static boolean backed(Level level, BlockPos pos, Axis axis, Direction up, int side, int facing) {
        BlockPos end = armEnd(level, pos, axis, facing);
        BlockPos over = end.offset(step(axis, up, side)).relative(up);
        BlockPos own = end.relative(up);
        return hangs(level, own) || hangs(level, over) || holds(level, own, axis, facing) || holds(level, over, axis, facing);
    }

    public static Vec3 hinge(Level level, BlockPos pos, Axis axis, Direction up, int side, int facing) {
        return Vec3.atCenterOf(armEnd(level, pos, axis, facing)).add(vector(up).scale(PIVOT))
            .add(across(axis, up).scale(side * PIVOT)).add(along(axis).scale(facing * PIVOT));
    }

    public static boolean inTrack(KineticBlockEntity kinetic) {
        CogwheelChainBehaviour behaviour = BntCogwheelPairing.beltTwin(kinetic).getBehaviour(CogwheelChainBehaviour.TYPE);
        return behaviour != null && behaviour.isPartOfChain();
    }

    public static boolean supportsBogie(BlockState state) {
        return pairable(state) && !BntCogwheelPairing.isWide(state);
    }

    public static boolean supportsWideBogie(BlockState state) {
        return pairable(state) && BntCogwheelPairing.isWide(state);
    }

    private static boolean pairable(BlockState state) {
        return supports(state) && axis(state) != Axis.Y;
    }

    public static int bogieSpan(BlockState state) {
        return CogwheelSize.of(state.getBlock()).bogieSpan();
    }

    private static double bogieReach(BlockState state) {
        return bogieSpan(state) * 0.5;
    }

    private static double bogieRise(BlockState state) {
        return bogieSpan(state) > 1 ? LARGE_BOGIE_RISE : BOGIE_RISE;
    }

    public static boolean hasPiece(BlockEntity be) {
        return be instanceof KineticBlockEntityPhysicsAccess access
            && access.bnt$isPhysicsEnabled()
            && access.bnt$getSuspensionSide() != 0
            && supports(be.getBlockState());
    }

    public static boolean isBogie(BlockEntity be) {
        return hasPiece(be) && Math.abs(((KineticBlockEntityPhysicsAccess)be).bnt$getSuspensionSide()) >= BOGIE;
    }

    public static boolean isWideBogie(BlockEntity be) {
        return hasPiece(be) && Math.abs(((KineticBlockEntityPhysicsAccess)be).bnt$getSuspensionSide()) == WIDE_BOGIE;
    }

    public static boolean canCarry(BlockEntity be) {
        return be instanceof KineticBlockEntityPhysicsAccess access
            && access.bnt$isPhysicsEnabled()
            && access.bnt$getSuspensionSide() == 0
            && supports(be.getBlockState());
    }

    public static boolean canPair(BlockEntity be) {
        return canCarry(be) && pairable(be.getBlockState());
    }

    public static Axis axis(BlockState state) {
        return state.getValue(BlockStateProperties.AXIS);
    }

    public static Vec3 across(Axis axis) {
        return axis == Axis.X ? new Vec3(0.0, 0.0, -1.0) : new Vec3(1.0, 0.0, 0.0);
    }

    public static Vec3 across(Axis axis, Direction up) {
        return up == Direction.UP && axis != Axis.Y ? across(axis) : vector(up).cross(along(axis));
    }

    public static Vec3 along(Axis axis) {
        return switch (axis) {
            case X -> new Vec3(1.0, 0.0, 0.0);
            case Y -> new Vec3(0.0, 1.0, 0.0);
            case Z -> new Vec3(0.0, 0.0, 1.0);
        };
    }

    private static BlockPos rest(BlockPos cell, Axis axis, int facing) {
        return cell.relative(Direction.get(facing > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE, axis));
    }

    public static int facingFor(Level level, BlockPos pos, BlockState state, int side, int preferred, Direction up) {
        if (side == 0 || !supports(state) || !fits(axis(state), up)) {
            return 0;
        }
        Axis axis = axis(state);
        if (bogieBeside(level, pos, axis, up, side)) {
            return 0;
        }
        for (int facing : facingOrder(preferred)) {
            BlockPos end = armEnd(level, pos, axis, facing);
            if (shaftAt(level, end, axis, facing) && mounted(level, end, axis, up, side, facing)) {
                return facing;
            }
        }
        return 0;
    }

    public static String armRefusal(Level level, BlockPos pos, BlockState state, int side, Direction up) {
        if (side == 0 || !supports(state) || !fits(axis(state), up)) {
            return null;
        }
        Axis axis = axis(state);
        if (bogieBeside(level, pos, axis, up, side)) {
            return "arm.blocked";
        }
        return armShaftFacing(level, pos, state, 1) != 0 ? "arm.support" : "shaft";
    }

    public static int armShaftFacing(Level level, BlockPos pos, BlockState state, int preferred) {
        Axis axis = axis(state);
        for (int facing : facingOrder(preferred)) {
            if (shaftAt(level, armEnd(level, pos, axis, facing), axis, facing)) {
                return facing;
            }
        }
        return 0;
    }

    private static boolean bogieBeside(Level level, BlockPos pos, Axis axis, Direction up, int side) {
        BlockPos partnerPos = BntCogwheelPairing.partnerPos(level, pos);
        return isBogie(level.getBlockEntity(pos.offset(step(axis, up, side))))
            || partnerPos != null && isBogie(level.getBlockEntity(partnerPos.offset(step(axis, up, side))));
    }

    public static Direction shaftSide(Axis axis, int facing) {
        return Direction.get(facing > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE, axis);
    }

    private static boolean shaftAt(Level level, BlockPos pos, Axis axis, int facing) {
        return BntCogwheelShafts.has(level.getBlockState(pos), shaftSide(axis, facing));
    }

    private static boolean shaftsAt(Level level, BlockPos pos, BlockPos partnerPos, Axis axis, int facing) {
        return shaftAt(level, armEnd(level, pos, axis, facing), axis, facing)
            && shaftAt(level, armEnd(level, partnerPos, axis, facing), axis, facing);
    }

    public static boolean mountedOn(Level level, BlockPos pos, Direction end) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!hasPiece(be)) {
            return false;
        }
        Axis axis = axis(be.getBlockState());
        int facing = ((KineticBlockEntityPhysicsAccess)be).bnt$getSuspensionFacing();
        return facing != 0 && shaftSide(axis, facing) == end && armEnd(level, pos, axis, facing).equals(pos);
    }

    private static int[] facingOrder(int preferred) {
        return preferred < 0 ? new int[]{-1, 1} : new int[]{1, -1};
    }

    public static BlockPos armEnd(Level level, BlockPos pos, Axis axis, int facing) {
        BlockPos partnerPos = BntCogwheelPairing.partnerPos(level, pos);
        return partnerPos != null && partnerPos.equals(rest(pos, axis, facing)) ? partnerPos : pos;
    }

    private static boolean mounted(Level level, BlockPos pos, Axis axis, Direction up, int side, int facing) {
        BlockPos over = pos.offset(step(axis, up, side));
        for (BlockPos cell : new BlockPos[]{pos, over, pos.relative(up), over.relative(up)}) {
            if (holds(level, cell, axis, facing)) {
                return true;
            }
        }
        return false;
    }

    public static BlockPos neighbour(BlockPos pos, BlockState state, int toward) {
        return pos.offset(step(axis(state), toward).multiply(bogieSpan(state)));
    }

    public static int towards(Level level, BlockPos from, BlockPos to) {
        BlockState state = level.getBlockState(from);
        BlockState other = level.getBlockState(to);
        boolean wide = supportsWideBogie(state) && supportsWideBogie(other);
        if (!wide && !(supportsBogie(state) && supportsBogie(other)) || axis(state) != axis(other) || bogieSpan(state) != bogieSpan(other)) {
            return 0;
        }
        int toward = to.equals(neighbour(from, state, 1)) ? 1 : to.equals(neighbour(from, state, -1)) ? -1 : 0;
        if (toward != 0 && wide) {
            BlockPos fromHalf = BntCogwheelPairing.partnerPos(level, from);
            BlockPos toHalf = BntCogwheelPairing.partnerPos(level, to);
            if (fromHalf == null || toHalf == null || !toHalf.equals(neighbour(fromHalf, state, toward))) {
                return 0;
            }
        }
        return toward;
    }

    public static int bogieFacing(Level level, BlockPos pos, int toward, int preferred) {
        if (bogieBlocker(level, pos, toward) != null) {
            return 0;
        }
        BlockState state = level.getBlockState(pos);
        Axis axis = axis(state);
        BlockPos partnerPos = neighbour(pos, state, toward);
        for (int facing : facingOrder(preferred)) {
            if (shaftsAt(level, pos, partnerPos, axis, facing) && heldAtEnd(level, pos, partnerPos, axis, facing)) {
                return facing;
            }
        }
        if (hangsOver(level, pos, partnerPos)) {
            for (int facing : facingOrder(1)) {
                if (shaftsAt(level, pos, partnerPos, axis, facing)) {
                    return facing;
                }
            }
        }
        return 0;
    }

    public static String bogieRefusal(Level level, BlockPos pos, int toward) {
        String blocker = bogieBlocker(level, pos, toward);
        if (blocker != null) {
            return blocker;
        }
        return bogieShaftFacing(level, pos, toward, 1) != 0 ? "bogie.support" : "shaft";
    }

    public static int bogieShaftFacing(Level level, BlockPos pos, int toward, int preferred) {
        BlockState state = level.getBlockState(pos);
        Axis axis = axis(state);
        BlockPos partnerPos = neighbour(pos, state, toward);
        for (int facing : facingOrder(preferred)) {
            if (shaftsAt(level, pos, partnerPos, axis, facing)) {
                return facing;
            }
        }
        return 0;
    }

    private static String bogieBlocker(Level level, BlockPos pos, int toward) {
        BlockEntity be = level.getBlockEntity(pos);
        if (toward == 0 || !canPair(be)) {
            return "bogie.blocked";
        }
        Axis axis = axis(be.getBlockState());
        BlockPos partnerPos = neighbour(pos, be.getBlockState(), toward);
        BlockEntity partner = level.getBlockEntity(partnerPos);
        if (!canPair(partner) || towards(level, pos, partnerPos) != toward) {
            return "bogie.blocked";
        }
        if (CogwheelSize.of(be.getBlockState().getBlock()) != CogwheelSize.of(partner.getBlockState().getBlock())) {
            return "bogie.size";
        }
        for (BlockPos half : station(level, pos)) {
            if (!canCarry(level.getBlockEntity(half)) || facingPiece(level, half.offset(step(axis, -toward)), axis, toward)) {
                return "bogie.blocked";
            }
        }
        for (BlockPos half : station(level, partnerPos)) {
            if (!canCarry(level.getBlockEntity(half)) || facingPiece(level, half.offset(step(axis, toward)), axis, -toward)) {
                return "bogie.blocked";
            }
        }
        for (BlockPos half : station(level, pos)) {
            for (BlockPos cell : BlockPos.betweenClosed(half, half.offset(partnerPos.subtract(pos)))) {
                if (hasPiece(level.getBlockEntity(cell))) {
                    return "bogie.blocked";
                }
            }
        }
        return null;
    }

    private static boolean bogieMounted(Level level, BlockPos pos, BlockPos partnerPos, Axis axis, int facing) {
        return heldAtEnd(level, pos, partnerPos, axis, facing) || hangsOver(level, pos, partnerPos);
    }

    private static boolean heldAtEnd(Level level, BlockPos pos, BlockPos partnerPos, Axis axis, int facing) {
        for (BlockPos cell : BlockPos.betweenClosed(armEnd(level, pos, axis, facing), armEnd(level, partnerPos, axis, facing))) {
            if (holds(level, cell.above(), axis, facing)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hangsOver(Level level, BlockPos pos, BlockPos partnerPos) {
        for (BlockPos half : station(level, pos)) {
            for (BlockPos cell : BlockPos.betweenClosed(half, half.offset(partnerPos.subtract(pos)))) {
                if (hangs(level, cell.above())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static List<BlockPos> station(Level level, BlockPos pos) {
        BlockPos half = BntCogwheelPairing.partnerPos(level, pos);
        return half == null ? List.of(pos) : List.of(pos, half);
    }

    public static float bogieDrop(BlockEntity be, BlockEntity partner) {
        float drop = 0.0F;
        for (BlockEntity cog : new BlockEntity[]{be, partner}) {
            if (cog instanceof KineticBlockEntityPhysicsAccess access) {
                drop = Math.min(drop, access.bnt$getAlignmentOffsetY());
            }
        }
        return drop;
    }

    public static boolean stillHolds(Level level, BlockPos pos, BlockEntity be) {
        if (!(be instanceof KineticBlockEntityPhysicsAccess access) || !supports(be.getBlockState())) {
            return false;
        }
        Axis axis = axis(be.getBlockState());
        int side = access.bnt$getSuspensionSide();
        int facing = access.bnt$getSuspensionFacing();
        if (Math.abs(side) >= BOGIE) {
            KineticBlockEntity partner = partner(level, pos, be);
            boolean whole = Math.abs(side) == WIDE_BOGIE
                ? supportsWideBogie(be.getBlockState()) && partner != null
                    && sameStation(level, pos, side) && sameStation(level, partner.getBlockPos(), -side)
                : supportsBogie(be.getBlockState()) && partner != null;
            return whole && bogieMounted(level, pos, partner.getBlockPos(), axis, facing);
        }
        Direction up = access.bnt$getSuspensionUp();
        if (!fits(axis, up) || up != Direction.UP && be instanceof KineticBlockEntity kinetic && inTrack(kinetic)) {
            return false;
        }
        return mounted(level, armEnd(level, pos, axis, facing), axis, up, side, facing);
    }

    private static boolean sameStation(Level level, BlockPos pos, int side) {
        BlockPos half = BntCogwheelPairing.partnerPos(level, pos);
        return half != null && level.getBlockEntity(half) instanceof KineticBlockEntityPhysicsAccess access
            && access.bnt$getSuspensionSide() == side;
    }

    public static boolean sharesPivot(Level level, BlockPos pos, Axis axis, Direction up, int side) {
        return facingPiece(level, pos.offset(step(axis, up, side)), axis, up, -side);
    }

    public static KineticBlockEntity partner(Level level, BlockPos pos, BlockEntity be) {
        if (!isBogie(be)) {
            return null;
        }
        int side = ((KineticBlockEntityPhysicsAccess)be).bnt$getSuspensionSide();
        BlockEntity other = level.getBlockEntity(neighbour(pos, be.getBlockState(), side));
        return isBogie(other) && ((KineticBlockEntityPhysicsAccess)other).bnt$getSuspensionSide() == -side && other instanceof KineticBlockEntity kinetic
            ? kinetic
            : null;
    }

    private static boolean facingPiece(Level level, BlockPos pos, Axis axis, int side) {
        return facingPiece(level, pos, axis, Direction.UP, side);
    }

    private static boolean facingPiece(Level level, BlockPos pos, Axis axis, Direction up, int side) {
        BlockEntity be = level.getBlockEntity(pos);
        return hasPiece(be) && axis(be.getBlockState()) == axis && up(be) == up
            && ((KineticBlockEntityPhysicsAccess)be).bnt$getSuspensionSide() == side;
    }

    private static BlockPos step(Axis axis, int side) {
        return step(axis, Direction.UP, side);
    }

    private static BlockPos step(Axis axis, Direction up, int side) {
        Vec3 across = across(axis, up).scale(Integer.signum(side));
        return BlockPos.containing(Math.round(across.x), Math.round(across.y), Math.round(across.z));
    }

    private static boolean hangs(Level level, BlockPos cell) {
        return !level.getBlockState(cell).getCollisionShape(level, cell).isEmpty();
    }

    private static boolean holds(Level level, BlockPos cell, Axis axis, int facing) {
        return hangs(level, rest(cell, axis, facing));
    }

    public static void attach(KineticBlockEntity kinetic, int side, int facing, Direction up) {
        List<KineticBlockEntity> cogs = withWidePartner(kinetic);
        for (KineticBlockEntity cog : cogs) {
            if (isBogie(cog)) {
                detach(cog.getLevel(), cog.getBlockPos(), cog, true);
            }
        }
        for (KineticBlockEntity cog : cogs) {
            if (cog instanceof KineticBlockEntityPhysicsAccess access) {
                access.bnt$setSuspension(side, facing);
                access.bnt$setSuspensionUp(up);
                cog.setChanged();
                cog.sendData();
            }
        }
    }

    public static boolean heldByWidePartner(BlockEntity be) {
        Level level = be.getLevel();
        if (level == null || !(be instanceof KineticBlockEntityPhysicsAccess access) || Math.abs(access.bnt$getSuspensionSide()) == BOGIE) {
            return false;
        }
        BlockPos partnerPos = BntCogwheelPairing.partnerPos(level, be.getBlockPos());
        return partnerPos != null && level.getBlockEntity(partnerPos) instanceof KineticBlockEntityPhysicsAccess partner
            && partner.bnt$getSuspensionSide() != 0;
    }

    private static List<KineticBlockEntity> withWidePartner(KineticBlockEntity kinetic) {
        Level level = kinetic.getLevel();
        BlockPos partnerPos = level == null ? null : BntCogwheelPairing.partnerPos(level, kinetic.getBlockPos());
        return partnerPos != null && level.getBlockEntity(partnerPos) instanceof KineticBlockEntity partner
            && partner instanceof KineticBlockEntityPhysicsAccess
            ? List.of(kinetic, partner)
            : List.of(kinetic);
    }

    public static void attachBogie(KineticBlockEntity kinetic, KineticBlockEntity partner, int toward, int facing) {
        int type = BntCogwheelPairing.isWide(kinetic.getBlockState()) ? WIDE_BOGIE : BOGIE;
        List<KineticBlockEntity> lead = withWidePartner(kinetic);
        List<KineticBlockEntity> cogs = new ArrayList<>(lead);
        cogs.addAll(withWidePartner(partner));
        float drop = 0.0F;
        for (KineticBlockEntity cog : cogs) {
            drop = Math.min(drop, ((KineticBlockEntityPhysicsAccess)cog).bnt$getAlignmentOffsetY());
        }
        for (KineticBlockEntity cog : cogs) {
            if (cog instanceof KineticBlockEntityPhysicsAccess access) {
                access.bnt$setAlignmentOffsetX(0.0F);
                access.bnt$setAlignmentOffsetY(drop);
                access.bnt$setAlignmentOffsetZ(0.0F);
                access.bnt$setSuspension((lead.contains(cog) ? toward : -toward) * type, facing);
                cog.setChanged();
                cog.sendData();
            }
        }
        double spread = mountedSpread(kinetic.getBlockState());
        if (spread > 0.0) {
            spreadBogie(kinetic, partner, spread);
        }
    }

    public static double mountedSpread(BlockState state) {
        return Math.max(0.0, closestBogieSpread(state));
    }

    public static List<KineticBlockEntity> bogieCogs(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof KineticBlockEntity kinetic)) {
            return List.of();
        }
        KineticBlockEntity partner = partner(level, pos, kinetic);
        if (partner == null) {
            return List.of(kinetic);
        }
        List<KineticBlockEntity> cogs = new ArrayList<>(isWideBogie(kinetic) ? withWidePartner(kinetic) : List.of(kinetic));
        cogs.addAll(isWideBogie(kinetic) ? withWidePartner(partner) : List.of(partner));
        return cogs;
    }

    public static int detach(Level level, BlockPos pos, KineticBlockEntity kinetic, boolean drop) {
        if (!(kinetic instanceof KineticBlockEntityPhysicsAccess access) || access.bnt$getSuspensionSide() == 0) {
            return 0;
        }
        int side = Math.abs(access.bnt$getSuspensionSide());
        int pieces = 1;
        List<KineticBlockEntity> cogs = new ArrayList<>(side == BOGIE ? List.of(kinetic) : withWidePartner(kinetic));
        KineticBlockEntity partner = partner(level, pos, kinetic);
        if (partner != null) {
            pieces++;
            cogs.addAll(side == WIDE_BOGIE ? withWidePartner(partner) : List.of(partner));
        }
        for (KineticBlockEntity cog : cogs) {
            if (cog != kinetic && ((KineticBlockEntityPhysicsAccess)cog).bnt$getSuspensionSide() != 0) {
                clear(cog);
            }
        }
        clear(kinetic);
        if (drop) {
            Block.popResource(level, pos, new ItemStack(BitsNTracksItems.SUSPENSION_PIECE.get(), pieces));
        }
        return pieces;
    }

    public static void splitSharedPieces(Level level, Iterable<BlockPos> moving) {
        Map<BlockPos, BlockPos> halves = new HashMap<>();
        for (BlockPos pos : moving) {
            BlockPos partnerPos = sharesPiece(level.getBlockEntity(pos)) ? BntCogwheelPairing.partnerPos(level, pos) : null;
            if (partnerPos != null && sharesPiece(level.getBlockEntity(partnerPos))) {
                halves.put(pos.immutable(), partnerPos.immutable());
            }
        }
        halves.forEach((pos, partnerPos) -> {
            BlockPos giving = BntCogwheelPairing.sideOf(level.getBlockState(pos)) == BntWideSide.NEGATIVE ? pos : partnerPos;
            if (!halves.containsKey(partnerPos) && level.getBlockEntity(giving) instanceof KineticBlockEntity kinetic) {
                clear(kinetic);
            }
        });
    }

    private static boolean sharesPiece(BlockEntity be) {
        return hasPiece(be) && Math.abs(((KineticBlockEntityPhysicsAccess)be).bnt$getSuspensionSide()) != BOGIE;
    }

    private static boolean holdsMountedSpread(KineticBlockEntity kinetic) {
        double mounted = isBogie(kinetic) ? mountedSpread(kinetic.getBlockState()) : 0.0;
        return mounted > 0.0 && Math.abs(bogieSpread(kinetic) - mounted) < 1.0E-4;
    }

    public static void keepOffBogie(KineticBlockEntity bogie, KineticBlockEntity half) {
        if (!isBogie(bogie) || isWideBogie(bogie) || !(half instanceof KineticBlockEntityPhysicsAccess access)) {
            return;
        }
        if (holdsMountedSpread(bogie)) {
            Vec3 across = across(axis(bogie.getBlockState()));
            double offset = across.dot(pivotOffset(bogie));
            access.bnt$setAlignmentOffsetX((float)(across.x * offset));
            access.bnt$setAlignmentOffsetZ((float)(across.z * offset));
        }
        access.bnt$setPivotOffset(0.0F, 0.0F, 0.0F);
    }

    private static void clear(KineticBlockEntity kinetic) {
        if (holdsMountedSpread(kinetic)) {
            spreadCog(kinetic, 0.0);
        }
        ((KineticBlockEntityPhysicsAccess)kinetic).bnt$setSuspension(0, 0);
        ((KineticBlockEntityPhysicsAccess)kinetic).bnt$setPivotOffset(0.0F, 0.0F, 0.0F);
        kinetic.setChanged();
        kinetic.sendData();
    }

    public record Arm(
        Vec3 across, double side, double reachAcross, double reachUp, double length, double upCap, double downCap, double ride, Vec3 up
    ) {
        public double upTravel(double travel) {
            return Math.min(travel, this.upCap);
        }

        public double downTravel(double travel) {
            return Math.min(travel, this.downCap);
        }

        public Vec3 displacement(double rise) {
            double up = Math.max(-this.downCap, Math.min(this.upCap, rise));
            double height = this.reachUp + up;
            double reach = this.swingSide() * Math.sqrt(Math.max(0.0, this.length * this.length - height * height));
            return this.across.scale(reach - this.reachAcross).add(this.up.scale(up));
        }

        public double swingSide() {
            return Math.abs(this.reachAcross) < 1.0E-3 ? -this.side : Math.signum(this.reachAcross);
        }

        public double angle(double rise) {
            return Math.asin(Math.max(-1.0, Math.min(1.0, (this.reachUp + rise) / this.length)));
        }

        public double riseAt(double angle) {
            return this.length * Math.sin(angle) - this.reachUp;
        }
    }

    public static Arm arm(BlockEntity be) {
        if (!hasPiece(be)) {
            return null;
        }
        if (be instanceof BntFlangedCogwheelBlockEntity own && own.getLevel() != null) {
            long tick = BntPonderPhysics.clock(own.getLevel());
            Arm cached = own.cachedArm(tick);
            if (cached == null) {
                cached = computeArm(be);
                own.cacheArm(tick, cached);
            }
            return cached;
        }
        return computeArm(be);
    }

    private static Arm computeArm(BlockEntity be) {
        int side = ((KineticBlockEntityPhysicsAccess)be).bnt$getSuspensionSide();
        return BntRideControl.adjust(be, Math.abs(side) >= BOGIE ? bogieArm(be, side) : arm(be, side));
    }

    public static Arm arm(BlockEntity be, int side) {
        Direction direction = up(be);
        Vec3 up = vector(direction);
        Vec3 across = across(axis(be.getBlockState()), direction);
        KineticBlockEntityPhysicsAccess access = (KineticBlockEntityPhysicsAccess)be;
        Vec3 alignment = new Vec3(access.bnt$getAlignmentOffsetX(), access.bnt$getAlignmentOffsetY(), access.bnt$getAlignmentOffsetZ());
        Vec3 pivot = pivotOffset(be);
        double reachAcross = alignment.subtract(pivot).dot(across) - side * PIVOT;
        double reachUp = alignment.subtract(pivot).dot(up) - PIVOT;
        double length = Math.hypot(reachAcross, reachUp);
        double downCap = length + reachUp;
        double ride = 0.0;
        double halfway = halfwayToFacing(be, side);
        if (halfway > 0.0) {
            double approach = Math.max(0.0, halfway - drawnRadius(be.getBlockState()));
            double spread = Math.max(0.0, Math.abs(reachAcross) - approach);
            downCap = Math.min(downCap, Math.sqrt(Math.max(0.0, length * length - spread * spread)) + reachUp);
            ride = Math.max(0.0, SAG - downCap);
        }
        return new Arm(across, side, reachAcross, reachUp, length, -reachUp, downCap, ride, up);
    }

    public static Vec3 pivotOffset(BlockEntity be) {
        return be instanceof KineticBlockEntityPhysicsAccess access
            ? new Vec3(access.bnt$getPivotOffsetX(), access.bnt$getPivotOffsetY(), access.bnt$getPivotOffsetZ())
            : Vec3.ZERO;
    }

    private static double halfwayToFacing(BlockEntity be, int side) {
        Level level = be.getLevel();
        if (level == null) {
            return 0.0;
        }
        Axis axis = axis(be.getBlockState());
        Direction up = up(be);
        BlockPos end = armEnd(level, be.getBlockPos(), axis, ((KineticBlockEntityPhysicsAccess)be).bnt$getSuspensionFacing());
        for (int cells = 1; cells <= 2; cells++) {
            if (facingPiece(level, end.offset(step(axis, up, side).multiply(cells)), axis, up, -side)) {
                return cells * 0.5;
            }
        }
        return 0.0;
    }

    private static Arm bogieArm(BlockEntity be, int side) {
        int toward = Integer.signum(side);
        Vec3 across = across(axis(be.getBlockState()));
        double rise = bogieRise(be.getBlockState());
        double reachAcross = -toward * (bogieReach(be.getBlockState()) + bogieSpread(be));
        double reachUp = -rise - pivotOffset(be).y;
        double length = Math.hypot(reachAcross, reachUp);
        double radius = drawnRadius(be.getBlockState());
        double droop = Math.max(0.0, Math.sqrt(Math.max(0.0, length * length - radius * radius)) + reachUp);
        return new Arm(across, toward, reachAcross, reachUp, length, Math.max(0.0, rise - reachUp), droop, SAG, new Vec3(0.0, 1.0, 0.0));
    }

    private static double drawnRadius(BlockState state) {
        return CogwheelSize.of(state.getBlock()).drawnRadius();
    }

    public static double bogieSpread(BlockEntity be) {
        if (!(be instanceof KineticBlockEntityPhysicsAccess access) || !supports(be.getBlockState())) {
            return 0.0;
        }
        Vec3 across = across(axis(be.getBlockState()));
        int toward = Integer.signum(access.bnt$getSuspensionSide());
        return -toward * (across.x * access.bnt$getAlignmentOffsetX() + across.z * access.bnt$getAlignmentOffsetZ() - across.dot(pivotOffset(be)));
    }

    public static double closestBogieSpread(BlockState state) {
        double reach = bogieReach(state);
        double flange = CogwheelSize.of(state.getBlock()).flangeRadius();
        return Math.max(flange - reach, Math.min(0.0, drawnRadius(state) - reach));
    }

    public static void spreadBogie(KineticBlockEntity kinetic, KineticBlockEntity partner, double spread) {
        List<KineticBlockEntity> cogs = new ArrayList<>(withWidePartner(kinetic));
        cogs.addAll(withWidePartner(partner));
        for (KineticBlockEntity cog : cogs) {
            spreadCog(cog, spread);
        }
    }

    private static void spreadCog(KineticBlockEntity cog, double spread) {
        if (cog instanceof KineticBlockEntityPhysicsAccess access) {
            Vec3 across = across(axis(cog.getBlockState()));
            double offset = -Integer.signum(access.bnt$getSuspensionSide()) * spread + across.dot(pivotOffset(cog));
            access.bnt$setAlignmentOffsetX((float)(across.x * offset));
            access.bnt$setAlignmentOffsetZ((float)(across.z * offset));
            cog.setChanged();
            cog.sendData();
        }
    }

    public static double travel(BlockEntity be) {
        return CogwheelSizeHelper.getSuspensionRest(be.getBlockState().getBlock(), be);
    }

    public static Vec3 displacement(BlockEntity be, double drop) {
        Arm arm = arm(be);
        return arm == null ? new Vec3(0.0, -drop, 0.0) : arm.displacement(-drop);
    }

    public static double rideShift(BlockEntity be) {
        Arm adjusted = arm(be);
        if (adjusted == null || BntRideControl.controllerOf(be) == null) {
            return 0.0;
        }
        int side = ((KineticBlockEntityPhysicsAccess)be).bnt$getSuspensionSide();
        Arm natural = Math.abs(side) >= BOGIE ? bogieArm(be, side) : arm(be, side);
        return adjusted.ride() - natural.ride();
    }

    public static Vec3 restDisplacement(BlockEntity be) {
        Arm arm = arm(be);
        return arm == null ? Vec3.ZERO : arm.displacement(arm.ride());
    }
}
