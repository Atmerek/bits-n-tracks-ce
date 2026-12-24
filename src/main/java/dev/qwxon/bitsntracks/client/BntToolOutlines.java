package dev.qwxon.bitsntracks.client;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.access.KineticBlockEntityPhysicsAccess;
import dev.qwxon.bitsntracks.content.BntCogwheelPairing;
import dev.qwxon.bitsntracks.content.BntCogwheelShafts;
import dev.qwxon.bitsntracks.content.BntCogwheelWidth;
import dev.qwxon.bitsntracks.content.BntLeverMode;
import dev.qwxon.bitsntracks.content.BntLeverZone;
import dev.qwxon.bitsntracks.content.CogAlignmentLeverItem;
import dev.qwxon.bitsntracks.content.BntCogwheels;
import dev.qwxon.bitsntracks.content.SuspensionToolItem;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltTension;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainEngagement;
import dev.qwxon.bitsntracks.content.suspension.BntSuspension;
import dev.qwxon.bitsntracks.content.suspension.BntSuspensionPieceItem;
import dev.qwxon.bitsntracks.interaction.BntCogwheelInteraction;
import dev.qwxon.bitsntracks.content.BntWheelMounts;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import org.jetbrains.annotations.Nullable;

@OnlyIn(Dist.CLIENT)
public final class BntToolOutlines {
    private static final int MAX_OUTLINES = 64;
    private static final double SHAFT_STUB = 2.0 / 16.0;
    private static final double SHAFT_RADIUS = 2.0 / 16.0;
    private static final long REACHABLE_REFRESH = 10L;
    private static BlockPos reachablePos;
    private static int reachableRoute;
    private static long reachableTick;
    private static Map<Direction, BntChainEngagement.Reach> reachable = Map.of();

    private BntToolOutlines() {
    }

