package dev.qwxon.bitsntracks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import dev.qwxon.bitsntracks.access.BntWheelMountAccess;
import dev.qwxon.bitsntracks.content.BntMountPart;
import dev.qwxon.bitsntracks.content.BntNarrowRoads;
import dev.qwxon.bitsntracks.content.BntWheelMounts;
import dev.qwxon.bitsntracks.physics.BntTuning;
import dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlockEntity;
import dev.ryanhcode.offroad.content.components.TireLike;
import dev.ryanhcode.offroad.index.OffroadDataComponents;
import dev.ryanhcode.offroad.index.OffroadPartialModels;
import dev.simulated_team.simulated.util.SimColors;
import java.util.List;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Vector3f;

@OnlyIn(Dist.CLIENT)
public final class BntWheelMountRenderer {
    private static final double TELE_PIVOT_Y = -0.375;
    private static final double TELE_REACH = 0.75;
    private static final double MOUNT_Z = 0.25;
    private static final double WHEEL_Z = -1.625;
    private static final double SPRING_PIVOT_X = 0.5;
    private static final double SPRING_PIVOT_Y = 0.9375;
    private static final double SPRING_PIVOT_Z = 0.0625;
    private static final double SPRING_REACH = 0.1875;
    private static final double SPRING_DROP = 0.4375 - 0.125;
    private static final float SPRING_CAPS = 0.25F;
    private static final float SPRING_MIDDLE_PIVOT = 0.8125F;
    private static final float SPRING_MIDDLE_LENGTH = 0.875F;
    private static final double AIR_EXTENSION = 0.65;
    private static final float MIN_SPAN = 1.0E-3F;
    private static final float COIL_X0 = 6.0F / 16.0F;
    private static final float COIL_X1 = 10.0F / 16.0F;
    private static final float COIL_Z0 = -1.0F / 16.0F;
    private static final float COIL_Z1 = 3.0F / 16.0F;
    private static final float COIL_U0 = 0.0F;
    private static final float COIL_U1 = 2.0F / 16.0F;
    private static final float COIL_V0 = 10.0F / 16.0F;
    private static final float COIL_V1 = 1.0F;
    private static final RandomSource RANDOM = RandomSource.create();
    private static final double ROD_OVERHANG = 0.1;
    private static final double NARROW_REACH = 0.375;
    private static final double OUTLINE_NO_TIRE = 0.25;
    private static final double OUTLINE_HALF_WIDTH = 0.3125;
    private static final double OUTLINE_MARGIN = 1.0 / 32.0;
    private static final ResourceLocation SCALABLE_WHEELS_SCALE = ResourceLocation.fromNamespaceAndPath("big_tires_scaler", "wheel_scale");

    private BntWheelMountRenderer() {
    }

