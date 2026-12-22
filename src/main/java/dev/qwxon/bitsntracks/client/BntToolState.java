package dev.qwxon.bitsntracks.client;

import dev.qwxon.bitsntracks.content.BntCogwheelShafts;
import dev.qwxon.bitsntracks.content.BntLeverMode;
import dev.qwxon.bitsntracks.content.BntMountPart;
import dev.qwxon.bitsntracks.content.CogAlignmentLeverItem;
import dev.qwxon.bitsntracks.content.BntCogwheels;
import dev.qwxon.bitsntracks.content.BntWheelMounts;
import dev.qwxon.bitsntracks.content.SuspensionToolItem;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltTension;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntTrackPlane;
import dev.qwxon.bitsntracks.content.suspension.BntSuspension;
import dev.qwxon.bitsntracks.interaction.BntBeltTensionPayload;
import dev.qwxon.bitsntracks.interaction.BntLeverPayload;
import dev.qwxon.bitsntracks.interaction.BntReach;
import dev.qwxon.bitsntracks.interaction.BntTuningPayload;
import dev.qwxon.bitsntracks.interaction.BntToolMessages;
import dev.qwxon.bitsntracks.physics.BntTuning;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

@OnlyIn(Dist.CLIENT)
public final class BntToolState {
    private static final long RESET_WINDOW_MILLIS = 3000L;
    private static final int TENSION_STEPS_PER_TICK = 4;

    @Nullable
    static BlockPos leverCog;
    @Nullable
    static BlockPos leverChain;
    @Nullable
    static BlockPos tunerCog;
    @Nullable
    static BlockPos resetArmed;
    private static long resetArmedAt;
    private static int axisRow;
    private static int mountPart;
    private static int pendingOffset;
    private static int pendingTension;
    private static int pendingTuning;
    @Nullable
    private static ClientLevel lastLevel;

    private BntToolState() {
    }

    @Nullable
    public static BlockPos tunerTarget() {
        return tunerCog;
    }

    static Axis[] axes(Axis blockAxis) {
        return blockAxis == Axis.Y
            ? new Axis[]{Axis.Y, Axis.X, Axis.Z}
            : new Axis[]{blockAxis, Axis.Y, blockAxis == Axis.X ? Axis.Z : Axis.X};
    }

    static String axisKey(Axis blockAxis, Axis axis) {
        if (axis == blockAxis) {
            return "bits_n_tracks.tool_panel.axis.along";
        }
        if (blockAxis == Axis.Y) {
            return axis == Axis.X ? "bits_n_tracks.tool_panel.axis.east_west" : "bits_n_tracks.tool_panel.axis.north_south";
        }
        return axis == Axis.Y ? "bits_n_tracks.tool_panel.axis.vertical" : "bits_n_tracks.tool_panel.axis.across";
    }

    static boolean axisAllowed(ClientLevel level, BlockPos pos, Axis blockAxis, Axis axis) {
        return axis != blockAxis || !BntSuspension.isBogie(level.getBlockEntity(pos));
    }

    @Nullable
    static Axis blockAxis(ClientLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (BntWheelMounts.is(level, pos)) {
            return BntWheelMounts.facing(state).getAxis();
        }
        return state.hasProperty(BlockStateProperties.AXIS) ? state.getValue(BlockStateProperties.AXIS) : null;
    }

    @Nullable
    static Direction aimedShaft(ClientLevel level, @Nullable BlockPos pos) {
        if (pos == null) {
            return null;
        }
        List<Direction> ends = BntCogwheelShafts.outerEnds(level.getBlockState(pos));
        if (ends.size() < 2) {
            return ends.isEmpty() ? null : ends.get(0);
        }
        if (!(Minecraft.getInstance().hitResult instanceof BlockHitResult hit) || !hit.getBlockPos().equals(pos)) {
            return null;
        }
        Axis axis = ends.get(0).getAxis();
        if (hit.getDirection().getAxis() == axis) {
            return hit.getDirection();
        }
        Vec3 local = hit.getLocation().subtract(BntToolVisuals.drawnCentre(level, pos));
        return Direction.fromAxisAndDirection(axis, local.get(axis) < 0.0 ? AxisDirection.NEGATIVE : AxisDirection.POSITIVE);
    }

