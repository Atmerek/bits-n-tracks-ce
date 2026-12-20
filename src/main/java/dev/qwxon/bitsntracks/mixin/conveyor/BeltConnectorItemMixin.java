package dev.qwxon.bitsntracks.mixin.conveyor;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import dev.qwxon.bitsntracks.content.conveyor.BntConveyors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BeltConnectorItem.class, remap = false)
public abstract class BeltConnectorItemMixin {
    @ModifyReturnValue(method = "maxLength", at = @At("RETURN"))
    private static Integer bnt$reachFurther(Integer length) {
        return BntConveyors.isPlacingIndustrial() ? length * BntConveyors.LENGTH_FACTOR : length;
    }

    @Inject(method = "createBelts", at = @At("RETURN"))
    private static void bnt$mark(Level level, BlockPos start, BlockPos end, CallbackInfo ci) {
        if (BntConveyors.isPlacingIndustrial()) {
            BntConveyors.mark(level, start);
        }
    }
}