    public static void render(WheelMountBlockEntity be, BntWheelMountAccess access, float partialTicks, PoseStack ms,
                              MultiBufferSource buffer, int light, int overlay) {
        VertexConsumer vb = buffer.getBuffer(RenderType.cutoutMipped());
        BlockState state = be.getBlockState();
        Direction direction = state.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite();
        boolean whole = access.bnt$isWheelWhole();
        double out = whole ? 0.0 : access.bnt$getWheelOut();
        double across = whole ? 0.0 : access.bnt$getWheelAcross();
        double up = whole ? 0.0 : access.bnt$getWheelUp();
        double wheelY = -be.getLerpedExtension(partialTicks) + up;

        ms.pushPose();
        TransformStack.of(ms).center()
            .rotateYDegrees(AngleHelper.horizontalAngle(direction))
            .rotateXDegrees(AngleHelper.verticalAngle(direction))
            .uncenter();
        ms.pushPose();
        if (whole) {
            ms.translate(access.bnt$getWheelAcross(), access.bnt$getWheelUp(), -access.bnt$getWheelOut());
        }

        boolean arm = !BntWheelMounts.hidden(access, BntMountPart.ARM);
        if (arm) {
            double teleRun = TELE_REACH + out;
            double teleRise = wheelY - TELE_PIVOT_Y;
            double teleFlat = Math.sqrt(across * across + teleRun * teleRun);
            double teleLength = Math.sqrt(teleRise * teleRise + teleFlat * teleFlat);
            ms.pushPose();
            ms.translate(0.0, TELE_PIVOT_Y, 0.0);
            ms.translate(0.5, 0.5, 0.5);
            ms.mulPose(Axis.YP.rotation((float)Math.atan2(-across, teleRun)));
            ms.mulPose(Axis.XP.rotation((float)Math.atan2(teleRise, teleFlat)));
            ms.translate(-0.5, -0.5, -0.5);
            CachedBuffers.partial(OffroadPartialModels.TELE_OUTER, state).light(light).renderInto(ms, vb);
            ms.pushPose();
            ms.translate(0.0, 0.0, 0.5);
            ms.scale(1.0F, 1.0F, (float)(teleLength + ROD_OVERHANG));
            CachedBuffers.partial(BntWheelMountModels.ROD, state).light(light).renderInto(ms, vb);
            ms.popPose();
            ms.translate(0.0, 0.0, -(teleLength - 1.0));
            CachedBuffers.partial(OffroadPartialModels.TELE_INNER, state).light(light).renderInto(ms, vb);
            CachedBuffers.partial(BntWheelMountModels.TUBE_CAPS, state).light(light).renderInto(ms, vb);
            ms.popPose();
        }

        ms.pushPose();
        ms.translate(across, wheelY, MOUNT_Z - out);
        ms.translate(0.5, 0.5, 0.5);
        ms.rotateAround(Axis.YP.rotation((float)access.bnt$getLerpedYaw(partialTicks)), 0.0F, 0.0F, -1.0F);
        ms.translate(-0.5, -0.5, -0.5);
        if (arm) {
            CachedBuffers.partial(OffroadPartialModels.TELE_MOUNT, state).light(light).renderInto(ms, vb);
        }
        ms.translate(0.5, 0.5, 0.5);
        ms.translate(0.0, 0.0, WHEEL_Z);
        double spin = -be.getLerpedAngle(partialTicks)
            * (direction.getAxisDirection() == AxisDirection.POSITIVE ? 1.0 : -1.0)
            * (direction.getAxis() == Direction.Axis.X ? 1.0 : -1.0);
        ms.mulPose(Axis.ZP.rotation((float)spin));
        renderTire(be, state, ms, buffer, vb, light, overlay);
        ms.popPose();

        if (!BntWheelMounts.hidden(access, BntMountPart.SPRING)) {
            double springRun = SPRING_REACH + out;
            double springRise = wheelY - SPRING_DROP;
            double springFlat = Math.sqrt(across * across + springRun * springRun);
            float span = springSpan(springRise, springFlat);
            float airSpan = springSpan(up - AIR_EXTENSION * BntTuning.TRAVEL.scale(access) - SPRING_DROP, springFlat);
            float originalAirSpan = springSpan(-AIR_EXTENSION - SPRING_DROP, SPRING_REACH);
            ms.pushPose();
            ms.translate(SPRING_PIVOT_X, SPRING_PIVOT_Y, SPRING_PIVOT_Z);
            ms.mulPose(Axis.YP.rotation((float)Math.atan2(-across, springRun)));
            ms.mulPose(Axis.XP.rotation((float)(Math.atan2(springRise, springFlat) + Math.PI / 2.0)));
            ms.translate(-SPRING_PIVOT_X, -SPRING_PIVOT_Y, -SPRING_PIVOT_Z);
            CachedBuffers.partial(OffroadPartialModels.SPRING_UPPER, state).light(light).renderInto(ms, vb);
            if (airSpan > MIN_SPAN) {
                renderCoil(ms, vb, span, span * originalAirSpan / airSpan, light);
            }
            CachedBuffers.partial(OffroadPartialModels.SPRING_LOWER, state).light(light)
                .translate(0.0, -(span - SPRING_MIDDLE_LENGTH), 0.0)
                .renderInto(ms, vb);
            ms.popPose();
        }
        ms.popPose();

        if (!BntWheelMounts.hidden(access, BntMountPart.HOUSING)) {
            CachedBuffers.partial(OffroadPartialModels.DIODE_LEFT, state).light(light)
                .color(SimColors.redstone(access.bnt$getSteeringLeft() / 15.0F)).renderInto(ms, vb);
            CachedBuffers.partial(OffroadPartialModels.DIODE_RIGHT, state).light(light)
                .color(SimColors.redstone(access.bnt$getSteeringRight() / 15.0F)).renderInto(ms, vb);
        }
        ms.popPose();
    }

