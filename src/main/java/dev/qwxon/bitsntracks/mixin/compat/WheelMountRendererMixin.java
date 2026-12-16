package dev.qwxon.bitsntracks.mixin.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer;
import dev.qwxon.bitsntracks.access.BntWheelMountAccess;
import dev.qwxon.bitsntracks.client.BntWheelMountRenderer;
import dev.qwxon.bitsntracks.content.BntMountOwnership;
import dev.qwxon.bitsntracks.content.BntMountPart;
import dev.qwxon.bitsntracks.content.BntWheelMounts;
import dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
    "dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountRenderer",
    "dev.qwxon.tracks.content.blocks.wheel_mount.AdjustableWheelMountRenderer"
}, remap = false)
public abstract class WheelMountRendererMixin extends KineticBlockEntityRenderer<WheelMountBlockEntity> {
    private WheelMountRendererMixin(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Inject(
        method = "renderSafe(Ldev/ryanhcode/offroad/content/blocks/wheel_mount/WheelMountBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
        at = @At("HEAD"),
        cancellable = true,
        require = 0
    )
    private void bnt$renderTuned(WheelMountBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay,
                                 CallbackInfo ci) {
        if (!(be instanceof BntWheelMountAccess access) || !BntMountOwnership.active(be)
            || !BntMountOwnership.takesOver() && !BntWheelMounts.tuned(access)) {
            return;
        }
        ci.cancel();
        if (!BntWheelMounts.hidden(access, BntMountPart.HOUSING) && !BntMountOwnership.invisible(be.getBlockState())) {
            BlockState state = getRenderedBlockState(be);
            renderRotatingBuffer(be, getRotatedModel(be, state), ms, buffer.getBuffer(getRenderType(be, state)), light);
        }
        FilteringRenderer.renderOnBlockEntity(be, partialTicks, ms, buffer, light, overlay);
        BntWheelMountRenderer.render(be, access, partialTicks, ms, buffer, light, overlay);
    }
}
