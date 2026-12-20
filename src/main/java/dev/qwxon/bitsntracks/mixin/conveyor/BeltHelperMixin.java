package dev.qwxon.bitsntracks.mixin.conveyor;

import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltHelper;
import dev.qwxon.bitsntracks.content.conveyor.BntConveyors;
import dev.qwxon.bitsntracks.content.conveyor.BntLift;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BeltHelper.class, remap = false)
public abstract class BeltHelperMixin {
    @Inject(method = "getPositionForOffset", at = @At("HEAD"), cancellable = true)
    private static void bnt$climb(BeltBlockEntity controller, int offset, CallbackInfoReturnable<BlockPos> cir) {
        if (BntConveyors.isElevator(controller)) {
            cir.setReturnValue(BntLift.positionAt(controller, offset));
        }
    }

    @Inject(method = "getVectorForOffset", at = @At("HEAD"), cancellable = true)
    private static void bnt$climbVector(BeltBlockEntity controller, float offset, CallbackInfoReturnable<Vec3> cir) {
        if (BntConveyors.isElevator(controller)) {
            cir.setReturnValue(BntLift.vectorAt(controller, offset));
        }
    }
}
