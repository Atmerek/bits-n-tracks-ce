package dev.qwxon.bitsntracks.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.qwxon.bitsntracks.physics.BntBeltRoller;
import dev.ryanhcode.sable.api.physics.callback.BlockSubLevelCollisionCallback;
import dev.ryanhcode.sable.neoforge.physics.callback.BeltBlockCallback;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.core.BlockPos;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BeltBlockCallback.class)
public class BeltBlockCallbackMixin {
    @ModifyReturnValue(method = "sable$onCollision", at = @At("RETURN"))
    private BlockSubLevelCollisionCallback.CollisionResult bnt$turnOverRoller(
        BlockSubLevelCollisionCallback.CollisionResult result, BlockPos pos, BlockPos other, Vector3d point, double impact
    ) {
        return result == BlockSubLevelCollisionCallback.CollisionResult.NONE ? result
            : BntBeltRoller.touch(SubLevelPhysicsSystem.getCurrentlySteppingSystem().getLevel(), pos, other, point, result);
    }
}
