package dev.qwxon.bitsntracks.mixin.conveyor;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.transport.BeltInventory;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import dev.qwxon.bitsntracks.access.BntBeltInventoryAccess;
import dev.qwxon.bitsntracks.content.conveyor.BntBeltTicks;
import dev.qwxon.bitsntracks.content.conveyor.BntConveyors;
import dev.qwxon.bitsntracks.content.conveyor.BntLift;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BeltInventory.class, remap = false)
public abstract class BeltInventoryMixin implements BntBeltInventoryAccess {
    @Unique
    private static final float BNT_JOINT_GAP = 0.25F;
    @Unique
    private static final float BNT_PLAIN_JOINT_GAP = 0.75F;

    @Shadow
    @Final
    BeltBlockEntity belt;
    @Shadow
    @Final
    private List<TransportedItemStack> items;
    @Shadow
    @Final
    List<TransportedItemStack> toInsert;
    @Shadow
    @Final
    List<TransportedItemStack> toRemove;
    @Shadow
    boolean beltMovementPositive;
    @Shadow
    TransportedItemStack lazyClientItem;

    @Shadow
    private void insert(TransportedItemStack newStack) {
    }

    @Override
    public boolean bnt$applyPending() {
        if (toInsert.isEmpty() && toRemove.isEmpty()) {
            return false;
        }
        toInsert.forEach(this::insert);
        toInsert.clear();
        items.removeAll(toRemove);
        toRemove.clear();
        return true;
    }

    @Override
    public List<TransportedItemStack> bnt$pending() {
        return toInsert;
    }

    @Override
    public boolean bnt$isTaken(TransportedItemStack stack) {
        return toRemove.contains(stack);
    }

    @Override
    public boolean bnt$orderBy(boolean positive) {
        if (beltMovementPositive == positive) {
            return false;
        }
        beltMovementPositive = positive;
        Collections.reverse(items);
        return !items.isEmpty();
    }

    @Override
    public void bnt$turnOver(int length) {
        beltMovementPositive = !beltMovementPositive;
        for (TransportedItemStack item : items) {
            item.beltPosition = length - item.beltPosition;
            item.prevBeltPosition = length - item.prevBeltPosition;
            item.insertedAt = length - 1 - item.insertedAt;
        }
    }

    @Override
    public void bnt$setLeaving(TransportedItemStack stack) {
        lazyClientItem = stack;
        lazyClientItem.locked = false;
    }

    @Override
    public void bnt$ageLeaving() {
        if (lazyClientItem == null) {
            return;
        }
        if (lazyClientItem.locked) {
            lazyClientItem = null;
        } else {
            lazyClientItem.locked = true;
        }
    }

    @WrapMethod(method = "tick")
    private void bnt$tickOwn(Operation<Void> original) {
        if (BntConveyors.lifts(belt)) {
            BntLift.tick((BeltInventory) (Object) this, belt);
        } else if (BntConveyors.isIndustrial(belt)) {
            BntBeltTicks.industrial(original::call);
        } else {
            original.call();
        }
    }

    @ModifyVariable(method = "tick", at = @At("LOAD"), index = 7)
    private float bnt$packTighter(float spacing, @Local(ordinal = 0) TransportedItemStack ahead, @Local(ordinal = 1) TransportedItemStack item) {
        return BntConveyors.isIndustrial(belt) ? BntConveyors.spacing(item, ahead) : spacing;
    }

    @ModifyExpressionValue(method = "isBlocking", at = @At(value = "CONSTANT", args = "floatValue=1.0"))
    private float bnt$admitSooner(float spacing, @Local(argsOnly = true) int segment, @Local(argsOnly = true) Direction side,
                                  @Local(argsOnly = true) TransportedItemStack stack) {
        if (!BntConveyors.isIndustrial(belt)) {
            return BntConveyors.isFedByIndustrial(belt, segment, side) ? BNT_PLAIN_JOINT_GAP : spacing;
        }
        float needed = BntConveyors.spacing(stack, null);
        return side == belt.getMovementFacing() && needed < spacing ? BNT_JOINT_GAP : needed;
    }

    @Inject(method = "canInsertAtFromSide", at = @At("HEAD"), cancellable = true)
    private void bnt$canInsert(int segment, Direction side, CallbackInfoReturnable<Boolean> cir) {
        if (BntConveyors.lifts(belt)) {
            cir.setReturnValue(belt.getSpeed() != 0.0F && BntLift.hasRoom((BeltInventory) (Object) this, belt, segment));
        }
    }

    @Inject(method = "addItem", at = @At("HEAD"))
    private void bnt$placeOnCleat(TransportedItemStack newStack, CallbackInfo ci) {
        if (BntConveyors.lifts(belt) && belt.beltLength > 0) {
            BntLift.place(belt, newStack);
        }
    }
}
