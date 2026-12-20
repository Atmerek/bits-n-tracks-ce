package dev.qwxon.bitsntracks.mixin.conveyor;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltHelper;
import com.simibubi.create.content.kinetics.belt.BeltPart;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.BeltInventory;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import com.tterrag.registrate.util.entry.ItemEntry;
import dev.qwxon.bitsntracks.content.conveyor.BntConveyors;
import dev.qwxon.bitsntracks.content.conveyor.BntLift;
import dev.qwxon.bitsntracks.index.BitsNTracksItems;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BeltBlock.class, remap = false)
public abstract class BeltBlockMixin {
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void bnt$fitCleats(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                               BlockHitResult hit, CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (player.isShiftKeyDown() || !player.mayBuild()) {
            return;
        }
        ItemInteractionResult result = BntConveyors.fitCleats(level, pos, player, stack);
        if (result != null) {
            cir.setReturnValue(result);
        }
    }

    @WrapOperation(
        method = "useItemOn",
        at = @At(value = "INVOKE", target = "Lcom/tterrag/registrate/util/entry/ItemEntry;isIn(Lnet/minecraft/world/item/ItemStack;)Z")
    )
    private boolean bnt$matchConnector(ItemEntry<?> entry, ItemStack stack, Operation<Boolean> original,
                                       @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
        return entry == AllItems.BELT_CONNECTOR
            ? BntConveyors.isConnector(stack, BntConveyors.isIndustrial(level, pos))
            : original.call(entry, stack);
    }

    @WrapOperation(
        method = "useItemOn",
        at = @At(
            value = "INVOKE",
            target = "Lcom/simibubi/create/content/kinetics/belt/transport/BeltInventory;applyToEachWithin(FFLjava/util/function/Function;)V"
        )
    )
    private void bnt$takeOne(BeltInventory inventory, float position, float reach, Function<TransportedItemStack, TransportedResult> take,
                             Operation<Void> original, @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos,
                             @Local(argsOnly = true) BlockHitResult hit) {
        BeltBlockEntity belt = BeltHelper.getSegmentBE(level, pos);
        if (!BntConveyors.isIndustrial(belt)) {
            original.call(inventory, position, reach, take);
            return;
        }
        TransportedItemStack aimed = BntConveyors.aimedItem(inventory, belt, hit.getLocation(), position, reach);
        if (aimed != null) {
            original.call(inventory, aimed.beltPosition, reach,
                (Function<TransportedItemStack, TransportedResult>) item -> item == aimed ? take.apply(item) : TransportedResult.doNothing());
        }
    }

    @ModifyReturnValue(method = "getCloneItemStack", at = @At("RETURN"))
    private ItemStack bnt$pickConnector(ItemStack original, BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return BntConveyors.isIndustrial(level, pos) ? BntConveyors.connector(true) : original;
    }

    @ModifyReturnValue(method = "getDrops", at = @At("RETURN"))
    private List<ItemStack> bnt$dropConnector(List<ItemStack> drops, BlockState state, LootParams.Builder builder) {
        BlockEntity be = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (BntConveyors.isIndustrial(be)) {
            drops.replaceAll(stack -> AllItems.BELT_CONNECTOR.isIn(stack) ? BitsNTracksItems.INDUSTRIAL_BELT.asStack(stack.getCount()) : stack);
        }
        int cleats = BntConveyors.cleatTotal(be);
        if (cleats > 0) {
            drops.add(BitsNTracksItems.GROUSER.asStack(cleats));
        }
        return drops;
    }

    @Inject(method = "entityInside", at = @At("HEAD"))
    private void bnt$collect(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        if (!level.isClientSide && BntConveyors.isVertical(state)) {
            BntLift.collect(level, pos, entity);
        }
    }

    @WrapOperation(
        method = "initBelt",
        at = @At(
            value = "INVOKE",
            target = "Lcom/simibubi/create/content/kinetics/belt/BeltBlock;getBeltChain(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;)Ljava/util/List;"
        )
    )
    private static List<BlockPos> bnt$unify(LevelAccessor level, BlockPos controller, Operation<List<BlockPos>> original) {
        List<BlockPos> chain = original.call(level, controller);
        BntConveyors.unify(level, chain);
        return chain;
    }

    @WrapOperation(
        method = "initBelt",
        at = @At(
            value = "INVOKE",
            target = "Lcom/simibubi/create/content/kinetics/belt/BeltBlock;canTransportObjects(Lnet/minecraft/world/level/block/state/BlockState;)Z"
        )
    )
    private static boolean bnt$keepLifted(BlockState state, Operation<Boolean> original, @Local BeltBlockEntity belt) {
        if (BntConveyors.lifts(belt)) {
            return true;
        }
        BntConveyors.settle(belt);
        return original.call(state);
    }

    @WrapOperation(
        method = "getRequiredItems",
        at = @At(value = "INVOKE", target = "Lcom/tterrag/registrate/util/entry/ItemEntry;asStack()Lnet/minecraft/world/item/ItemStack;")
    )
    private ItemStack bnt$requireConnector(ItemEntry<?> entry, Operation<ItemStack> original, @Local(argsOnly = true) BlockEntity be) {
        return entry == AllItems.BELT_CONNECTOR ? BntConveyors.connector(BntConveyors.isIndustrial(be)) : original.call(entry);
    }

    @ModifyReturnValue(method = "getRequiredItems", at = @At("RETURN"))
    private ItemRequirement bnt$requireCleats(ItemRequirement required, BlockState state, BlockEntity be) {
        int cleats = BntConveyors.cleatTotal(be);
        return cleats > 0 && state.getValue(BeltBlock.PART) == BeltPart.START
            ? required.union(new ItemRequirement(ItemRequirement.ItemUseType.CONSUME, BitsNTracksItems.GROUSER.asStack(cleats)))
            : required;
    }
}
