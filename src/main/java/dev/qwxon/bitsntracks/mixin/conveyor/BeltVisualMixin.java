package dev.qwxon.bitsntracks.mixin.conveyor;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltVisual;
import com.simibubi.create.content.processing.burner.ScrollInstance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.qwxon.bitsntracks.client.BntConveyorModels;
import dev.qwxon.bitsntracks.client.BntLiftBelts;
import dev.qwxon.bitsntracks.content.conveyor.BntConveyors;
import net.createmod.catnip.render.SpriteShiftEntry;
import net.minecraft.world.item.DyeColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BeltVisual.class, remap = false)
public abstract class BeltVisualMixin extends KineticBlockEntityVisual<BeltBlockEntity> {
    private BeltVisualMixin(VisualizationContext context, BeltBlockEntity blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
    }

    @WrapOperation(
        method = {"<init>", "update"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/simibubi/create/content/kinetics/belt/BeltRenderer;getSpriteShiftEntry(Lnet/minecraft/world/item/DyeColor;ZZ)Lnet/createmod/catnip/render/SpriteShiftEntry;"
        )
    )
    private SpriteShiftEntry bnt$industrialSprite(DyeColor color, boolean diagonal, boolean bottom, Operation<SpriteShiftEntry> original) {
        return BntConveyors.isIndustrial(blockEntity) ? BntConveyorModels.sprite(color, diagonal, bottom) : original.call(color, diagonal, bottom);
    }

    @Inject(method = "setup", at = @At("RETURN"))
    private void bnt$followLift(ScrollInstance key, boolean bottom, SpriteShiftEntry spriteShift, CallbackInfoReturnable<ScrollInstance> cir) {
        if (BntConveyors.lifts(blockEntity)) {
            BntLiftBelts.anchor(blockEntity, key);
        }
    }
}
