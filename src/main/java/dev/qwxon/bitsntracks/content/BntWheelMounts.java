package dev.qwxon.bitsntracks.content;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.access.BntWheelMountAccess;
import dev.qwxon.bitsntracks.interaction.BntToolMessages;
import dev.qwxon.bitsntracks.index.BitsNTracksAdvancements;
import dev.qwxon.bitsntracks.interaction.BntToolSounds;
import dev.qwxon.bitsntracks.physics.BntTuning;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

public final class BntWheelMounts {
    public static final String OFFSET_OUT = "BntWheelOffsetOut";
    public static final String OFFSET_UP = "BntWheelOffsetUp";
    public static final String OFFSET_ACROSS = "BntWheelOffsetAcross";
    public static final String WHOLE = "BntWheelWhole";
    public static final String SPRING_HIDDEN = "BntSpringHidden";
    public static final String HIDDEN_PARTS = "BntMountHidden";
    public static final ModelProperty<Boolean> HOUSING_HIDDEN = new ModelProperty<>();
    public static final String TUNING = "BntMountTuning";
    public static final String SIZE = "BntWheelSize";
    public static final float LIMIT = 2.0F;
    public static final int STOCK_SIZE = 100;
    public static final int MIN_SIZE = 50;
    public static final int MAX_SIZE = 200;
    private static final int SIZE_STEP = 10;
    private static final double AIR_EXTENSION = 0.65;
    private static final double PROBE_MARGIN = 1.0;
    private static final double BURIED_DEPTH = 0.05;

    private BntWheelMounts() {
    }

