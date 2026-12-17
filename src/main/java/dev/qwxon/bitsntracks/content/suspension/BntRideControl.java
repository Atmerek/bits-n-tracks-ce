package dev.qwxon.bitsntracks.content.suspension;

import dev.qwxon.bitsntracks.physics.BntPonderPhysics;
import dev.ryanhcode.sable.Sable;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class BntRideControl {
    private static final double REACH = 0.85;
    private static final Set<BntSuspensionControllerBlockEntity> CLIENT = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Set<BntSuspensionControllerBlockEntity> SERVER = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private BntRideControl() {
    }

    private static Set<BntSuspensionControllerBlockEntity> side(Level level) {
        return level.isClientSide ? CLIENT : SERVER;
    }

    static void add(BntSuspensionControllerBlockEntity controller) {
        Level level = controller.getLevel();
        if (level != null) {
            side(level).add(controller);
        }
    }

    static void remove(BntSuspensionControllerBlockEntity controller) {
        CLIENT.remove(controller);
        SERVER.remove(controller);
    }

    public static BntSuspensionControllerBlockEntity controllerOf(BlockEntity be) {
        Level level = be.getLevel();
        if (level == null) {
            return null;
        }
        BntPonderPhysics.Stage stage = level.isClientSide ? BntPonderPhysics.stage(level) : null;
        if (stage != null) {
            BlockPos staged = stage.rideController();
            return staged != null && level.getBlockEntity(staged) instanceof BntSuspensionControllerBlockEntity controller ? controller : null;
        }
        Set<BntSuspensionControllerBlockEntity> controllers = side(level);
        if (controllers.isEmpty()) {
            return null;
        }
        Object vehicle = Sable.HELPER.getContaining(be);
        if (vehicle == null) {
            return null;
        }
        BntSuspensionControllerBlockEntity chosen = null;
        synchronized (controllers) {
            for (BntSuspensionControllerBlockEntity controller : controllers) {
                if (controller.isRemoved() || controller.getLevel() != level || Sable.HELPER.getContaining(controller) != vehicle) {
                    continue;
                }
                if (chosen == null || controller.getBlockPos().asLong() < chosen.getBlockPos().asLong()) {
                    chosen = controller;
                }
            }
        }
        return chosen;
    }

    public static BntSuspension.Arm adjust(BlockEntity be, BntSuspension.Arm arm) {
        BntSuspensionControllerBlockEntity controller = arm.up().y < 0.5 ? null : controllerOf(be);
        if (controller == null) {
            return arm;
        }
        double engaged = controller.engaged();
        if (engaged < 1.0E-4) {
            return arm;
        }
        double travel = BntSuspension.travel(be);
        double up = arm.upTravel(travel);
        double down = arm.downTravel(travel);
        double middle = (up - down) * 0.5;
        double half = (up + down) * 0.5 * REACH;
        double shifted = Mth.lerp(engaged, arm.ride(), middle - controller.liftAt(be.getBlockPos()) * half);
        return new BntSuspension.Arm(arm.across(), arm.side(), arm.reachAcross(), arm.reachUp(), arm.length(), arm.upCap(), arm.downCap(), shifted, arm.up());
    }
}
