package dev.qwxon.bitsntracks.mixin.conveyor;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltPart;
import com.simibubi.create.content.kinetics.belt.BeltSlicer;
import com.tterrag.registrate.util.entry.ItemEntry;
import dev.qwxon.bitsntracks.content.conveyor.BntConveyors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BeltSlicer.class, remap = false)
public abstract class BeltSlicerMixin {
    @Inject(method = "useWrench", at = @At("HEAD"), cancellable = true)
    private static void bnt$stripCleats(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit,
                                        BeltSlicer.Feedback feedback, CallbackInfoReturnable<ItemInteractionResult> cir) {
        boolean casing = state.getValue(BeltBlock.CASING) && hit.getDirection() != Direction.UP;
        boolean pulley = state.getValue(BeltBlock.PART) == BeltPart.PULLEY && hit.getDirection().getAxis() != Direction.Axis.Y;
        if (!casing && !pulley && BntConveyors.stripCleats(level, pos, player)) {
            cir.setReturnValue(ItemInteractionResult.SUCCESS);
        }
    }

    @WrapOperation(
        method = "useWrench",
        at = @At(value = "INVOKE", target = "Lcom/tterrag/registrate/util/entry/ItemEntry;isIn(Lnet/minecraft/world/item/ItemStack;)Z")
    )
    private static boolean bnt$matchConnector(ItemEntry<?> entry, ItemStack stack, Operation<Boolean> original,
                                              @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
        return entry == AllItems.BELT_CONNECTOR
            ? BntConveyors.isConnector(stack, BntConveyors.isIndustrial(level, pos))
            : original.call(entry, stack);
    }

    @WrapOperation(
        method = {"useWrench", "useConnector"},
        at = @At(value = "INVOKE", target = "Lcom/tterrag/registrate/util/entry/ItemEntry;asStack()Lnet/minecraft/world/item/ItemStack;")
    )
    private static ItemStack bnt$returnConnector(ItemEntry<?> entry, Operation<ItemStack> original,
                                                 @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
        return entry == AllItems.BELT_CONNECTOR ? BntConveyors.connector(BntConveyors.isIndustrial(level, pos)) : original.call(entry);
    }

    @WrapOperation(
        method = "useConnector",
        at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/belt/item/BeltConnectorItem;maxLength()Ljava/lang/Integer;")
    )
    private static Integer bnt$reachFurther(Operation<Integer> original, @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
        return BntConveyors.isIndustrial(level, pos) ? BntConveyors.asIndustrial(original::call) : original.call();
    }

    @WrapOperation(
        method = "useConnector",
        at = @At(
            value = "INVOKE",
            target = "Lcom/simibubi/create/content/kinetics/belt/BeltSlicer;beltStatesCompatible(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;)Z"
        )
    )
    private static boolean bnt$sameKind(BlockState state, BlockState nextState, Operation<Boolean> original,
                                        @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos, @Local(ordinal = 2) BlockPos next) {
        return original.call(state, nextState) && BntConveyors.isIndustrial(level, pos) == BntConveyors.isIndustrial(level, next);
    }
}
