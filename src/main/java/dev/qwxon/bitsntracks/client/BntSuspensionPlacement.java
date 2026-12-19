package dev.qwxon.bitsntracks.client;

import dev.qwxon.bitsntracks.content.suspension.BntSuspension;
import dev.qwxon.bitsntracks.content.suspension.BntSuspensionPieceItem;
import dev.qwxon.bitsntracks.interaction.BntReach;
import dev.qwxon.bitsntracks.interaction.BntSuspensionPayload;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@OnlyIn(Dist.CLIENT)
public final class BntSuspensionPlacement {
    private static final double KEEP_RANGE = 2.5;
    private static final double SIDE_VIEW = 0.25;
    private static final double UNBACKED = 10.0;
    private static final double TIE = 1.0E-6;
    private static final double SAME_HINGE = 1.0E-6;
    private static final double FLAT = 1.0E-3;
    private static final int[] SIDES = {1, -1};
    private static BlockPos selected;
    private static int side;
    private static int facing;
    private static Direction up = Direction.UP;
    private static int preferred;
    private static BlockPos first;
    private static BlockPos lead;
    private static int toward;
    private static int bogieFacing;
    private static float bogieDrop;
    private static String armRefusal;
    private static String bogieRefusal;
    private static int ghostFacing;
    private static int bogieGhostFacing;
    private static BlockPos physicsOff;
    private static boolean useHandled;
    private static boolean useWasDown;

    private BntSuspensionPlacement() {
    }

    public static boolean previewAt(BlockPos pos) {
        return toward == 0 && selected != null && selected.equals(pos) && side != 0 && ghostFacing != 0;
    }

    public static boolean bogiePreviewAt(BlockPos pos) {
        return lead != null && lead.equals(pos) && bogieGhostFacing != 0;
    }

    public static boolean previewFits() {
        return facing != 0;
    }

    public static boolean bogiePreviewFits() {
        return bogieFacing != 0;
    }

    public static int side() {
        return side;
    }

    public static int facing() {
        return ghostFacing;
    }

    public static Direction up() {
        return up;
    }

    public static int bogieFacing() {
        return bogieGhostFacing;
    }

