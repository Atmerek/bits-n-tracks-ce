package dev.qwxon.bitsntracks.client;

import com.kipti.bnb.content.kinetics.cogwheel_chain.render.ChainQuadBuilder.VertexEmitter;
import com.kipti.bnb.content.kinetics.cogwheel_chain.types.CogwheelChainType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.client.flywheel.BntFlywheel;
import dev.qwxon.bitsntracks.content.BntCogwheelPairing;
import dev.qwxon.bitsntracks.content.BntCogwheelWidth;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltFaces;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltLinks;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainTextures;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntGrousers;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntTankTread;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.types.BntCogwheelChainTypes;
import dev.qwxon.bitsntracks.physics.CogwheelSizeHelper;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class BntTireMesh {
    private static final double PX = 1.0 / 16.0;
    private static final double HALF_THICK = CogwheelSizeHelper.TRACK_HALF_THICKNESS;
    private static final double CHAIN_HALF_WIDTH = 1.5 * PX;
    private static final int SEGMENTS_PER_BLOCK = 3;
    private static final int FLOATS = 8;
    private static final Map<Key, Baked> BAKED = new ConcurrentHashMap<>();

    private BntTireMesh() {
    }

    public record Key(
        double radius, Axis axis, Vec3 seam, int quarters, ResourceLocation texture, boolean grousers, double repeat, double spacing
    ) {
    }

    public record Baked(float[] belt, float[] grousers, float reach) {
    }

    @Nullable
    public static Key key(KineticBlockEntity be) {
        if (!(be instanceof BntFlangedCogwheelBlockEntity cogwheel) || cogwheel.tire() == null) {
            return null;
        }
        BlockState state = be.getBlockState();
        CogwheelChainType type = cogwheel.tireType();
        if (type == null || !state.hasProperty(BlockStateProperties.AXIS)) {
            return null;
        }
        int quarters = BntCogwheelWidth.quarters(state);
        boolean wide = quarters > BntCogwheelWidth.SINGLE;
        boolean industrial = type == BntCogwheelChainTypes.INDUSTRIAL_BELT_CHAIN.get();
        ResourceLocation texture = industrial
            ? wide ? BntChainTextures.INDUSTRIAL_BELT_WIDE : BntChainTextures.INDUSTRIAL_BELT
            : wide ? BntChainTextures.TRACK_BELT_WIDE : BntChainTextures.TRACK_BELT;
        return new Key(CogwheelSizeHelper.getTrackRadius(state.getBlock()), state.getValue(BlockStateProperties.AXIS),
            BntCogwheelPairing.seamOffset(state), quarters, BntTrackPaintTexture.of(texture, cogwheel.trackPaint()), cogwheel.bnt$getGrousers() > 0, BntBeltLinks.repeatLength(),
            BntGrousers.spacing());
    }

    public static Baked baked(Key key) {
        return BAKED.computeIfAbsent(key, BntTireMesh::bake);
    }

    public static void onReload(ResourceManager manager) {
        BAKED.clear();
        BntFlywheel.forgetTires();
    }

    public static void render(Key key, PoseStack.Pose pose, MultiBufferSource buffer, int light) {
        Baked baked = baked(key);
        emit(baked.belt(), pose, buffer.getBuffer(BntRenderTypes.track(key.texture())), light);
        if (baked.grousers().length > 0) {
            emit(baked.grousers(), pose, buffer.getBuffer(BntRenderTypes.track(BntTankTread.grouserTexture())), light);
        }
    }

    private static void emit(float[] data, PoseStack.Pose pose, VertexConsumer consumer, int light) {
        for (int at = 0; at < data.length; at += FLOATS) {
            consumer.addVertex(pose, data[at], data[at + 1], data[at + 2])
                .setColor(1.0F, 1.0F, 1.0F, 1.0F)
                .setUv(data[at + 3], data[at + 4])
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, data[at + 5], data[at + 6], data[at + 7]);
        }
    }

    private static Baked bake(Key key) {
        Vec3 axis = Vec3.atLowerCornerOf(Direction.get(AxisDirection.POSITIVE, key.axis()).getNormal());
        Vec3 first = key.axis() == Axis.X ? new Vec3(0.0, 1.0, 0.0) : key.axis() == Axis.Y ? new Vec3(0.0, 0.0, 1.0) : new Vec3(1.0, 0.0, 0.0);
        Vec3 second = axis.cross(first);
        Vec3 centre = new Vec3(0.5, 0.5, 0.5).add(key.seam());
        double length = 2.0 * Math.PI * key.radius();
        int repeats = Math.max(1, (int)Math.round(length / Math.max(key.repeat(), 1.0E-3)));
        int segments = Math.max(1, (int)Math.ceil(length) * SEGMENTS_PER_BLOCK);
        double halfWidth = BntCogwheelWidth.trackPixels(key.quarters()) * 0.5 * PX;
        Captured belt = new Captured();
        Captured grousers = new Captured();
        BntTankTread.Target target = new BntTankTread.Target(grousers, new Matrix4f(), new Matrix3f(), 0, 0, Vec3.ZERO, null, true, null);
        int bars = key.grousers() ? Math.max(1, (int)Math.round(length / Math.max(key.spacing(), 1.0E-3))) : 0;
        for (int i = 0; i < segments; i++) {
            double from = 2.0 * Math.PI * (i + 1) / segments;
            double to = 2.0 * Math.PI * i / segments;
            float minV = (float)((double)repeats * (segments - i - 1) / segments);
            float maxV = (float)((double)repeats * (segments - i) / segments);
            BntBeltFaces.emit(belt, corners(centre, first, second, axis, key.radius(), from, from, halfWidth),
                corners(centre, first, second, axis, key.radius(), to, to, halfWidth), true, key.quarters(), minV, maxV);
            BntTankTread.emitRingGrousers(target, corners(centre, first, second, axis, key.radius(), from, from, CHAIN_HALF_WIDTH),
                corners(centre, first, second, axis, key.radius(), to, to, CHAIN_HALF_WIDTH), length * i / segments, length / segments,
                length, bars, key.quarters(), true);
        }
        return new Baked(belt.data.toFloatArray(), grousers.data.toFloatArray(), (float)(key.radius() + 4.0 * PX));
    }

    private static List<Vec3> corners(
        Vec3 centre, Vec3 first, Vec3 second, Vec3 axis, double radius, double angle, double normalAngle, double halfWidth
    ) {
        Vec3 point = centre.add(outward(first, second, angle).scale(radius));
        Vec3 up = outward(first, second, normalAngle).scale(HALF_THICK);
        Vec3 across = axis.scale(halfWidth);
        return List.of(point.add(up).add(across), point.add(up).subtract(across), point.subtract(up).subtract(across),
            point.subtract(up).add(across));
    }

    private static Vec3 outward(Vec3 first, Vec3 second, double angle) {
        return first.scale(Math.cos(angle)).add(second.scale(Math.sin(angle)));
    }

    private static final class Captured implements VertexConsumer, VertexEmitter {
        private final FloatArrayList data = new FloatArrayList();

        @Override
        public void emit(float x, float y, float z, float u, float v, float nx, float ny, float nz) {
            this.data.add(x);
            this.data.add(y);
            this.data.add(z);
            this.data.add(u);
            this.data.add(v);
            this.data.add(nx);
            this.data.add(ny);
            this.data.add(nz);
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.emit(x, y, z, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            int at = this.data.size() - FLOATS;
            this.data.set(at + 3, u);
            this.data.set(at + 4, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            int at = this.data.size() - FLOATS;
            this.data.set(at + 5, x);
            this.data.set(at + 6, y);
            this.data.set(at + 7, z);
            return this;
        }
    }
}
