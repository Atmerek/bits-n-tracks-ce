package dev.qwxon.bitsntracks.client;

import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltHelper;
import com.simibubi.create.content.processing.burner.ScrollInstance;
import dev.engine_room.flywheel.lib.visualization.VisualizationHelper;
import dev.qwxon.bitsntracks.content.conveyor.BntLift;
import dev.qwxon.bitsntracks.content.conveyor.BntLiftState;
import net.createmod.catnip.levelWrappers.WrappedLevel;
import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class BntLiftBelts {
    private BntLiftBelts() {
    }

    public static void follow(BeltBlockEntity controller, boolean halted) {
        BntLiftState state = BntLift.stateOf(controller);
        float run = halted ? 0.0F : controller.getSpeed();
        if (run == state.run) {
            return;
        }
        state.run = run;
        double step = halted ? 0.0 : BntLift.stepOf(controller);
        double travelled = step * (Minecraft.getInstance().levelRenderer.getTicks() + 1.0);
        state.anchor = BntLift.wrap((float) ((state.phase - state.drift - travelled) % 1.0));
        for (BlockPos pos : BeltBlock.getBeltChain(controller.getLevel(), controller.getBlockPos())) {
            BeltBlockEntity belt = BeltHelper.getSegmentBE(controller.getLevel(), pos);
            if (belt != null) {
                VisualizationHelper.queueUpdate(belt);
            }
        }
    }

    public static void anchor(BeltBlockEntity belt, ScrollInstance instance) {
        BeltBlockEntity controller = belt.getControllerBE();
        if (controller == null || instance.speedV == 0.0F) {
            return;
        }
        BntLiftState state = BntLift.stateOf(controller);
        boolean idle = Float.isNaN(state.run);
        float direction = Math.signum(instance.speedV);
        instance.speed(0.0F, idle || state.run == 0.0F ? 0.0F : instance.speedV)
            .offset(0.0F, instance.offsetV + direction * (idle ? state.phase : state.anchor))
            .setChanged();
    }

    public static float phase(BeltBlockEntity controller, float partialTicks) {
        BntLiftState state = BntLift.stateOf(controller);
        return state.phase - state.moved * behind(controller, partialTicks);
    }

    public static float behind(BeltBlockEntity controller, float partialTicks) {
        return controller.getSpeed() == 0.0F || isDetached(controller) ? 0.0F : 1.0F - partialTicks;
    }

    public static boolean isDetached(BeltBlockEntity belt) {
        return belt.getLevel() instanceof WrappedLevel && !(belt.getLevel() instanceof PonderLevel);
    }

    public static float renderTime(BeltBlockEntity belt, float partialTicks, float original) {
        BeltBlockEntity controller = belt.getControllerBE();
        float speed = Math.abs(belt.getSpeed());
        return controller == null || speed == 0.0F ? original : phase(controller, partialTicks) * BntLift.SPEED_DIVISOR / speed;
    }
}