    public static void onHighlight(RenderHighlightEvent.Block event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null) {
            return;
        }
        Item item = player.getMainHandItem().getItem();
        if ((item instanceof CogAlignmentLeverItem || item instanceof SuspensionToolItem || item instanceof BntSuspensionPieceItem)
            && BntCogwheels.isOwnCogwheel(level, event.getTarget().getBlockPos())) {
            event.setCanceled(true);
        }
        ItemStack stack = player.getMainHandItem();
        if (item instanceof CogAlignmentLeverItem && BntWheelMounts.is(level, event.getTarget().getBlockPos())) {
            if (outlinesMounts(CogAlignmentLeverItem.mode(stack), level.getBlockEntity(event.getTarget().getBlockPos()))) {
                event.setCanceled(true);
            }
        }
        if (item instanceof SuspensionToolItem && BntWheelMounts.is(level, event.getTarget().getBlockPos())) {
            event.setCanceled(true);
        }
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof CogAlignmentLeverItem) {
            lever(level, CogAlignmentLeverItem.mode(stack), CogAlignmentLeverItem.wholeTrack(stack));
        } else if (stack.getItem() instanceof SuspensionToolItem) {
            tuner(level, SuspensionToolItem.wholeTrack(stack));
        }
    }

    private static void leverMounts(ClientLevel level, BntLeverMode mode, boolean wholeTrack) {
        BlockPos aimed = BntToolInput.aimedMount(level);
        BlockPos chosen = switch (mode) {
            case OFFSET -> BntToolState.leverCog;
            case RESET -> BntToolState.resetArmed != null && BntToolState.resetArmedFor(BntToolState.resetArmed) ? BntToolState.resetArmed : null;
            default -> null;
        };
        if (BntWheelMounts.is(level, chosen)) {
            mounts(level, moved(level, chosen, mode, BntWheelMounts.mounts(level, chosen, wholeTrack)), "bnt_tool_selected_mount_",
                mode == BntLeverMode.RESET ? BntToolVisuals.WARNING : BntToolVisuals.SELECTED, BntToolVisuals.BOLD);
        }
        if (aimed != null && !aimed.equals(chosen) && outlinesMounts(mode, level.getBlockEntity(aimed))) {
            mounts(level, moved(level, aimed, mode, BntWheelMounts.mounts(level, aimed, wholeTrack)),
                "bnt_tool_hover_mount_", BntToolVisuals.HOVER, BntToolVisuals.THIN);
        }
    }

    private static boolean outlinesMounts(BntLeverMode mode, @Nullable BlockEntity mount) {
        return mode == BntLeverMode.OFFSET || mode == BntLeverMode.RESET || mode == BntLeverMode.WIDTH
            || mode == BntLeverMode.VISIBILITY && BntWheelMounts.hasParts(mount);
    }

    private static List<BlockEntity> moved(ClientLevel level, BlockPos pos, BntLeverMode mode, List<BlockEntity> mounts) {
        if (mode == BntLeverMode.VISIBILITY) {
            return mounts.stream().filter(BntWheelMounts::hasParts).toList();
        }
        Axis axle = BntToolState.blockAxis(level, pos);
        if (mode != BntLeverMode.OFFSET || axle == null) {
            return mounts;
        }
        Axis[] axes = BntToolState.axes(axle);
        int row = BntToolState.axisRow(level, pos);
        if (row >= axes.length) {
            return mounts.stream().filter(BntWheelMounts::hasParts).toList();
        }
        Axis axis = axes[row];
        return mounts.stream().filter(be -> BntWheelMounts.moves(be, axle, axis)).toList();
    }

    private static void mounts(ClientLevel level, List<BlockEntity> mounts, String slot, int colour, float width) {
        int index = 0;
        for (BlockEntity be : mounts) {
            if (index >= MAX_OUTLINES) {
                return;
            }
            BntToolVisuals.cog(slot + index++, level, be.getBlockPos(), colour, width);
            BntToolVisuals.box(slot + index++, BntWheelMountRenderer.wheelBox(be).inflate(width), colour, width);
        }
    }

    private static void lever(ClientLevel level, BntLeverMode mode, boolean wholeTrack) {
        leverMounts(level, mode, wholeTrack);
        BlockPos aimed = BntToolInput.aimedCog(level);
        switch (mode) {
            case OFFSET -> {
                BlockPos selected = BntWheelMounts.is(level, BntToolState.leverCog) ? null : BntToolState.leverCog;
                Set<BlockPos> chosen = selected == null ? Set.of()
                    : BntToolState.onTrackRow(level, selected) ? trackWithPartners(level, selected)
                    : BntToolState.onFitRow(level, selected) ? withPartner(level, selected)
                    : wholeTrack ? movedWith(level, selected) : withFollowers(level, selected);
                selected(level, chosen, BntToolVisuals.SELECTED);
                if (aimed != null && !chosen.contains(aimed)) {
                    hover(level, wholeTrack ? movedWith(level, aimed) : withFollowers(level, aimed));
                }
            }
            case PIVOT -> {
                BlockPos selected = BntToolState.leverCog;
                Set<BlockPos> chosen = selected == null ? Set.of() : pivotedWith(level, selected, wholeTrack);
                pieces(level, chosen, "bnt_tool_selected_", BntToolVisuals.SELECTED, BntToolVisuals.BOLD);
                BlockPos piece = BntToolInput.aimedPivot(level);
                if (piece != null && !chosen.contains(piece)) {
                    pieces(level, pivotedWith(level, piece, wholeTrack), "bnt_tool_hover_", BntToolVisuals.HOVER, BntToolVisuals.THIN);
                }
            }
            case ROUTE -> {
                if (aimed != null) {
                    hover(level, withPartner(level, aimed));
                    routeMarkers(level, aimed);
                }
            }
            case TENSION -> {
                BlockPos chain = BntToolState.leverChain;
                if (chain != null) {
                    BntChainOutline.showWhole(BntChainOutline.SELECTED_SLOT, chain, BntToolVisuals.SELECTED, BntToolVisuals.BOLD);
                }
                BlockPos hovered = BntToolInput.aimedChain(level, aimed);
                if (hovered != null && !hovered.equals(chain)) {
                    BntChainOutline.showWhole(BntChainOutline.HOVER_SLOT, hovered, BntToolVisuals.HOVER, BntToolVisuals.THIN);
                }
            }
            case PHYSICS -> {
                BlockPos target = BntToolInput.aimedBlock(level);
                if (target != null && BntCogwheelInteraction.canTogglePhysics(level, target)) {
                    hover(level, withPartner(level, target));
                }
            }
            case RESET -> {
                BlockPos armed = BntToolState.resetArmed;
                Set<BlockPos> warned = armed != null && BntToolState.resetArmedFor(armed) && !BntWheelMounts.is(level, armed)
                    ? wholeTrack ? trackWithPartners(level, armed) : withFollowers(level, armed)
                    : Set.of();
                selected(level, warned, BntToolVisuals.WARNING);
                if (aimed != null && !warned.contains(aimed)) {
                    hover(level, wholeTrack ? trackWithPartners(level, aimed) : withFollowers(level, aimed));
                }
            }
            case VISIBILITY -> {
                if (aimed != null) {
                    hover(level, withPartner(level, aimed));
                }
            }
            case WIDTH -> {
                if (aimed != null) {
                    hover(level, wholeTrack ? trackWithPartners(level, aimed) : withPartner(level, aimed));
                }
            }
            case SHAFT -> {
                Direction end = BntToolState.aimedShaft(level, aimed);
                if (end != null) {
                    shafts(level, wholeTrack ? trackWithPartners(level, aimed) : Set.of(aimed), end,
                        !BntCogwheelShafts.has(level.getBlockState(aimed), end));
                }
            }
        }
    }

    private static void shafts(ClientLevel level, Set<BlockPos> positions, Direction end, boolean kept) {
        int index = 0;
        for (BlockPos pos : positions) {
            BlockState state = level.getBlockState(pos);
            if (index >= MAX_OUTLINES || !BntCogwheelShafts.hideable(state, end) || BntCogwheelShafts.has(state, end) == kept) {
                continue;
            }
            boolean held = !kept && BntSuspension.mountedOn(level, pos, end);
            BntToolVisuals.box("bnt_tool_shaft_" + index++, shaftBox(level, pos, state, end),
                held ? BntToolVisuals.WARNING : BntToolVisuals.HOVER, BntToolVisuals.THIN);
        }
    }

    private static AABB shaftBox(ClientLevel level, BlockPos pos, BlockState state, Direction end) {
        double inner = 0.5 - SHAFT_STUB - BntCogwheelWidth.flangeShift(BntCogwheelPairing.isWide(state), BntCogwheelWidth.trim(state)) / 16.0;
        Vec3 normal = Vec3.atLowerCornerOf(end.getNormal());
        Vec3 centre = BntToolVisuals.drawnCentre(level, pos);
        Vec3 from = centre.add(normal.scale(inner));
        Vec3 to = centre.add(normal.scale(0.5));
        Vec3 across = new Vec3(1.0, 1.0, 1.0).subtract(normal.multiply(normal)).scale(SHAFT_RADIUS);
        return new AABB(from.subtract(across), to.add(across)).inflate(BntToolVisuals.THIN);
    }

    private static void tunerMounts(ClientLevel level, boolean wholeTrack) {
        BlockPos chosen = BntToolState.tunerCog;
        if (BntWheelMounts.is(level, chosen)) {
            mounts(level, BntWheelMounts.mounts(level, chosen, wholeTrack), "bnt_tool_selected_mount_", BntToolVisuals.SELECTED, BntToolVisuals.BOLD);
        }
        BlockPos aimed = BntToolInput.aimedMount(level);
        if (aimed != null && !aimed.equals(chosen)) {
            mounts(level, BntWheelMounts.mounts(level, aimed, wholeTrack), "bnt_tool_hover_mount_", BntToolVisuals.HOVER, BntToolVisuals.THIN);
        }
    }

    private static void tuner(ClientLevel level, boolean wholeTrack) {
        tunerMounts(level, wholeTrack);
        BlockPos selected = BntWheelMounts.is(level, BntToolState.tunerCog) ? null : BntToolState.tunerCog;
        Set<BlockPos> chosen = selected == null ? Set.of() : wholeTrack ? suspendedOnTrack(level, selected) : suspendedWith(level, selected);
        selected(level, chosen, BntToolVisuals.SELECTED);
        BlockPos aimed = BntToolInput.aimedBlock(level);
        if (aimed != null && BntSuspension.hasPiece(level.getBlockEntity(aimed)) && !chosen.contains(aimed)) {
            hover(level, wholeTrack ? suspendedOnTrack(level, aimed) : suspendedWith(level, aimed));
        }
    }

    private static void selected(ClientLevel level, Set<BlockPos> positions, int colour) {
        outline(level, positions, "bnt_tool_selected_", colour, BntToolVisuals.BOLD);
    }

    private static void hover(ClientLevel level, Set<BlockPos> positions) {
        outline(level, positions, "bnt_tool_hover_", BntToolVisuals.HOVER, BntToolVisuals.THIN);
    }

    private static void outline(ClientLevel level, Set<BlockPos> positions, String slot, int colour, float width) {
        int index = 0;
        for (BlockPos pos : positions) {
            if (index >= MAX_OUTLINES) {
                return;
            }
            BntToolVisuals.cog(slot + index++, level, pos, colour, width);
        }
    }

    private static void pieces(ClientLevel level, Set<BlockPos> positions, String slot, int colour, float width) {
        int index = 0;
        for (BlockPos pos : positions) {
            if (index >= MAX_OUTLINES) {
                return;
            }
            AABB box = BntPiecePicker.bounds(level, pos);
            if (box != null) {
                BntToolVisuals.box(slot + index++, box.inflate(width), colour, width);
            }
        }
    }

    private static Set<BlockPos> withPartner(ClientLevel level, BlockPos pos) {
        Set<BlockPos> positions = new LinkedHashSet<>();
        positions.add(pos);
        BlockPos partnerPos = BntCogwheelPairing.partnerPos(level, pos);
        if (partnerPos != null) {
            positions.add(partnerPos);
        }
        return positions;
    }

    private static Set<BlockPos> withFollowers(ClientLevel level, BlockPos pos) {
        Set<BlockPos> positions = withPartner(level, pos);
        for (KineticBlockEntity cog : BntSuspension.bogieCogs(level, pos)) {
            positions.add(cog.getBlockPos());
        }
        return positions;
    }

    private static Set<BlockPos> suspendedWith(ClientLevel level, BlockPos pos) {
        Set<BlockPos> positions = withFollowers(level, pos);
        positions.removeIf(nodePos -> !BntSuspension.hasPiece(level.getBlockEntity(nodePos)));
        return positions;
    }

    private static Set<BlockPos> trackWithPartners(ClientLevel level, BlockPos pos) {
        Set<BlockPos> positions = new LinkedHashSet<>(BntBeltTension.chainPositions(level, pos));
        for (BlockPos nodePos : Set.copyOf(positions)) {
            BlockPos partnerPos = BntCogwheelPairing.partnerPos(level, nodePos);
            if (partnerPos != null) {
                positions.add(partnerPos);
            }
            for (KineticBlockEntity cog : BntSuspension.bogieCogs(level, nodePos)) {
                positions.add(cog.getBlockPos());
            }
        }
        return positions;
    }

    private static Set<BlockPos> suspendedOnTrack(ClientLevel level, BlockPos pos) {
        Set<BlockPos> positions = trackWithPartners(level, pos);
        positions.removeIf(nodePos -> !BntSuspension.hasPiece(level.getBlockEntity(nodePos)));
        return positions;
    }

    private static Set<BlockPos> pivotedWith(ClientLevel level, BlockPos pos, boolean wholeTrack) {
        Set<BlockPos> positions = wholeTrack ? trackWithPartners(level, pos) : withFollowers(level, pos);
        positions.removeIf(nodePos -> !CogAlignmentLeverItem.pivotable(level.getBlockEntity(nodePos)));
        return positions;
    }

    private static Set<BlockPos> movedWith(ClientLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof KineticBlockEntityPhysicsAccess access)) {
            return Set.of(pos);
        }
        boolean physics = access.bnt$isPhysicsEnabled();
        Set<BlockPos> positions = trackWithPartners(level, pos);
        positions.removeIf(nodePos -> !(level.getBlockEntity(nodePos) instanceof KineticBlockEntityPhysicsAccess node)
            || node.bnt$isPhysicsEnabled() != physics);
        positions.add(pos);
        return positions;
    }

    private static void routeMarkers(ClientLevel level, BlockPos pos) {
        Axis blockAxis = BntToolState.blockAxis(level, pos);
        if (blockAxis == null || !(level.getBlockEntity(pos) instanceof KineticBlockEntityPhysicsAccess access)) {
            return;
        }
        AABB box = BntToolVisuals.shapeBox(level, pos);
        double halfDepth = (box.max(blockAxis) - box.min(blockAxis)) * 0.5;
        Vec3 centre = BntToolVisuals.drawnCentre(level, pos);
        double reach = BntToolVisuals.markerReach(level.getBlockState(pos).getBlock());

        int pinned = access.bnt$getTrackRouteSide();
        Direction pinnedSide = pinned < 0 || pinned >= Direction.values().length ? null : Direction.values()[pinned];
        if (pinnedSide != null) {
            BntToolVisuals.box("bnt_tool_route_pinned", BntToolVisuals.marker(at(centre, pinnedSide, reach), blockAxis, halfDepth),
                BntToolVisuals.SELECTED, BntToolVisuals.BOLD);
        }

        HitResult hit = Minecraft.getInstance().hitResult;
        if (!(hit instanceof BlockHitResult blockHit) || !blockHit.getBlockPos().equals(pos)) {
            return;
        }
        Vec3 local = blockHit.getLocation().subtract(centre);
        Direction zone = BntLeverZone.of(blockAxis, local.x, local.y, local.z, level.getBlockState(pos).getBlock());
        Direction result = zone == pinnedSide ? null : zone;
        if (result == null && pinnedSide == null) {
            return;
        }
        BntChainEngagement.Reach side = result == null ? BntChainEngagement.Reach.OPEN : routeSides(level, pos).get(result);
        boolean accepted = side == BntChainEngagement.Reach.OPEN || side == BntChainEngagement.Reach.MET && pinnedSide != null;
        BntToolVisuals.box("bnt_tool_route_aim", BntToolVisuals.marker(at(centre, result, reach), blockAxis, halfDepth),
            accepted ? BntToolVisuals.HOVER : BntToolVisuals.WARNING, BntToolVisuals.THIN);
    }

    private static Map<Direction, BntChainEngagement.Reach> routeSides(ClientLevel level, BlockPos pos) {
        long now = level.getGameTime();
        int route = level.getBlockEntity(pos) instanceof KineticBlockEntityPhysicsAccess access ? access.bnt$getTrackRouteSide() : -1;
        if (!pos.equals(reachablePos) || route != reachableRoute || now - reachableTick >= REACHABLE_REFRESH || now < reachableTick) {
            reachablePos = pos.immutable();
            reachableRoute = route;
            reachableTick = now;
            reachable = BntChainEngagement.routeSides(level, pos);
        }
        return reachable;
    }

    private static Vec3 at(Vec3 centre, @Nullable Direction side, double reach) {
        return side == null ? centre : centre.add(Vec3.atLowerCornerOf(side.getNormal()).scale(reach));
    }
}
