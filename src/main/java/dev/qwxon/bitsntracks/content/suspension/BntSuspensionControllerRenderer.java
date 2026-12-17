package dev.qwxon.bitsntracks.content.suspension;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.ShaftRenderer;
import dev.qwxon.bitsntracks.client.BntRenderTypes;
import dev.qwxon.bitsntracks.client.BntSuspensionControllerModels;
import dev.qwxon.bitsntracks.content.suspension.BntSuspensionControllerBlockEntity.Channel;
import dev.simulated_team.simulated.util.SimColors;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

public class BntSuspensionControllerRenderer extends ShaftRenderer<BntSuspensionControllerBlockEntity> {
    public BntSuspensionControllerRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(BntSuspensionControllerBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        super.renderSafe(be, partialTicks, ms, buffer, light, overlay);
        BlockState state = be.getBlockState();
        float angle = AngleHelper.horizontalAngle(state.getValue(BntSuspensionControllerBlock.FACING)) + 180.0F;
        for (Channel channel : Channel.values()) {
            CachedBuffers.partial(BntSuspensionControllerModels.SLIDER, state)
                .center()
                .rotateYDegrees(angle)
                .uncenter()
                .translate(channel.sliderOffset / 16.0F, be.shownValue(channel, partialTicks) * BntSuspensionControllerBlockEntity.SLIDER_TRAVEL_PX / 16.0F, 0.0F)
                .light(light)
                .renderInto(ms, buffer.getBuffer(BntRenderTypes.solid()));
        }
        for (Channel channel : Channel.values()) {
            CachedBuffers.partial(BntSuspensionControllerModels.mark(channel), state)
                .center()
                .rotateYDegrees(angle)
                .uncenter()
                .color(SimColors.redstone(be.shownSignal(channel, partialTicks) / 15.0F))
                .disableDiffuse()
                .light(light)
                .renderInto(ms, buffer.getBuffer(BntRenderTypes.cutout()));
        }
    }
}
