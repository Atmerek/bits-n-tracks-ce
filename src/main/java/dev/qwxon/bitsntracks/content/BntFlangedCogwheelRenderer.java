package dev.qwxon.bitsntracks.content;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.KineticEffectHandler;
import dev.qwxon.bitsntracks.access.KineticBlockEntityPhysicsAccess;
import dev.qwxon.bitsntracks.client.BntClientCompat;
import dev.qwxon.bitsntracks.client.BntSqueezedModel;
import dev.qwxon.bitsntracks.client.BntSuspensionPlacement;
import dev.qwxon.bitsntracks.client.BntTireMesh;
import dev.qwxon.bitsntracks.content.suspension.BntBogieRenderer;
import dev.qwxon.bitsntracks.content.suspension.BntSuspension;
import dev.qwxon.bitsntracks.content.suspension.BntSuspensionPieceRenderer;
import dev.qwxon.bitsntracks.mixin.accessor.KineticBlockEntityEffectsAccessor;
import dev.qwxon.bitsntracks.mixin.accessor.KineticEffectHandlerAccessor;
import net.createmod.catnip.render.SuperByteBuffer;
import net.createmod.catnip.theme.Color;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class BntFlangedCogwheelRenderer extends KineticBlockEntityRenderer<BntFlangedCogwheelBlockEntity> {
    public BntFlangedCogwheelRenderer(Context context) {
        super(context);
    }

    @Override
    public int getViewDistance() {
        return BntClientCompat.trackViewDistance();
    }

    public static BlockState modelState(KineticBlockEntity be) {
        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof BntFlangedCogwheelBlock)) {
            return state;
        }
        state = state.setValue(BntFlangedCogwheelBlock.PHYSICS, false);
        return BntSuspension.isWideBogie(be) ? state.setValue(BntCogwheelPairing.WIDE, BntWideSide.NONE) : state;
    }

    public static boolean cutout(BlockState state) {
        return BntCogwheels.isIndustrial(state);
    }

    protected void renderSafe(BntFlangedCogwheelBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        if (be instanceof KineticBlockEntityPhysicsAccess access && access.bnt$isHiddenByLever()) {
            return;
        }
        if (!BntVisualized.drawn(be)) {
            BlockState renderState = modelState(be);
            BlockState live = be.getLevel() == null ? be.getBlockState() : be.getLevel().getBlockState(be.getBlockPos());
            int trim = BntCogwheelWidth.trim(live);
            BntShaftEnds shafts = BntCogwheelShafts.ends(live);
            int paint = be.paint();
            SuperByteBuffer model = paint != BntPaint.NONE
                ? BntSqueezedModel.paintedBuffer(renderState, trim, shafts, false)
                : BntSqueezedModel.changes(renderState, trim, shafts)
                ? BntSqueezedModel.buffer(renderState, trim, shafts)
                : this.getRotatedModel(be, renderState);
            ms.pushPose();
            Vec3 translation = BntCogwheels.getModelTranslation(be, partialTicks);
            ms.translate(translation.x, translation.y, translation.z);
            VertexConsumer consumer = buffer.getBuffer(this.getRenderType(be, renderState));
            renderRotatingBuffer(be, model, ms, consumer, light);
            if (paint != BntPaint.NONE) {
                SuperByteBuffer coat = standardKineticRotationTransform(BntSqueezedModel.paintedBuffer(renderState, trim, shafts, true), be, light);
                coat.color(coatColour(be, paint)).renderInto(ms, consumer);
            }
            BntTireMesh.Key tire = BntTireMesh.key(be);
            if (tire != null) {
                Axis axis = tire.axis();
                float angle = getAngleForBe(be, be.getBlockPos(), axis);
                ms.rotateAround(com.mojang.math.Axis.of(Direction.get(AxisDirection.POSITIVE, axis).step()).rotation(angle), 0.5F, 0.5F, 0.5F);
                BntTireMesh.render(tire, ms.last(), buffer, light);
            }
            ms.popPose();
        }
        if (!BntFlangedCogwheelBlock.physics(be.getBlockState())) {
            return;
        }
        if (!BntVisualized.drawn(be)) {
            BntSuspensionPieceRenderer.renderAttached(be, partialTicks, ms, buffer, light, overlay);
        }
        if (BntSuspensionPlacement.previewAt(be.getBlockPos())) {
            BntSuspensionPieceRenderer.renderGhost(be, BntSuspensionPlacement.side(), BntSuspensionPlacement.facing(),
                BntSuspensionPlacement.up(), BntSuspensionPlacement.previewFits(), partialTicks, ms, buffer);
        }
        if (BntSuspensionPlacement.bogiePreviewAt(be.getBlockPos())) {
            BntBogieRenderer.renderGhost(be, BntSuspensionPlacement.bogieFacing(), BntSuspensionPlacement.bogieDrop(),
                BntSuspensionPlacement.bogiePreviewFits(), ms, buffer);
        }
    }

    private static Color coatColour(BntFlangedCogwheelBlockEntity be, int paint) {
        Color dye = new Color(paint, false);
        KineticEffectHandler effects = ((KineticBlockEntityEffectsAccessor)be).bnt$getEffects();
        float stress = effects == null ? 0.0F : ((KineticEffectHandlerAccessor)effects).bnt$getOverStressedEffect();
        if (stress == 0.0F) {
            return dye;
        }
        Color tint = Color.WHITE.mixWith(stress > 0.0F ? Color.RED : Color.SPRING_GREEN, Math.abs(stress));
        return new Color(dye.getRed() * tint.getRed() / 255, dye.getGreen() * tint.getGreen() / 255, dye.getBlue() * tint.getBlue() / 255, 255);
    }

    protected RenderType getRenderType(BntFlangedCogwheelBlockEntity be, BlockState state) {
        return cutout(state) ? RenderType.cutout() : super.getRenderType(be, state);
    }
}
