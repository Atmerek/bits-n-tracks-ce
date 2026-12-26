package dev.qwxon.bitsntracks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.transport.BeltInventory;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import dev.qwxon.bitsntracks.content.conveyor.BntLift;
import net.createmod.catnip.levelWrappers.WrappedLevel;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class BntLiftRenderer {
    private static final float BELT_FACE = 5.0F / 16.0F;
    private static final float CORNER = 2.0F / 16.0F;
    private static final float END_OVERHANG = 0.05F / 16.0F;
    private static final float CAP = 0.75F;
    private static final float CAP_CENTRE = 0.25F;
    private static final float CORNER_ARC = CORNER * Mth.HALF_PI;
    private static final float CAP_STRETCH = (2.0F * CORNER_ARC + 2.0F * (BELT_FACE - CORNER)) / CAP;
    private static final float CLEAT_BASE = 13.0F / 16.0F;
    private static final float FLAT_OUT = 1.5F / 16.0F;
    private static final float FLAT_LYING = 0.5F / 16.0F;
    private static final float FLAT_SIZE = 0.4375F;
    private static final float BLOCK_SIZE = 0.5F;
    private static final float PACKAGE_SIZE = 1.0F;
    private static final float FLAT_GAP = 0.03125F;
    private static final float BLOCK_GAP = 0.21875F;
    private static final float BLOCK_STEP = 0.015625F;
    private static final int MAX_COPIES = 4;

    private record Spot(float height, float out, float turn) {
        private static Spot at(float along, int length) {
            float loop = 2.0F * length + 1.0F;
            float from = Mth.positiveModulo(along + CAP_CENTRE, loop) - CAP_CENTRE;
            if (from <= length + CAP_CENTRE) {
                return rising(from, length);
            }
            Spot mirrored = rising(2.0F * length + 2.0F * CAP_CENTRE - from, length);
            return new Spot(mirrored.height, -mirrored.out, Mth.PI - mirrored.turn);
        }

        private static Spot rising(float along, int length) {
            if (along < length / 2.0F) {
                Spot mirrored = rising(length - along, length);
                return new Spot(length - mirrored.height, mirrored.out, -mirrored.turn);
            }
            float over = (along - length + CORNER) * CAP_STRETCH;
            if (over <= 0.0F) {
                return new Spot(along, BELT_FACE, 0.0F);
            }
            if (over >= CORNER_ARC) {
                return new Spot(length + END_OVERHANG, BELT_FACE - CORNER - (over - CORNER_ARC), Mth.HALF_PI);
            }
            float turn = over / CORNER;
            return new Spot(length - CORNER + (CORNER + END_OVERHANG) * Mth.sin(turn), BELT_FACE - CORNER + CORNER * Mth.cos(turn), turn);
        }
    }

    private BntLiftRenderer() {
    }

    public static void render(BeltBlockEntity belt, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        Level level = belt.getLevel();
        float behind = BntLiftBelts.behind(belt, partialTicks);
        BlockPos bottom = BntLift.bottom(belt);
        int[] lights = new int[belt.beltLength];
        for (int i = 0; i < lights.length; i++) {
            lights[i] = level instanceof WrappedLevel ? light : LevelRenderer.getLightColor(level, bottom.above(i));
        }

        ms.pushPose();
        ms.translate(0.5F, bottom.getY() - belt.getBlockPos().getY(), 0.5F);
        ms.mulPose(Axis.YP.rotationDegrees(-BntLift.rise(belt).toYRot()));
        cleats(belt, BntLiftBelts.phase(belt, partialTicks), ms, buffer.getBuffer(RenderType.solid()), lights);
        BeltInventory inventory = belt.getInventory();
        for (TransportedItemStack item : inventory.getTransportedItems()) {
            item(belt, item, behind, ms, buffer, lights, overlay);
        }
        if (inventory.getLazyClientItem() != null) {
            item(belt, inventory.getLazyClientItem(), behind, ms, buffer, lights, overlay);
        }
        ms.popPose();
    }

    private static int lightAt(int[] lights, float height) {
        return lights[Mth.clamp((int) height, 0, lights.length - 1)];
    }

    private static void cleats(BeltBlockEntity belt, float phase, PoseStack ms, VertexConsumer consumer, int[] lights) {
        int length = belt.beltLength;
        int count = Math.round((2.0F * length + 1.0F) / BntLift.CLEAT_PITCH);
        for (int i = 0; i < count; i++) {
            Spot spot = Spot.at(phase + i * BntLift.CLEAT_PITCH, length);
            ms.pushPose();
            ms.translate(0.0F, spot.height, spot.out);
            ms.mulPose(Axis.XP.rotation(-spot.turn));
            ms.translate(-0.5F, -0.5F, -CLEAT_BASE);
            CachedBuffers.partial(BntConveyorModels.CLEAT, belt.getBlockState())
                .light(lightAt(lights, spot.height))
                .renderInto(ms, consumer);
            ms.popPose();
        }
    }

    private static void item(BeltBlockEntity belt, TransportedItemStack item, float behind, PoseStack ms, MultiBufferSource buffer, int[] lights, int overlay) {
        Spot spot = Spot.at(BntLift.height(belt, Mth.lerp(behind, item.beltPosition, item.prevBeltPosition)), belt.beltLength);
        int light = lightAt(lights, spot.height);

        Minecraft minecraft = Minecraft.getInstance();
        ItemRenderer renderer = minecraft.getItemRenderer();
        BakedModel model = renderer.getModel(item.stack, belt.getLevel(), null, 0);
        boolean parcel = PackageItem.isPackage(item.stack);
        boolean block = model.isGui3d();
        int copies = parcel ? 1 : Math.min(MAX_COPIES, 1 + Mth.log2(item.stack.getCount()) / 2);
        float size = parcel ? PACKAGE_SIZE : block ? BLOCK_SIZE : FLAT_SIZE;
        float ahead = block ? size / 4.0F : size / 2.0F;
        float sin = Mth.sin(spot.turn);
        float cos = Mth.cos(spot.turn);
        float off = block ? ahead : Mth.lerp(Math.abs(sin), FLAT_OUT, FLAT_LYING);

        ms.pushPose();
        ms.translate(0.0F, spot.height + sin * off + cos * ahead, spot.out + cos * off - sin * ahead);
        if (!block) {
            ms.mulPose(Axis.XP.rotation(-spot.turn));
        }
        for (int i = 0; i < copies; i++) {
            float offset = i - (copies - 1) / 2.0F;
            ms.pushPose();
            if (block) {
                ms.translate(offset * BLOCK_GAP, i * BLOCK_STEP, i * BLOCK_STEP);
            } else {
                ms.translate(offset * FLAT_GAP, 0.0F, offset * FLAT_GAP);
            }
            ms.scale(size, size, size);
            renderer.render(item.stack, ItemDisplayContext.FIXED, false, ms, buffer, light, overlay, model);
            ms.popPose();
        }
        ms.popPose();
    }
}