    static int pivotRow(ClientLevel level, BlockPos pos) {
        Axis blockAxis = blockAxis(level, pos);
        return blockAxis == null ? 0 : Math.min(axisRow, axes(blockAxis).length - 1);
    }

    static void cyclePivot(ClientLevel level, BlockPos pos, int direction) {
        Axis blockAxis = blockAxis(level, pos);
        if (blockAxis != null) {
            axisRow = Math.floorMod(pivotRow(level, pos) + direction, axes(blockAxis).length);
        }
    }

    static boolean hasTrackRow(ClientLevel level, BlockPos pos) {
        return !BntWheelMounts.is(level, pos) && BntTrackPlane.onTrack(level, pos);
    }

    static boolean hasMovesRow(ClientLevel level, BlockPos pos) {
        return BntWheelMounts.hasParts(level.getBlockEntity(pos));
    }

    static boolean hasFitRow(ClientLevel level, BlockPos pos) {
        return hasTrackRow(level, pos) && BntTrackPlane.straight(level, pos);
    }

    static boolean onTrackRow(ClientLevel level, BlockPos pos) {
        Axis blockAxis = blockAxis(level, pos);
        return blockAxis != null && axisRow(level, pos) == axes(blockAxis).length;
    }

    static boolean onFitRow(ClientLevel level, BlockPos pos) {
        Axis blockAxis = blockAxis(level, pos);
        return blockAxis != null && axisRow(level, pos) == axes(blockAxis).length + 1;
    }

    private static boolean rowAllowed(ClientLevel level, BlockPos pos, Axis blockAxis, int row) {
        Axis[] axes = axes(blockAxis);
        return row < axes.length ? axisAllowed(level, pos, blockAxis, axes[row])
            : row == axes.length ? hasTrackRow(level, pos) || hasMovesRow(level, pos) : hasFitRow(level, pos);
    }

    static int axisRow(ClientLevel level, BlockPos pos) {
        Axis blockAxis = blockAxis(level, pos);
        if (blockAxis == null) {
            return 0;
        }
        int rows = axes(blockAxis).length + 2;
        for (int i = 0; i < rows; i++) {
            int row = Math.floorMod(axisRow + i, rows);
            if (rowAllowed(level, pos, blockAxis, row)) {
                return row;
            }
        }
        return 0;
    }

    static void cycleAxis(ClientLevel level, BlockPos pos, int direction) {
        Axis blockAxis = blockAxis(level, pos);
        if (blockAxis == null) {
            return;
        }
        int rows = axes(blockAxis).length + 2;
        int row = axisRow(level, pos);
        for (int i = 1; i <= rows; i++) {
            int next = Math.floorMod(row + i * direction, rows);
            if (rowAllowed(level, pos, blockAxis, next)) {
                axisRow = next;
                return;
            }
        }
    }

    static BntMountPart mountPart() {
        return BntMountPart.byIndex(mountPart);
    }

    static void cycleMountPart(int direction) {
        mountPart = Math.floorMod(mountPart + direction, BntMountPart.count());
    }

    static void selectLeverCog(@Nullable BlockPos pos) {
        leverCog = pos;
        pendingOffset = 0;
    }

    static void selectLeverChain(@Nullable BlockPos pos) {
        leverChain = pos;
        pendingTension = 0;
    }

    static void selectTunerCog(@Nullable BlockPos pos) {
        tunerCog = pos;
        pendingTuning = 0;
    }

    static boolean armReset(BlockPos pos) {
        long now = Util.getMillis();
        if (pos.equals(resetArmed) && now - resetArmedAt < RESET_WINDOW_MILLIS) {
            resetArmed = null;
            return true;
        }
        resetArmed = pos.immutable();
        resetArmedAt = now;
        return false;
    }

    static boolean resetArmedFor(BlockPos pos) {
        return pos.equals(resetArmed) && Util.getMillis() - resetArmedAt < RESET_WINDOW_MILLIS;
    }

    static void addOffsetSteps(int steps) {
        pendingOffset += steps;
    }

    static void addTensionSteps(int steps) {
        pendingTension += steps;
    }

