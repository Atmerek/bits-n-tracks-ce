package dev.qwxon.bitsntracks.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.qwxon.bitsntracks.content.conveyor.BntBeltTicks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.pinkcats.createlazytick.config.ServerConfig", remap = false)
public abstract class LazyTickConfigMixin {
    @ModifyReturnValue(method = "getEnableLazyBelt", at = @At("RETURN"), require = 0)
    private static boolean bnt$leaveIndustrialBelts(boolean enabled) {
        return enabled && !BntBeltTicks.isIndustrial();
    }
}
