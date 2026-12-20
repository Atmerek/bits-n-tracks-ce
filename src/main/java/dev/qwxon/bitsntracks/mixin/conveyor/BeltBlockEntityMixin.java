package dev.qwxon.bitsntracks.mixin.conveyor;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import dev.qwxon.bitsntracks.access.BntConveyorAccess;
import dev.qwxon.bitsntracks.content.conveyor.BntConveyors;
import dev.qwxon.bitsntracks.content.conveyor.BntLift;
import dev.qwxon.bitsntracks.content.conveyor.BntLiftState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BeltBlockEntity.class, remap = false)
public abstract class BeltBlockEntityMixin extends KineticBlockEntity implements BntConveyorAccess {
    @Unique
    private static final String BNT_INDUSTRIAL = "BntIndustrial";
    @Unique
    private static final String BNT_CLEATS = "BntCleats";
    @Unique
    private static final String BNT_CLEAT_TOTAL = "BntCleatTotal";
    @Unique
    private static final String BNT_LIFTS = "BntLifts";

    @Shadow
    protected IItemHandler itemHandler;

    @Unique
    private boolean bnt$industrial;
    @Unique
    private boolean bnt$cleats;
    @Unique
    private int bnt$total;
    @Unique
    private boolean bnt$lifting;
    @Unique
    private final BntLiftState bnt$lift = new BntLiftState();

    private BeltBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Shadow
    protected abstract void initializeItemHandler();

    @Override
    public boolean bnt$isIndustrial() {
        return bnt$industrial;
    }

    @Override
    public void bnt$setIndustrial(boolean industrial) {
        bnt$industrial = industrial;
    }

    @Override
    public boolean bnt$hasCleats() {
        return bnt$cleats;
    }

    @Override
    public void bnt$setCleats(boolean cleats) {
        bnt$cleats = cleats;
    }

    @Override
    public int bnt$cleatTotal() {
        return bnt$total;
    }

    @Override
    public void bnt$setCleatTotal(int total) {
        bnt$total = total;
    }

    @Override
    public boolean bnt$lifts() {
        return bnt$lifting;
    }

    @Override
    public void bnt$setLifts(boolean lifts) {
        bnt$lifting = lifts;
    }

    @Override
    public BntLiftState bnt$lift() {
        return bnt$lift;
    }

    @Nullable
    @Override
    public IItemHandler bnt$itemHandler() {
        if (!isRemoved() && itemHandler == null) {
            initializeItemHandler();
        }
        return itemHandler;
    }

    @Override
    public void writeSafe(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeSafe(tag, registries);
        bnt$writeKind(tag);
    }

    @Unique
    private void bnt$writeKind(CompoundTag tag) {
        if (bnt$industrial) {
            tag.putBoolean(BNT_INDUSTRIAL, true);
        }
        if (bnt$cleats) {
            tag.putBoolean(BNT_CLEATS, true);
        }
        if (bnt$total > 0) {
            tag.putInt(BNT_CLEAT_TOTAL, bnt$total);
        }
    }

    @Inject(method = "write", at = @At("RETURN"))
    private void bnt$write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        bnt$writeKind(tag);
        if (bnt$lifting) {
            tag.putBoolean(BNT_LIFTS, true);
            bnt$lift.write(tag);
        }
    }

    @Inject(method = "read", at = @At("RETURN"))
    private void bnt$read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        boolean running = clientPacket && bnt$lifting && level != null && level.isClientSide;
        float shownPhase = bnt$lift.phase;
        int shownSpin = bnt$lift.spin;
        bnt$industrial = tag.getBoolean(BNT_INDUSTRIAL);
        bnt$cleats = tag.getBoolean(BNT_CLEATS);
        bnt$total = tag.getInt(BNT_CLEAT_TOTAL);
        bnt$lifting = tag.getBoolean(BNT_LIFTS);
        bnt$lift.read(tag);
        if (!bnt$lifting) {
            bnt$lift.run = Float.NaN;
        }
        if (running && bnt$lifting && shownSpin == bnt$lift.spin) {
            BntLift.keepShown((BeltBlockEntity) (Object) this, shownPhase);
        }
    }

    @Inject(method = "canInsertFrom", at = @At("HEAD"), cancellable = true)
    private void bnt$canInsertFrom(Direction side, CallbackInfoReturnable<Boolean> cir) {
        BeltBlockEntity self = (BeltBlockEntity) (Object) this;
        if (BntConveyors.lifts(self)) {
            cir.setReturnValue(BntLift.accepts(self, side));
        }
    }

    @Inject(method = "isOccupied", at = @At("HEAD"), cancellable = true)
    private void bnt$isOccupied(Direction side, CallbackInfoReturnable<Boolean> cir) {
        BeltBlockEntity self = (BeltBlockEntity) (Object) this;
        if (BntConveyors.lifts(self)) {
            cir.setReturnValue(BntLift.isOccupied(self, side));
        }
    }

    @Inject(method = "tryInsertingFromSide", at = @At("HEAD"), cancellable = true)
    private void bnt$insert(TransportedItemStack item, Direction side, boolean simulate, CallbackInfoReturnable<ItemStack> cir) {
        BeltBlockEntity self = (BeltBlockEntity) (Object) this;
        if (BntConveyors.lifts(self)) {
            cir.setReturnValue(BntLift.insert(self, item, side, simulate));
        }
    }
}