    static void addTuningSteps(int steps) {
        pendingTuning += steps;
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null || level != lastLevel) {
            lastLevel = level;
            clearLever();
            selectTunerCog(null);
            BntToolMessages.clear();
            return;
        }

        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof CogAlignmentLeverItem) {
            BntLeverMode mode = CogAlignmentLeverItem.mode(stack);
            if (mode != BntLeverMode.OFFSET && mode != BntLeverMode.PIVOT || !validCog(level, player, leverCog)
                || mode == BntLeverMode.PIVOT && leverCog != null && !CogAlignmentLeverItem.pivotable(level.getBlockEntity(leverCog))) {
                selectLeverCog(null);
            }
            if (mode != BntLeverMode.TENSION || leverChain != null
                && (!BntCogwheels.isOwnChain(level, leverChain) || !BntReach.track(level, player, leverChain))) {
                selectLeverChain(null);
            }
            if (mode != BntLeverMode.RESET) {
                resetArmed = null;
            }
            flushLever(stack);
        } else {
            clearLever();
        }

        if (stack.getItem() instanceof SuspensionToolItem) {
            if (tunerCog != null && (!BntTuning.tunable(level.getBlockEntity(tunerCog)) || !BntReach.block(level, player, tunerCog))) {
                selectTunerCog(null);
            }
            if (tunerCog != null && pendingTuning != 0) {
                PacketDistributor.sendToServer(new BntTuningPayload(
                    tunerCog, SuspensionToolItem.setting(stack).ordinal(), pendingTuning, SuspensionToolItem.wholeTrack(stack)));
                pendingTuning = 0;
            }
        } else {
            selectTunerCog(null);
        }
    }

    private static void flushLever(ItemStack stack) {
        ClientLevel level = Minecraft.getInstance().level;
        if (leverCog != null && pendingOffset != 0 && level != null) {
            Axis blockAxis = blockAxis(level, leverCog);
            if (blockAxis != null && CogAlignmentLeverItem.mode(stack) == BntLeverMode.PIVOT) {
                Axis axis = axes(blockAxis)[pivotRow(level, leverCog)];
                PacketDistributor.sendToServer(new BntLeverPayload(
                    leverCog, BntLeverPayload.PIVOT, axis.ordinal(), pendingOffset, CogAlignmentLeverItem.wholeTrack(stack)));
            } else if (blockAxis != null && onTrackRow(level, leverCog) && hasMovesRow(level, leverCog)) {
                PacketDistributor.sendToServer(new BntLeverPayload(
                    leverCog, BntLeverPayload.MOVES_WHOLE, 0, pendingOffset, CogAlignmentLeverItem.wholeTrack(stack)));
            } else if (blockAxis != null && onTrackRow(level, leverCog)) {
                PacketDistributor.sendToServer(new BntLeverPayload(leverCog, BntLeverPayload.TRACK_PLANE, 0, pendingOffset, true));
            } else if (blockAxis != null && onFitRow(level, leverCog)) {
                PacketDistributor.sendToServer(new BntLeverPayload(leverCog, BntLeverPayload.TRACK_FIT, 0, pendingOffset, false));
            } else if (blockAxis != null) {
                Axis axis = axes(blockAxis)[axisRow(level, leverCog)];
                PacketDistributor.sendToServer(new BntLeverPayload(
                    leverCog, BntLeverPayload.OFFSET, axis.ordinal(), pendingOffset, CogAlignmentLeverItem.wholeTrack(stack)));
            }
            pendingOffset = 0;
        }
        if (leverChain != null && pendingTension != 0) {
            int steps = Math.min(Math.abs(pendingTension), TENSION_STEPS_PER_TICK);
            for (int i = 0; i < steps; i++) {
                PacketDistributor.sendToServer(new BntBeltTensionPayload(leverChain, pendingTension > 0));
            }
            pendingTension -= Integer.signum(pendingTension) * steps;
        }
    }

    private static void clearLever() {
        selectLeverCog(null);
        selectLeverChain(null);
        resetArmed = null;
    }

    private static boolean validCog(ClientLevel level, LocalPlayer player, @Nullable BlockPos pos) {
        return pos != null && (BntCogwheels.isOwnCogwheel(level, pos) || BntWheelMounts.is(level, pos)) && BntReach.block(level, player, pos);
    }

    @Nullable
    static BlockPos chainController(ClientLevel level, BlockPos pos) {
        BlockPos controller = BntBeltTension.controllerPos(level, pos);
        return BntCogwheels.isOwnChain(level, controller) ? controller : null;
    }
}
