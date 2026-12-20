package dev.qwxon.bitsntracks.mixin.conveyor;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltRenderer;
import dev.qwxon.bitsntracks.client.BntConveyorModels;
import dev.qwxon.bitsntracks.client.BntLiftBelts;
import dev.qwxon.bitsntracks.client.BntLiftRenderer;
import dev.qwxon.bitsntracks.content.conveyor.BntConveyors;
import net.createmod.catnip.render.SpriteShiftEntry;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.DyeColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BeltRenderer.class, remap = false)
public abstract class BeltRendererMixin {
    private static final String BNT_RENDER_SAFE =
        "renderSafe(Lcom/simibubi/create/content/kinetics/belt/BeltBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V";

    @WrapOperation(
        method = BNT_RENDER_SAFE,
        at = @At(
            value = "INVOKE",
            target = "Lcom/simibubi/create/content/kinetics/belt/BeltRenderer;getSpriteShiftEntry(Lnet/minecraft/world/item/DyeColor;ZZ)Lnet/createmod/catnip/render/SpriteShiftEntry;"
        )
    )
    private SpriteShiftEntry bnt$industrialSprite(DyeColor color, boolean diagonal, boolean bottom, Operation<SpriteShiftEntry> original,
                                                  @Local(argsOnly = true) BeltBlockEntity belt) {
        return BntConveyors.isIndustrial(belt) ? BntConveyorModels.sprite(color, diagonal, bottom) : original.call(color, diagonal, bottom);
    }

    @ModifyExpressionValue(method = BNT_RENDER_SAFE, at = @At(value = "INVOKE", target = "Ljava/util/Optional;isPresent()Z"))
    private boolean bnt$shiftAtRest(boolean dyed, @Local(argsOnly = true) BeltBlockEntity belt) {
        return dyed || BntConveyors.isIndustrial(belt);
    }

    @ModifyExpressionValue(
        method = BNT_RENDER_SAFE,
        at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/animation/AnimationTickHolder;getRenderTime(Lnet/minecraft/world/level/LevelAccessor;)F")
    )
    private float bnt$followLift(float time, @Local(argsOnly = true) BeltBlockEntity belt, @Local(argsOnly = true) float partialTicks) {
        return BntConveyors.lifts(belt) ? BntLiftBelts.renderTime(belt, partialTicks, time) : time;
    }

    @Inject(method = "renderItems", at = @At("HEAD"), cancellable = true)
    private void bnt$renderLift(BeltBlockEntity belt, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay, CallbackInfo ci) {
        if (belt.isController() && belt.beltLength != 0 && BntConveyors.lifts(belt)) {
            BntLiftRenderer.render(belt, partialTicks, ms, buffer, light, overlay);
            ci.cancel();
        }
    }
}
