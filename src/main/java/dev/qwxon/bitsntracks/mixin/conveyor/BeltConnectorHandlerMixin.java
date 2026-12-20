package dev.qwxon.bitsntracks.mixin.conveyor;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorHandler;
import com.tterrag.registrate.util.entry.ItemEntry;
import dev.qwxon.bitsntracks.content.conveyor.BntConveyors;
import net.createmod.catnip.config.ConfigBase;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BeltConnectorHandler.class, remap = false)
public abstract class BeltConnectorHandlerMixin {
    @WrapOperation(
        method = "tick",
        at = @At(value = "INVOKE", target = "Lcom/tterrag/registrate/util/entry/ItemEntry;isIn(Lnet/minecraft/world/item/ItemStack;)Z")
    )
    private static boolean bnt$showPath(ItemEntry<?> entry, ItemStack stack, Operation<Boolean> original) {
        return original.call(entry, stack) || BntConveyors.isConnector(stack, true);
    }

    @WrapOperation(
        method = "tick",
        at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/config/ConfigBase$ConfigInt;get()Ljava/lang/Object;")
    )
    private static Object bnt$reachFurther(ConfigBase.ConfigInt config, Operation<Object> original, @Local ItemStack held) {
        Object length = original.call(config);
        return BntConveyors.isConnector(held, true) ? (Object) ((Integer) length * BntConveyors.LENGTH_FACTOR) : length;
    }

    @WrapOperation(
        method = "tick",
        at = @At(
            value = "INVOKE",
            target = "Lcom/simibubi/create/content/kinetics/belt/item/BeltConnectorItem;canConnect(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Z"
        )
    )
    private static boolean bnt$connectFurther(Level level, BlockPos first, BlockPos second, Operation<Boolean> original, @Local ItemStack held) {
        return BntConveyors.isConnector(held, true)
            ? BntConveyors.asIndustrial(() -> original.call(level, first, second))
            : original.call(level, first, second);
    }
}