    public static double bogieDrop() {
        return -bogieDrop;
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        useWasDown = minecraft.options.keyUse.isDown();
        useHandled = false;
        LocalPlayer player = minecraft.player;
        Level level = minecraft.level;
        if (player == null || level == null || held(player).isEmpty()) {
            first = null;
            physicsOff = null;
            clear();
            return;
        }
        if (first != null && (!BntSuspension.canCarry(level.getBlockEntity(first)) || !BntReach.block(level, player, first))) {
            first = null;
        }
        if (first != null && level instanceof ClientLevel clientLevel) {
            BntToolVisuals.selected("bnt_suspension_first", clientLevel, first);
        }

        physicsOff = null;
        if (minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            if (BntSuspension.needsPhysics(level.getBlockState(hit.getBlockPos()))) {
                physicsOff = hit.getBlockPos();
                clear();
                if (level instanceof ClientLevel clientLevel) {
                    BntToolVisuals.cog("bnt_suspension_target", clientLevel, physicsOff, BntToolVisuals.WARNING, BntToolVisuals.THIN);
                }
                return;
            }
            if (BntSuspension.canCarry(level.getBlockEntity(hit.getBlockPos()))) {
                selected = hit.getBlockPos();
            }
        }
        if (selected == null) {
            return;
        }

        BlockEntity be = level.getBlockEntity(selected);
        if (!BntSuspension.canCarry(be)) {
            clear();
            return;
        }

        BlockState state = be.getBlockState();
        Axis axis = BntSuspension.axis(state);
        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 look = player.getViewVector(1.0F);
        if (Sable.HELPER.getContainingClient(be) instanceof ClientSubLevel subLevel) {
            Pose3dc pose = subLevel.logicalPose();
            eye = pose.transformPositionInverse(eye);
            look = pose.transformNormalInverse(look);
        }

        Vec3 centre = Vec3.atCenterOf(selected);
        double reach = centre.subtract(eye).dot(look);
        Vec3 nearest = eye.add(look.scale(reach));
        double range = player.blockInteractionRange() + KEEP_RANGE;
        if (reach <= 0.0 || reach > range || nearest.distanceTo(centre) > KEEP_RANGE) {
            clear();
            return;
        }

        boolean chosen = selected.equals(first);
        preferred = aimedFacing(level, state, axis, eye, look, nearest, range);
        side = 0;
        facing = 0;
        up = Direction.UP;
        boolean shared = false;
        if (chosen) {
            double best = Double.MAX_VALUE;
            double bestLean = 0.0;
            Vec3 bestHinge = null;
            double closest = Double.MAX_VALUE;
            Direction closestUp = null;
            int closestSide = 0;
            for (Direction candidate : BntSuspension.ups(level, selected, axis)) {
                for (int candidateSide : SIDES) {
                    int candidateFacing = BntSuspension.facingFor(level, selected, state, candidateSide, preferred, candidate);
                    int shown = candidateFacing != 0 ? candidateFacing : preferred != 0 ? preferred : 1;
                    Vec3 hinge = BntSuspension.hinge(level, selected, axis, candidate, candidateSide, shown);
                    double miss = miss(eye, look, hinge);
                    double score = candidateFacing == 0 ? Double.MAX_VALUE
                        : BntSuspension.backed(level, selected, axis, candidate, candidateSide, candidateFacing) ? miss : miss + UNBACKED;
                    double lean = lean(eye, look, hinge, candidate);
                    boolean tie = candidateFacing != 0 && bestHinge != null && Math.abs(score - best) < TIE
                        && hinge.distanceToSqr(bestHinge) < SAME_HINGE;
                    if (tie) {
                        shared = true;
                    }
                    if (tie ? lean > bestLean : score < best) {
                        if (!tie) {
                            shared = false;
                        }
                        best = score;
                        bestLean = lean;
                        bestHinge = hinge;
                        up = candidate;
                        side = candidateSide;
                        facing = candidateFacing;
                    }
                    if (miss < closest) {
                        closest = miss;
                        closestUp = candidate;
                        closestSide = candidateSide;
                    }
                }
            }
            if (facing == 0 && closestUp != null) {
                up = closestUp;
                side = closestSide;
            }
        }
        armRefusal = side == 0 || facing != 0 ? null : BntSuspension.armRefusal(level, selected, state, side, up);
        ghostFacing = facing != 0 ? facing
            : "arm.support".equals(armRefusal) ? BntSuspension.armShaftFacing(level, selected, state, preferred) : 0;
        toward = first == null || chosen ? 0 : BntSuspension.towards(level, first, selected);
        lead = toward > 0 ? first : toward < 0 ? selected : null;
        bogieFacing = toward == 0 || !enough(player) ? 0 : BntSuspension.bogieFacing(level, first, toward, preferred);
        bogieRefusal = toward == 0 || !enough(player) || bogieFacing != 0 ? null : BntSuspension.bogieRefusal(level, first, toward);
        bogieGhostFacing = bogieFacing != 0 ? bogieFacing
            : "bogie.support".equals(bogieRefusal) ? BntSuspension.bogieShaftFacing(level, first, toward, preferred) : 0;
        bogieDrop = toward == 0 ? 0.0F : BntSuspension.bogieDrop(level.getBlockEntity(first), be);
        if (!chosen && level instanceof ClientLevel clientLevel) {
            BntToolVisuals.cog("bnt_suspension_target", clientLevel, selected,
                toward == 0 ? BntToolVisuals.HOVER : bogieFacing != 0 ? BntToolVisuals.GOOD : BntToolVisuals.WARNING, BntToolVisuals.THIN);
        }
        if (shared && facing != 0 && level instanceof ClientLevel clientLevel) {
            AABB box = BntToolVisuals.shapeBox(clientLevel, selected);
            double halfDepth = (box.max(axis) - box.min(axis)) * 0.5;
            Vec3 pressed = BntToolVisuals.drawnCentre(clientLevel, selected)
                .subtract(BntSuspension.vector(up).scale(BntToolVisuals.markerReach(state.getBlock())));
            BntToolVisuals.box("bnt_suspension_press", BntToolVisuals.marker(pressed, axis, halfDepth), BntToolVisuals.SELECTED, BntToolVisuals.BOLD);
        }
    }

    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || !event.isUseItem() || !(player.getItemInHand(event.getHand()).getItem() instanceof BntSuspensionPieceItem)) {
            return;
        }
        boolean fresh = !useHandled && !useWasDown;
        if (physicsOff != null) {
            event.setCanceled(true);
            event.setSwingHand(false);
            if (fresh) {
                useHandled = true;
                refuse(player, "physics");
            }
            return;
        }
        if (selected == null) {
            return;
        }

        event.setCanceled(true);
        if (toward != 0) {
            event.setSwingHand(bogieFacing != 0);
            if (fresh) {
                useHandled = true;
                if (bogieFacing != 0) {
                    PacketDistributor.sendToServer(new BntSuspensionPayload(first, toward * BntSuspension.BOGIE, preferred, Direction.UP));
                    first = null;
                } else if (!enough(player)) {
                    refuse(player, "bogie.pieces");
                } else if (bogieRefusal != null) {
                    refuse(player, bogieRefusal);
                }
            }
            return;
        }
        if (side != 0) {
            event.setSwingHand(facing != 0);
            if (fresh) {
                useHandled = true;
                if (facing != 0) {
                    PacketDistributor.sendToServer(new BntSuspensionPayload(selected, side, facing, up));
                    first = null;
                } else if (armRefusal != null) {
                    refuse(player, armRefusal);
                }
            }
            return;
        }

        event.setSwingHand(false);
        if (!fresh) {
            return;
        }
        useHandled = true;
        if (selected.equals(first)) {
            first = null;
            player.displayClientMessage(Component.translatable("chat.bits_n_tracks.suspension.cleared"), true);
        } else {
            first = selected;
            player.displayClientMessage(Component.translatable(!BntSuspension.canPair(player.level().getBlockEntity(selected))
                ? "chat.bits_n_tracks.suspension.first"
                : BntSuspension.bogieSpan(player.level().getBlockState(selected)) > 1
                ? "chat.bits_n_tracks.suspension.first.pair.far"
                : "chat.bits_n_tracks.suspension.first.pair"), true);
        }
        BntToolCues.select(first != null);
    }

    private static int aimedFacing(Level level, BlockState state, Axis axis, Vec3 eye, Vec3 look, Vec3 nearest, double range) {
        Vec3 along = BntSuspension.along(axis);
        double toward = look.dot(along);
        int far = toward > 0.0 ? 1 : toward < 0.0 ? -1 : 0;
        if (axis != Axis.Y && Math.abs(toward) >= SIDE_VIEW) {
            return far;
        }
        BlockHitResult hit = state.getShape(level, selected).clip(eye, eye.add(look.scale(range)), selected);
        double offset = (hit != null ? hit.getLocation() : nearest).subtract(Vec3.atCenterOf(selected)).dot(along);
        return offset > 0.0 ? 1 : offset < 0.0 ? -1 : far;
    }

    private static double lean(Vec3 eye, Vec3 look, Vec3 hinge, Direction up) {
        Vec3 aimed = eye.add(look.scale(hinge.subtract(eye).dot(look)));
        Vec3 press = BntSuspension.vector(up).scale(-1.0);
        Vec3 onScreen = press.subtract(look.scale(press.dot(look)));
        double length = onScreen.length();
        return length < FLAT ? 0.0 : aimed.subtract(hinge).dot(onScreen) / length;
    }

    private static double miss(Vec3 eye, Vec3 look, Vec3 point) {
        Vec3 to = point.subtract(eye);
        double depth = to.dot(look);
        return depth <= 1.0E-3 ? Double.MAX_VALUE : to.subtract(look.scale(depth)).length() / depth;
    }

    private static ItemStack held(LocalPlayer player) {
        return player.getMainHandItem().getItem() instanceof BntSuspensionPieceItem ? player.getMainHandItem()
            : player.getOffhandItem().getItem() instanceof BntSuspensionPieceItem ? player.getOffhandItem()
            : ItemStack.EMPTY;
    }

    private static void refuse(LocalPlayer player, String reason) {
        player.displayClientMessage(Component.translatable("chat.bits_n_tracks.suspension." + reason), true);
        BntToolCues.refuse();
    }

    private static boolean enough(LocalPlayer player) {
        return player.getAbilities().instabuild || held(player).getCount() >= BntSuspension.BOGIE;
    }

    private static void clear() {
        selected = null;
        side = 0;
        facing = 0;
        up = Direction.UP;
        preferred = 0;
        lead = null;
        toward = 0;
        bogieFacing = 0;
        armRefusal = null;
        bogieRefusal = null;
        ghostFacing = 0;
        bogieGhostFacing = 0;
    }
}