    private static float springSpan(double rise, double flat) {
        return Math.max(0.0F, (float)Math.sqrt(rise * rise + flat * flat) - SPRING_CAPS);
    }

    private static void renderCoil(PoseStack ms, VertexConsumer vb, float span, float tile, int light) {
        List<BakedQuad> quads = OffroadPartialModels.SPRING_MIDDLE.get().getQuads(null, null, RANDOM, ModelData.EMPTY, null);
        if (quads.isEmpty() || span <= MIN_SPAN || tile <= MIN_SPAN) {
            return;
        }
        TextureAtlasSprite sprite = quads.get(0).getSprite();
        PoseStack.Pose pose = ms.last();
        float u0 = sprite.getU(COIL_U0);
        float u1 = sprite.getU(COIL_U1);
        float v0 = sprite.getV(COIL_V0);
        for (float done = 0.0F; done < span - MIN_SPAN; done += tile) {
            float piece = Math.min(tile, span - done);
            float top = SPRING_MIDDLE_PIVOT - done;
            float bottom = top - piece;
            float v1 = sprite.getV(COIL_V0 + (COIL_V1 - COIL_V0) * piece / tile);
            coilFace(vb, pose, light, 0.0F, 0.0F, -1.0F, u0, u1, v0, v1,
                COIL_X1, top, COIL_Z0, COIL_X1, bottom, COIL_Z0, COIL_X0, bottom, COIL_Z0, COIL_X0, top, COIL_Z0);
            coilFace(vb, pose, light, 0.0F, 0.0F, 1.0F, u0, u1, v0, v1,
                COIL_X0, top, COIL_Z1, COIL_X0, bottom, COIL_Z1, COIL_X1, bottom, COIL_Z1, COIL_X1, top, COIL_Z1);
            coilFace(vb, pose, light, 1.0F, 0.0F, 0.0F, u0, u1, v0, v1,
                COIL_X1, top, COIL_Z1, COIL_X1, bottom, COIL_Z1, COIL_X1, bottom, COIL_Z0, COIL_X1, top, COIL_Z0);
            coilFace(vb, pose, light, -1.0F, 0.0F, 0.0F, u0, u1, v0, v1,
                COIL_X0, top, COIL_Z0, COIL_X0, bottom, COIL_Z0, COIL_X0, bottom, COIL_Z1, COIL_X0, top, COIL_Z1);
        }
    }

    private static void coilFace(VertexConsumer vb, PoseStack.Pose pose, int light, float nx, float ny, float nz,
                                 float u0, float u1, float v0, float v1,
                                 float x0, float y0, float z0, float x1, float y1, float z1,
                                 float x2, float y2, float z2, float x3, float y3, float z3) {
        Vector3f facing = pose.normal().transform(new Vector3f(nx, ny, nz));
        float shade = Math.min(1.0F, facing.x * facing.x * 0.6F + facing.y * facing.y * (3.0F + facing.y) / 4.0F + facing.z * facing.z * 0.8F);
        vb.addVertex(pose, x0, y0, z0).setColor(shade, shade, shade, 1.0F).setUv(u0, v0).setLight(light).setNormal(pose, nx, ny, nz);
        vb.addVertex(pose, x1, y1, z1).setColor(shade, shade, shade, 1.0F).setUv(u0, v1).setLight(light).setNormal(pose, nx, ny, nz);
        vb.addVertex(pose, x2, y2, z2).setColor(shade, shade, shade, 1.0F).setUv(u1, v1).setLight(light).setNormal(pose, nx, ny, nz);
        vb.addVertex(pose, x3, y3, z3).setColor(shade, shade, shade, 1.0F).setUv(u1, v0).setLight(light).setNormal(pose, nx, ny, nz);
    }

