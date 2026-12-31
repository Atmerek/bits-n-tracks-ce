package dev.qwxon.bitsntracks.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.foundation.sound.SoundScapes;
import dev.ryanhcode.sable.Sable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = SoundScapes.class, remap = false)
public abstract class SoundScapesMixin {
    @WrapOperation(
        method = "outOfRange",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;closerThan(Lnet/minecraft/core/Vec3i;D)Z")
    )
    private static boolean bnt$hearVehicles(BlockPos camera, Vec3i pos, double range, Operation<Boolean> original) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || Sable.HELPER.getContaining(level, pos) == null) {
            return original.call(camera, pos, range);
        }
        return Sable.HELPER.distanceSquaredWithSubLevels(level, Vec3.atCenterOf(camera), Vec3.atCenterOf(pos)) < range * range;
    }
}
