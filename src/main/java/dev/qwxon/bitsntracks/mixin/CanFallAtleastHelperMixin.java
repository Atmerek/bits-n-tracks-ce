package dev.qwxon.bitsntracks.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlock;
import dev.qwxon.bitsntracks.physics.BntCogwheelCollision;
import dev.ryanhcode.sable.mixinhelpers.CanFallAtleastHelper;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
    value = {CanFallAtleastHelper.class},
    remap = false
)
public class CanFallAtleastHelperMixin {
    @Inject(
        method = "canFallAtleastWithSubLevels",
        at = @At("HEAD"),
        cancellable = true
    )
    private static void bnt$restOnDisplacedCogwheel(Level level, AABB box, CallbackInfoReturnable<Vector3d> cir) {
        if (!BntCogwheelCollision.withDisplacedShapes(level, box, List.of()).isEmpty()) {
            cir.setReturnValue(new Vector3d(0.0, 1.0, 0.0));
        }
    }

    @WrapOperation(
        method = "canFallAtleastWithSubLevels",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;"
        )
    )
    private static VoxelShape bnt$restOnDrawnCogwheel(BlockState state, BlockGetter level, BlockPos pos, Operation<VoxelShape> original) {
        return state.getBlock() instanceof BntFlangedCogwheelBlock cogwheel
            ? cogwheel.entityCollisionShape(state, level, pos)
            : original.call(state, level, pos);
    }

    @WrapOperation(
        method = "canFallAtleastWithSubLevels",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/core/BlockPos;betweenClosed(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Ljava/lang/Iterable;"
        )
    )
    private static Iterable<BlockPos> bnt$reachDisplacedCogwheels(
        BlockPos from, BlockPos to, Operation<Iterable<BlockPos>> original, @Local(argsOnly = true) Level level
    ) {
        return BntCogwheelCollision.withDisplaced(level, from, to, original.call(from, to));
    }
}
