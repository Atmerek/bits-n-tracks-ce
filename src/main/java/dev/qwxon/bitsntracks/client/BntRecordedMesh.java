package dev.qwxon.bitsntracks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class BntRecordedMesh implements MultiBufferSource {
    private final Map<RenderType, Batch> batches = new LinkedHashMap<>();
    private final Vector3f position = new Vector3f();
    private final Vector3f normal = new Vector3f();
    private float rate = Float.NaN;
    private boolean geometryMoves;

    public void clear() {
        for (Batch batch : batches.values()) {
            batch.count = 0;
        }
        rate = Float.NaN;
        geometryMoves = false;
    }

    public void finish() {
        batches.values().removeIf(batch -> batch.count == 0);
    }

    public void rate(float scrollV) {
        rate = scrollV;
    }

    public boolean geometryMoves() {
        return geometryMoves;
    }

    public void replay(PoseStack.Pose pose, boolean turnNormals, MultiBufferSource buffer, float scroll) {
        Matrix4f matrix = pose.pose();
        for (Map.Entry<RenderType, Batch> entry : batches.entrySet()) {
            Batch batch = entry.getValue();
            VertexConsumer consumer = buffer.getBuffer(entry.getKey());
            float[] floats = batch.floats;
            int[] ints = batch.ints;
            for (int i = 0; i < batch.count; i++) {
                int f = i * Batch.FLOATS;
                int n = i * Batch.INTS;
                matrix.transformPosition(floats[f], floats[f + 1], floats[f + 2], position);
                if (turnNormals) {
                    pose.transformNormal(floats[f + 5], floats[f + 6], floats[f + 7], normal);
                } else {
                    normal.set(floats[f + 5], floats[f + 6], floats[f + 7]);
                }
                float rate = floats[f + 8];
                float v = rate == rate ? floats[f + 4] + rate * scroll : floats[f + 4];
                consumer.addVertex(position.x, position.y, position.z, ints[n], floats[f + 3], v, ints[n + 1], ints[n + 2], normal.x, normal.y, normal.z);
            }
        }
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return batches.computeIfAbsent(type, ignored -> new Batch(this));
    }

    private static final class Batch implements VertexConsumer {
        private static final int FLOATS = 9;
        private static final int INTS = 3;

        private final BntRecordedMesh mesh;
        private float[] floats = new float[FLOATS * 256];
        private int[] ints = new int[INTS * 256];
        private int count;

        private Batch(BntRecordedMesh mesh) {
            this.mesh = mesh;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            if ((count + 1) * FLOATS > floats.length) {
                floats = Arrays.copyOf(floats, floats.length * 2);
                ints = Arrays.copyOf(ints, ints.length * 2);
            }
            int f = count * FLOATS;
            int n = count * INTS;
            floats[f] = x;
            floats[f + 1] = y;
            floats[f + 2] = z;
            floats[f + 3] = 0.0F;
            floats[f + 4] = 0.0F;
            floats[f + 5] = 0.0F;
            floats[f + 6] = 1.0F;
            floats[f + 7] = 0.0F;
            floats[f + 8] = mesh.rate;
            ints[n] = -1;
            ints[n + 1] = OverlayTexture.NO_OVERLAY;
            ints[n + 2] = 0;
            if (mesh.rate != mesh.rate) {
                mesh.geometryMoves = true;
            }
            count++;
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            ints[(count - 1) * INTS] = alpha << 24 | red << 16 | green << 8 | blue;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            int f = (count - 1) * FLOATS;
            floats[f + 3] = u;
            floats[f + 4] = v;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            ints[(count - 1) * INTS + 1] = u & 65535 | v << 16;
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            ints[(count - 1) * INTS + 2] = u & 65535 | v << 16;
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            int f = (count - 1) * FLOATS;
            floats[f + 5] = x;
            floats[f + 6] = y;
            floats[f + 7] = z;
            return this;
        }
    }
}
