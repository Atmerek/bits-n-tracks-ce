package dev.qwxon.bitsntracks.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.access.BntWheelMountAccess;
import dev.qwxon.bitsntracks.content.BntWheelMounts;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
    "com.mementomoney.offroadstepup.additions.compact_wheel_mount.CompactWheelMountRenderer",
    "com.mementomoney.offroadstepup.additions.lateral_wheel_mount.LateralWheelMountRenderer",
    "com.mementomoney.offroadstepup.additions.centered_wheel_mount.CenteredWheelMountRenderer"
}, remap = false)
public abstract class NarrowRoadsRendererMixin {
    @Unique
    private static final String BNT_COMPACT = "renderSafe(Lcom/mementomoney/offroadstepup/additions/compact_wheel_mount/CompactWheelMountBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V";
    @Unique
    private static final String BNT_LATERAL = "renderSafe(Lcom/mementomoney/offroadstepup/additions/lateral_wheel_mount/LateralWheelMountBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V";
    @Unique
    private static final String BNT_CENTERED = "renderSafe(Lcom/mementomoney/offroadstepup/additions/centered_wheel_mount/CenteredWheelMountBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V";

    @Unique
    private float bnt$scale = 1.0F;

    @Inject(method = {BNT_COMPACT, BNT_LATERAL, BNT_CENTERED}, at = @At("HEAD"), require = 0)
    private void bnt$readScale(@Coerce KineticBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay,
                               CallbackInfo ci) {
        bnt$scale = BntWheelMounts.scale(be);
    }

    @ModifyExpressionValue(
        method = BNT_CENTERED,
        at = @At(value = "INVOKE", target = "Ldev/ryanhcode/offroad/content/components/TireLike;radius()F"),
        require = 0
    )
    private float bnt$scaleRadius(float radius) {
        return radius * bnt$scale;
    }

    @Inject(
        method = {BNT_COMPACT, BNT_LATERAL, BNT_CENTERED},
        at = @At(value = "INVOKE", target = "Ldev/ryanhcode/offroad/content/components/TireLike;rotation()Lnet/minecraft/world/phys/Vec3;"),
        require = 0
    )
    private void bnt$scaleTire(@Coerce KineticBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay,
                               CallbackInfo ci) {
        ms.scale(bnt$scale, bnt$scale, bnt$scale);
    }

    @Inject(
        method = {BNT_COMPACT, BNT_LATERAL, BNT_CENTERED},
        at = @At(
            value = "INVOKE",
            target = "Ldev/engine_room/flywheel/lib/transform/PoseTransformStack;uncenter()Ldev/engine_room/flywheel/lib/transform/Translate;",
            shift = At.Shift.AFTER
        ),
        require = 0
    )
    private void bnt$moveOut(@Coerce KineticBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay,
                             CallbackInfo ci) {
        bnt$shift(be, ms, 1.0F);
    }

    @Inject(
        method = {BNT_COMPACT, BNT_LATERAL, BNT_CENTERED},
        at = @At(value = "INVOKE", target = "Ldev/simulated_team/simulated/util/SimColors;redstone(F)I", ordinal = 0),
        require = 0
    )
    private void bnt$moveBack(@Coerce KineticBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay,
                              CallbackInfo ci) {
        bnt$shift(be, ms, -1.0F);
    }

    @Unique
    private static void bnt$shift(KineticBlockEntity be, PoseStack ms, float sign) {
        if (be instanceof BntWheelMountAccess access && BntWheelMounts.is(be)) {
            ms.translate(sign * access.bnt$getWheelAcross(), sign * access.bnt$getWheelUp(), -sign * access.bnt$getWheelOut());
        }
    }
}