    public static boolean is(@Nullable BlockEntity be) {
        return be instanceof BntWheelMountAccess && be.getBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING)
            && BntMountOwnership.active(be);
    }

    public static boolean is(BlockGetter level, @Nullable BlockPos pos) {
        return pos != null && is(level.getBlockEntity(pos));
    }

    public static Direction facing(BlockState state) {
        return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
    }

    public static boolean tuned(BntWheelMountAccess access) {
        return access.bnt$getWheelOut() != 0.0F || access.bnt$getWheelUp() != 0.0F || access.bnt$getWheelAcross() != 0.0F
            || access.bnt$getHiddenParts() != 0 || access.bnt$getWheelSize() != STOCK_SIZE
            || access.bnt$getMountTuning(BntTuning.TRAVEL) != BntTuning.DEFAULT;
    }

    public static boolean hasParts(@Nullable BlockEntity be) {
        return is(be) && !BntNarrowRoads.owns(be.getBlockState());
    }

    public static int clampSize(int size) {
        return Mth.clamp(size, MIN_SIZE, MAX_SIZE);
    }

    public static float scale(BlockEntity be) {
        return be instanceof BntWheelMountAccess access && BntMountOwnership.active(be) ? access.bnt$getWheelSize() / (float)STOCK_SIZE : 1.0F;
    }

    public static double probeLength(BntWheelMountAccess access, double stock, double radius) {
        return Math.max(stock, radius + AIR_EXTENSION + extraTravel(access) + PROBE_MARGIN);
    }

    public static double extraTravel(BntWheelMountAccess access) {
        return Math.max(0.0, AIR_EXTENSION * (BntTuning.TRAVEL.mountScale(access.bnt$getMountTuning(BntTuning.TRAVEL)) - 1.0));
    }

    public static double extraClearance(BlockEntity be, double radius) {
        if (!(be instanceof BntWheelMountAccess access) || !BntMountOwnership.active(be)) {
            return 0.0;
        }
        double grown = radius * (scale(be) - 1.0) * (BntNarrowRoads.centered(be.getBlockState()) ? 1.5 : 1.0);
        return Math.max(0.0, grown - access.bnt$getWheelUp());
    }

    public static Vec3 plotOffset(BlockState state, BntWheelMountAccess access) {
        Direction facing = facing(state);
        Vec3 out = Vec3.atLowerCornerOf(facing.getNormal()).scale(access.bnt$getWheelOut());
        Vec3 across = Vec3.atLowerCornerOf(facing.getClockWise().getNormal()).scale(access.bnt$getWheelAcross());
        return out.add(across).add(0.0, access.bnt$getWheelUp(), 0.0);
    }

    public static Vec3 shifted(BlockEntity be, Vec3 centre) {
        if (!(be instanceof BntWheelMountAccess access) || !is(be)) {
            return centre;
        }
        BlockState state = be.getBlockState();
        Vec3 stock = BntMountOwnership.takesOver() ? be.getBlockPos().relative(facing(state)).getCenter() : centre;
        return stock.add(plotOffset(state, access));
    }

    public static double buriedLift(BlockEntity be, Vec3 centre) {
        if (!(be instanceof BntWheelMountAccess access) || !BntMountOwnership.active(be) || access.bnt$getWheelUp() >= 0.0F || be.getLevel() == null) {
            return 0.0;
        }
        ClipContext clip = new ClipContext(centre, centre.subtract(0.0, BURIED_DEPTH, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty());
        ((ClipContextExtension)clip).sable$setIgnoredSubLevel(Sable.HELPER.getContaining(be));
        return be.getLevel().clip(clip).getType() == HitResult.Type.MISS ? 0.0 : -access.bnt$getWheelUp();
    }

    public static float offset(BlockEntity be, Axis axis) {
        BntWheelMountAccess access = (BntWheelMountAccess)be;
        Direction facing = facing(be.getBlockState());
        if (axis == facing.getAxis()) {
            return access.bnt$getWheelOut();
        }
        if (axis == Axis.Y) {
            return access.bnt$getWheelUp();
        }
        return access.bnt$getWheelAcross() * facing.getClockWise().getAxisDirection().getStep();
    }

    public static List<BlockEntity> mounts(Level level, BlockPos pos, boolean whole) {
        BlockEntity aimed = level.getBlockEntity(pos);
        if (!is(aimed)) {
            return List.of();
        }
        List<BlockEntity> result = new ArrayList<>();
        result.add(aimed);
        if (whole && Sable.HELPER.getContaining(aimed) instanceof SubLevel subLevel) {
            for (BlockEntitySubLevelActor actor : subLevel.getPlot().getBlockEntityActors()) {
                if (actor instanceof BlockEntity be && be != aimed && !be.isRemoved() && is(be)) {
                    result.add(be);
                }
            }
        }
        return result;
    }

    public static boolean moves(BlockEntity mount, Axis axle, Axis axis) {
        return axis == axle || axis == Axis.Y || facing(mount.getBlockState()).getClockWise().getAxis() == axis;
    }

    public static void nudge(Level level, Player player, BlockPos pos, Axis axis, int steps, boolean whole) {
        BlockEntity aimed = level.getBlockEntity(pos);
        if (steps == 0 || !is(aimed)) {
            return;
        }
        float delta = CogAlignmentLeverItem.STEP * steps;
        Axis axle = facing(aimed.getBlockState()).getAxis();
        int moved = 0;
        for (BlockEntity be : mounts(level, pos, whole)) {
            if (!moves(be, axle, axis)) {
                continue;
            }
            BntWheelMountAccess access = (BntWheelMountAccess)be;
            float out = access.bnt$getWheelOut();
            float up = access.bnt$getWheelUp();
            float across = access.bnt$getWheelAcross();
            if (axis == axle) {
                out = clamp(out + delta);
            } else if (axis == Axis.Y) {
                up = clamp(up + delta);
            } else {
                across = clamp(across + delta * facing(be.getBlockState()).getClockWise().getAxisDirection().getStep());
            }
            if (out != access.bnt$getWheelOut() || up != access.bnt$getWheelUp() || across != access.bnt$getWheelAcross()) {
                access.bnt$setWheelOffset(out, up, across);
                sync(be);
                moved++;
            }
        }
        if (moved == 0) {
            BntToolSounds.refuse(player);
            return;
        }
        BntToolSounds.adjust(level, pos, (offset(aimed, axis) + LIMIT) / (2.0F * LIMIT));
        if (whole) {
            BntToolMessages.send(player, Component.translatable(moved == 1
                ? "bits_n_tracks.tool_panel.message.wheels_moved.single"
                : "bits_n_tracks.tool_panel.message.wheels_moved", moved));
        }
    }

    public static void tune(Level level, Player player, BlockPos pos, BntTuning setting, int step, boolean whole) {
        if (!(level.getBlockEntity(pos) instanceof BntWheelMountAccess target) || !is(level, pos)) {
            return;
        }
        int value = BntTuning.clamp(target.bnt$getMountTuning(setting) + step);
        if (value == target.bnt$getMountTuning(setting) && !whole) {
            BntToolSounds.refuse(player);
            return;
        }
        List<BlockEntity> mounts = mounts(level, pos, whole);
        for (BlockEntity be : mounts) {
            BntWheelMountAccess access = (BntWheelMountAccess)be;
            if (access.bnt$getMountTuning(setting) != value) {
                access.bnt$setMountTuning(setting, value);
                sync(be);
            }
        }
        BntToolSounds.adjust(level, pos, (float)(value - BntTuning.MIN) / (BntTuning.MAX - BntTuning.MIN));
        BitsNTracksAdvancements.TUNING.award(player);
        if (whole) {
            BntToolMessages.send(player, Component.translatable(mounts.size() == 1
                ? "bits_n_tracks.tool_panel.message.wheels_tuned.single"
                : "bits_n_tracks.tool_panel.message.wheels_tuned", mounts.size()));
        }
    }

    public static void resize(Level level, Player player, BlockPos pos, int direction, boolean whole) {
        if (direction == 0 || !(level.getBlockEntity(pos) instanceof BntWheelMountAccess target) || !is(level, pos)) {
            return;
        }
        int size = clampSize(target.bnt$getWheelSize() + Integer.signum(direction) * SIZE_STEP);
        if (size == target.bnt$getWheelSize() && !whole) {
            BntToolSounds.refuse(player);
            return;
        }
        List<BlockEntity> mounts = mounts(level, pos, whole);
        int changed = 0;
        for (BlockEntity be : mounts) {
            BntWheelMountAccess access = (BntWheelMountAccess)be;
            if (access.bnt$getWheelSize() != size) {
                access.bnt$setWheelSize(size);
                sync(be);
                changed++;
            }
        }
        if (changed == 0) {
            BntToolSounds.refuse(player);
            return;
        }
        BntToolSounds.adjust(level, pos, (float)(size - MIN_SIZE) / (MAX_SIZE - MIN_SIZE));
        if (whole) {
            BntToolMessages.send(player, Component.translatable(mounts.size() == 1
                ? "bits_n_tracks.tool_panel.message.wheels_resized.single"
                : "bits_n_tracks.tool_panel.message.wheels_resized", mounts.size()));
        }
    }

    public static boolean hidden(BntWheelMountAccess access, BntMountPart part) {
        return part.in(access.bnt$getHiddenParts());
    }

    public static void togglePart(Level level, Player player, BlockPos pos, BntMountPart part, boolean whole) {
        if (!(level.getBlockEntity(pos) instanceof BntWheelMountAccess target) || !hasParts(level.getBlockEntity(pos))) {
            return;
        }
        boolean hide = !hidden(target, part);
        List<BlockEntity> mounts = mounts(level, pos, whole).stream().filter(BntWheelMounts::hasParts).toList();
        for (BlockEntity be : mounts) {
            BntWheelMountAccess access = (BntWheelMountAccess)be;
            if (hidden(access, part) != hide) {
                access.bnt$setHiddenParts(access.bnt$getHiddenParts() ^ part.bit());
                sync(be);
            }
        }
        BntToolSounds.toggle(level, pos, !hide);
        if (whole) {
            String key = "bits_n_tracks.tool_panel.message.mount_part." + (hide ? "hidden" : "shown");
            BntToolMessages.send(player, mounts.size() == 1
                ? Component.translatable(key + ".single", Component.translatable(part.rowKey()))
                : Component.translatable(key, Component.translatable(part.rowKey()), mounts.size()));
        }
    }

    public static void setWhole(Level level, Player player, BlockPos pos, boolean wholeWheel, boolean whole) {
        if (!(level.getBlockEntity(pos) instanceof BntWheelMountAccess target) || !hasParts(level.getBlockEntity(pos))
            || !whole && target.bnt$isWheelWhole() == wholeWheel) {
            BntToolSounds.refuse(player);
            return;
        }
        List<BlockEntity> mounts = mounts(level, pos, whole).stream().filter(BntWheelMounts::hasParts).toList();
        for (BlockEntity be : mounts) {
            BntWheelMountAccess access = (BntWheelMountAccess)be;
            if (access.bnt$isWheelWhole() != wholeWheel) {
                access.bnt$setWheelWhole(wholeWheel);
                sync(be);
            }
        }
        BntToolSounds.toggle(level, pos, wholeWheel);
        if (whole) {
            String key = "bits_n_tracks.tool_panel.message.moves." + (wholeWheel ? "whole" : "wheel");
            BntToolMessages.send(player, Component.translatable(mounts.size() == 1 ? key + ".single" : key, mounts.size()));
        }
    }

    public static void reset(Level level, Player player, BlockPos pos, boolean whole) {
        List<BlockEntity> mounts = mounts(level, pos, whole);
        if (mounts.isEmpty()) {
            return;
        }
        for (BlockEntity be : mounts) {
            BntWheelMountAccess access = (BntWheelMountAccess)be;
            boolean changed = tuned(access) || access.bnt$isWheelWhole();
            for (BntTuning setting : BntTuning.values()) {
                changed |= access.bnt$getMountTuning(setting) != BntTuning.DEFAULT;
            }
            if (changed) {
                access.bnt$setWheelOffset(0.0F, 0.0F, 0.0F);
                access.bnt$setWheelWhole(false);
                access.bnt$setHiddenParts(0);
                access.bnt$setWheelSize(STOCK_SIZE);
                for (BntTuning setting : BntTuning.values()) {
                    access.bnt$setMountTuning(setting, BntTuning.DEFAULT);
                }
                sync(be);
            }
        }
        BntToolSounds.reset(level, pos);
        BntToolMessages.send(player, Component.translatable(whole
            ? "bits_n_tracks.tool_panel.message.reset.mounts"
            : "bits_n_tracks.tool_panel.message.reset.mount"));
    }

    private static float clamp(float value) {
        return Mth.clamp(Math.round(value / CogAlignmentLeverItem.STEP) * CogAlignmentLeverItem.STEP, -LIMIT, LIMIT);
    }

    private static void sync(BlockEntity be) {
        be.setChanged();
        if (be instanceof KineticBlockEntity kinetic) {
            kinetic.sendData();
        }
    }
}
