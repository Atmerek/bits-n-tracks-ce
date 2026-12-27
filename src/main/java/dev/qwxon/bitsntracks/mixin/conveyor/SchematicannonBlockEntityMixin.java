package dev.qwxon.bitsntracks.mixin.conveyor;

import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltPart;
import com.simibubi.create.content.schematics.cannon.LaunchedItem;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;
import dev.qwxon.bitsntracks.access.BntConveyorAccess;
import dev.qwxon.bitsntracks.access.BntLaunchedBelt;
import dev.qwxon.bitsntracks.content.conveyor.BntConveyors;
import java.util.BitSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SchematicannonBlockEntity.class, remap = false)
public abstract class SchematicannonBlockEntityMixin {
    @Shadow
    public List<LaunchedItem> flyingBlocks;

    @Inject(
        method = "launchBlockOrBelt",
        at = @At(
            value = "INVOKE",
            target = "Lcom/simibubi/create/content/schematics/cannon/SchematicannonBlockEntity;launchBelt(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I[Lcom/simibubi/create/content/kinetics/belt/BeltBlockEntity$CasingType;)V",
            shift = At.Shift.AFTER
        )
    )
    private void bnt$launchIndustrial(BlockPos target, ItemStack icon, BlockState state, BlockEntity be, CallbackInfo ci) {
        if (!BntConveyors.isIndustrial(be) || flyingBlocks.isEmpty()) {
            return;
        }
        LaunchedItem launched = flyingBlocks.getLast();
        launched.stack = BntConveyors.connector(true);
        if (launched instanceof BntLaunchedBelt belt) {
            belt.bnt$setCleats(bnt$fitted(target, (BeltBlockEntity) be));
        }
    }

    @Unique
    private static BitSet bnt$fitted(BlockPos target, BeltBlockEntity belt) {
        BitSet fitted = new BitSet();
        boolean forward = belt.getBlockState().getValue(BeltBlock.PART) != BeltPart.END;
        BlockPos pos = target;
        for (int segment = 0; segment < belt.beltLength && pos != null; segment++) {
            BlockState state = belt.getLevel().getBlockState(pos);
            if (!(state.getBlock() instanceof BeltBlock)) {
                break;
            }
            fitted.set(segment, belt.getLevel().getBlockEntity(pos) instanceof BntConveyorAccess access && access.bnt$hasCleats());
            pos = BeltBlock.nextSegmentPosition(state, pos, forward);
        }
        return fitted;
    }
}
