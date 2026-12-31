package dev.qwxon.bitsntracks.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.Sable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.simibubi.create.foundation.sound.SoundScape", remap = false)
public abstract class SoundScapeMixin {
    @Shadow
    private Vec3 meanPos;
    @Unique
    private Vec3 bnt$lastPos;
    @Unique
    private boolean bnt$turning;
    @Unique
    private boolean bnt$onVehicle;

    @WrapOperation(
        method = "determineMeanPos",
        at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/math/VecHelper;getCenterOf(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;")
    )
    private Vec3 bnt$placeInWorld(Vec3i pos, Operation<Vec3> original) {
        this.bnt$turning = true;
        Vec3 center = original.call(pos);
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || Sable.HELPER.getContaining(level, pos) == null) {
            return center;
        }
        this.bnt$onVehicle = true;
        return Sable.HELPER.projectOutOfSubLevel(level, center);
    }

    @ModifyReturnValue(method = "determineMeanPos", at = @At("RETURN"))
    private Vec3 bnt$fadeInPlace(Vec3 pos) {
        if (this.bnt$turning || this.bnt$lastPos == null) {
            this.bnt$lastPos = pos;
        }
        this.bnt$turning = false;
        return this.bnt$lastPos;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void bnt$followVehicle(CallbackInfo ci) {
        if (this.bnt$onVehicle) {
            this.bnt$onVehicle = false;
            this.meanPos = null;
        }
    }
}