    public static AABB wheelBox(BlockEntity be) {
        if (!(be instanceof WheelMountBlockEntity mount) || !(be instanceof BntWheelMountAccess access)) {
            return new AABB(be.getBlockPos());
        }
        Direction facing = be.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        TireLike tire = mount.getHeldItem().get(OffroadDataComponents.TIRE);
        float scale = tire == null ? 1.0F : BntWheelMounts.scale(be);
        double drawn = tire == null ? OUTLINE_NO_TIRE : tire.radius() * scale;
        double radius = drawn + OUTLINE_MARGIN;
        double halfWidth = OUTLINE_HALF_WIDTH * scale * (tire == null ? 1.0F : tireScale(mount.getHeldItem(), tire)) + OUTLINE_MARGIN;
        boolean centered = BntNarrowRoads.centered(be.getBlockState());
        double reach = centered ? 0.0 : BntNarrowRoads.owns(be.getBlockState()) ? NARROW_REACH : -(MOUNT_Z + WHEEL_Z);
        double drop = mount.getLerpedExtension(1.0F) + (centered && tire != null ? drawn / 2.0 : 0.0);
        Vec3 centre = Vec3.atCenterOf(be.getBlockPos())
            .add(Vec3.atLowerCornerOf(facing.getNormal()).scale(reach))
            .add(0.0, -drop, 0.0)
            .add(BntWheelMounts.plotOffset(be.getBlockState(), access));
        Direction.Axis axle = centered ? facing.getClockWise().getAxis() : facing.getAxis();
        double x = axle == Direction.Axis.X ? halfWidth : radius;
        double z = axle == Direction.Axis.Z ? halfWidth : radius;
        return new AABB(centre.x - x, centre.y - radius, centre.z - z, centre.x + x, centre.y + radius, centre.z + z);
    }

    private static float tireScale(ItemStack stack, TireLike tire) {
        DataComponentType<?> scalable = BuiltInRegistries.DATA_COMPONENT_TYPE.get(SCALABLE_WHEELS_SCALE);
        if (scalable != null && stack.get(scalable) instanceof Float scale) {
            return scale;
        }
        TireLike stock = stack.getPrototype().get(OffroadDataComponents.TIRE);
        return stock == null || stock.radius() <= 0.0F || !stock.model().equals(tire.model()) ? 1.0F : tire.radius() / stock.radius();
    }

    private static void renderTire(WheelMountBlockEntity be, BlockState state, PoseStack ms, MultiBufferSource buffer, VertexConsumer vb,
                                   int light, int overlay) {
        ItemStack stack = be.getHeldItem();
        TireLike tire = stack.get(OffroadDataComponents.TIRE);
        if (tire == null) {
            return;
        }
        float size = BntWheelMounts.scale(be);
        float scale = tireScale(stack, tire);
        ms.scale(size, size, size);
        Vec3 rotation = tire.rotation();
        ms.mulPose(Axis.XP.rotation((float)Math.toRadians(rotation.x)));
        ms.mulPose(Axis.YP.rotation((float)Math.toRadians(rotation.y)));
        ms.mulPose(Axis.ZP.rotation((float)Math.toRadians(rotation.z)));
        ms.translate(tire.offset().x, tire.offset().y, tire.offset().z);
        ms.scale(scale, scale, scale);
        if (tire.model().isPresent()) {
            ResourceLocation model = tire.model().get();
            SuperByteBuffer wheel = CachedBuffers.partial(PartialModel.of(model), state);
            wheel.light(light).translate(-0.5F, 0.0F, -0.5F).renderInto(ms, vb);
        } else {
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, light, overlay, ms, buffer, be.getLevel(), 0);
        }
    }
}
