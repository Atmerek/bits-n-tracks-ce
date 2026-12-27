package dev.qwxon.bitsntracks.mixin.conveyor;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.schematics.cannon.LaunchedItem;
import dev.qwxon.bitsntracks.access.BntLaunchedBelt;
import dev.qwxon.bitsntracks.content.conveyor.BntConveyors;
import java.util.BitSet;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = LaunchedItem.ForBelt.class, remap = false)
public abstract class LaunchedBeltMixin extends LaunchedItem.ForBlockState implements BntLaunchedBelt {
    @Unique
    private static final String BNT_CLEATS = "BntCleats";

    @Unique
    private BitSet bnt$cleats = new BitSet();

    private LaunchedBeltMixin() {
        super(null, null, null, null, null);
    }

    @Override
    public void bnt$setCleats(BitSet cleats) {
        bnt$cleats = cleats;
    }

    @ModifyReturnValue(method = "serializeNBT", at = @At("RETURN"))
    private CompoundTag bnt$write(CompoundTag tag) {
        if (!bnt$cleats.isEmpty()) {
            tag.putLongArray(BNT_CLEATS, bnt$cleats.toLongArray());
        }
        return tag;
    }

    @Inject(method = "readNBT", at = @At("RETURN"))
    private void bnt$read(CompoundTag tag, HolderLookup.Provider registries, HolderGetter<Block> blocks, CallbackInfo ci) {
        bnt$cleats = BitSet.valueOf(tag.getLongArray(BNT_CLEATS));
    }

    @WrapMethod(method = "place")
    private void bnt$placeIndustrial(Level level, Operation<Void> original) {
        if (!BntConveyors.isConnector(stack, true)) {
            original.call(level);
            return;
        }
        BntConveyors.asIndustrial(() -> original.call(level));
        if (!bnt$cleats.isEmpty()) {
            BntConveyors.setCleats(level, target, bnt$cleats::get);
        }
    }
}
