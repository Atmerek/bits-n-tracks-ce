package dev.qwxon.bitsntracks.client.flywheel;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import com.simibubi.create.content.kinetics.base.KineticEffectHandler;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import com.simibubi.create.foundation.render.AllInstanceTypes;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.material.Material;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.FlatLit;
import dev.engine_room.flywheel.lib.model.ModelUtil;
import dev.engine_room.flywheel.lib.model.baked.BakedModelBuilder;
import dev.engine_room.flywheel.lib.model.baked.SinglePosVirtualBlockGetter;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import dev.qwxon.bitsntracks.access.KineticBlockEntityPhysicsAccess;
import dev.qwxon.bitsntracks.client.BntClientConfig;
import dev.qwxon.bitsntracks.client.BntPaintableModel;
import dev.qwxon.bitsntracks.client.BntSqueezedModel;
import dev.qwxon.bitsntracks.client.BntTireMesh;
import dev.qwxon.bitsntracks.content.BntCogwheelShafts;
import dev.qwxon.bitsntracks.content.BntCogwheelWidth;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlock;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelRenderer;
import dev.qwxon.bitsntracks.content.BntPaint;
import dev.qwxon.bitsntracks.content.BntShaftEnds;
import dev.qwxon.bitsntracks.content.BntSpin;
import dev.qwxon.bitsntracks.content.BntVisualized;
import dev.qwxon.bitsntracks.content.BntCogwheels;
import dev.qwxon.bitsntracks.content.suspension.BntSuspension;
import dev.qwxon.bitsntracks.mixin.accessor.KineticBlockEntityEffectsAccessor;
import dev.qwxon.bitsntracks.mixin.accessor.KineticEffectHandlerAccessor;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class BntCogwheelVisual extends KineticBlockEntityVisual<KineticBlockEntity> {
    private static final double SWITCH_MARGIN = 1.0;
    private static final AABB PIECE_BOUNDS = new AABB(-1.0, -1.0, -1.0, 2.0, 2.0, 2.0);
    private static final RendererReloadCache<CogModel, Model> MODELS = new RendererReloadCache<>(BntCogwheelVisual::bake);
    private static final RotatingInstance[] NONE = new RotatingInstance[0];

    private final BntTrackVisual track;
    private final BntPieceVisual pieces;
    private boolean hidden;
    @Nullable
    private BlockState seenState;
    private int trim;
    private BntShaftEnds shafts = BntShaftEnds.BOTH;
    @Nullable
    private RotatingInstance cog;
    @Nullable
    private RotatingInstance coat;
    private int paint = BntPaint.NONE;
    @Nullable
    private BlockState modelState;
    private RotatingInstance[] tire = NONE;
    @Nullable
    private BntTireMesh.Key tireKey;
    @Nullable
    private BntTireMesh.Key tireSeen;
    private volatile boolean dirty = true;
    private volatile boolean relight = true;
    private boolean deleted;
    private boolean drawing;
    private boolean resting;
    private double shiftX = Double.NaN;
    private float rollShown = Float.NaN;
    private final BntSpin spin = new BntSpin();
    private double shiftY;
    private double shiftZ;
    private long stressTick = Long.MIN_VALUE;
    private boolean tinted;
    private int packedLight;

    public BntCogwheelVisual(VisualizationContext context, KineticBlockEntity blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        this.track = new BntTrackVisual(context, blockEntity, getVisualPosition());
        this.pieces = new BntPieceVisual(context, blockEntity, getVisualPosition());
        this.hidden = BntFlangedCogwheelBlock.physics(blockEntity.getBlockState());
        BntFlywheel.add(this);
    }

    @Override
    public void update(float partialTick) {
        dirty = true;
        track.invalidate();
    }

    @Override
    public void updateLight(float partialTick) {
        relight = true;
        track.invalidate();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        RotatingInstance instance = cog;
        if (instance != null) {
            consumer.accept(instance);
        }
        RotatingInstance painted = coat;
        if (painted != null) {
            consumer.accept(painted);
        }
    }

    @Override
    protected synchronized void _delete() {
        deleted = true;
        BntFlywheel.remove(this);
        BntVisualized.mark(blockEntity, false);
        clearCog();
        track.delete();
        pieces.delete();
    }

    synchronized void fail() {
        deleted = true;
        BntVisualized.mark(blockEntity, false);
        clearCog();
        track.delete();
        pieces.delete();
    }

    synchronized void frame(float partialTick) {
        if (deleted) {
            return;
        }
        if (!BntClientConfig.isFlywheelRenderingEnabled()) {
            if (drawing) {
                drawing = false;
                BntVisualized.mark(blockEntity, false);
                clearCog();
                track.delete();
                pieces.delete();
                dirty = true;
            }
            return;
        }

        boolean far = far();
        if (far != resting) {
            resting = far;
            dirty = true;
        }
        BlockState state = blockEntity.getBlockState();
        if (state != seenState) {
            seenState = state;
            boolean physics = BntFlangedCogwheelBlock.physics(state);
            if (physics != hidden) {
                hidden = physics;
                dirty = true;
            }
            int trim = BntCogwheelWidth.trim(state);
            if (trim != this.trim) {
                this.trim = trim;
                dirty = true;
            }
            BntShaftEnds shafts = BntCogwheelShafts.ends(state);
            if (shafts != this.shafts) {
                this.shafts = shafts;
                dirty = true;
            }
        }
        BntTireMesh.Key tireNow = BntTireMesh.key(blockEntity);
        if (!Objects.equals(tireNow, tireSeen)) {
            tireSeen = tireNow;
            dirty = true;
        }
        BntCogwheels.drawResting(resting);
        try {
            boolean fresh = dirty || relight;
            if (dirty) {
                dirty = false;
                refresh();
            }
            if (relight) {
                ClientSubLevel vehicle = BntFlywheel.vehicle(blockEntity);
                packedLight = vehicle == null ? computePackedLight() : vehicle.scaleLightColor(computePackedLight());
            }
            boolean inView = hidden && !resting && BntFlywheel.visible(blockEntity, PIECE_BOUNDS);
            if (cog != null) {
                drawCog(partialTick, inView);
            }
            relight = false;
            if (hidden && !leverHidden() && BntSuspension.hasPiece(blockEntity)) {
                if (fresh || !pieces.showing() || inView) {
                    pieces.frame(partialTick, packedLight, fresh);
                }
            } else {
                pieces.hide();
            }
            track.frame(partialTick, resting);
        } finally {
            BntCogwheels.drawResting(false);
        }
        if (!drawing) {
            drawing = true;
            BntVisualized.mark(blockEntity, true);
        }
    }

    private void refresh() {
        BlockState state = modelState();
        int wantedPaint = blockEntity instanceof BntFlangedCogwheelBlockEntity cogwheel ? cogwheel.paint() : BntPaint.NONE;
        if (state != modelState || cog == null && state != null || wantedPaint != paint) {
            clearCog();
            modelState = state;
            paint = wantedPaint;
            if (state != null) {
                boolean cutout = cutout(state);
                int trim = BntCogwheelWidth.trim(blockEntity.getBlockState());
                BntShaftEnds ends = BntCogwheelShafts.ends(blockEntity.getBlockState());
                boolean painted = paint != BntPaint.NONE;
                CogModel key = new CogModel(state, cutout, trim, ends, painted ? Part.BODY : Part.WHOLE);
                cog = instancerProvider().instancer(AllInstanceTypes.ROTATING, MODELS.get(key)).createInstance();
                if (painted) {
                    CogModel coatKey = new CogModel(state, cutout, trim, ends, Part.COAT);
                    coat = instancerProvider().instancer(AllInstanceTypes.ROTATING, MODELS.get(coatKey)).createInstance();
                }
                relight = true;
            }
        }
        BntTireMesh.Key wanted = cog == null ? null : tireSeen;
        if (!Objects.equals(wanted, tireKey)) {
            clearTire();
            tireKey = wanted;
            if (wanted != null) {
                boolean grousers = wanted.grousers() && BntTireMesh.baked(wanted).grousers().length > 0;
                tire = new RotatingInstance[grousers ? 2 : 1];
                tire[0] = instancerProvider().instancer(AllInstanceTypes.ROTATING, BntSpanModels.tire(wanted, false)).createInstance();
                if (grousers) {
                    tire[1] = instancerProvider().instancer(AllInstanceTypes.ROTATING, BntSpanModels.tire(wanted, true)).createInstance();
                }
                relight = true;
            }
        }
        shiftX = Double.NaN;
        rollShown = Float.NaN;
        if (cog != null) {
            cog.setup(blockEntity).setChanged();
        }
        if (coat != null) {
            coat.setup(blockEntity);
            paintCoat();
        }
        for (RotatingInstance ring : tire) {
            ring.setup(blockEntity).setChanged();
        }
    }

    private void paintCoat() {
        RotatingInstance body = cog;
        RotatingInstance painted = coat;
        if (body == null || painted == null) {
            return;
        }
        painted.color(
            (body.red & 0xFF) * (paint >> 16 & 0xFF) / 255,
            (body.green & 0xFF) * (paint >> 8 & 0xFF) / 255,
            (body.blue & 0xFF) * (paint & 0xFF) / 255);
        painted.setChanged();
    }

    private void drawCog(float partialTick, boolean inView) {
        RotatingInstance instance = cog;
        boolean changed = false;
        if (inView || Double.isNaN(shiftX)) {
            Vec3 shift = BntCogwheels.getModelTranslation(blockEntity, partialTick);
            if (shift.x != shiftX || shift.y != shiftY || shift.z != shiftZ) {
                shiftX = shift.x;
                shiftY = shift.y;
                shiftZ = shift.z;
                instance.setPosition(getVisualPosition()).nudge((float)shiftX, (float)shiftY, (float)shiftZ);
                if (coat != null) {
                    coat.setPosition(getVisualPosition()).nudge((float)shiftX, (float)shiftY, (float)shiftZ);
                }
                for (RotatingInstance ring : tire) {
                    ring.setPosition(getVisualPosition()).nudge((float)shiftX, (float)shiftY, (float)shiftZ);
                }
                changed = true;
            }
        }
        if (relight) {
            relight(new FlatLit[]{instance});
            packedLight = instance.light;
            if (coat != null) {
                coat.light(packedLight);
            }
            for (RotatingInstance ring : tire) {
                ring.light(packedLight);
            }
            changed = true;
        }
        if (blockEntity instanceof BntFlangedCogwheelBlockEntity cogwheel) {
            float speed = instance.rotationalSpeed / RotatingInstance.SPEED_MULTIPLIER;
            double turned = spin.degrees(speed, cogwheel.rollRate(), BntFlywheel.ticks() + (double)partialTick);
            float roll = (float)(turned % 360.0);
            if (roll != rollShown && (inView || !hidden && !resting || Float.isNaN(rollShown))) {
                rollShown = roll;
                BlockState state = blockEntity.getBlockState();
                float offset = rotationOffset(state, rotationAxis(state), blockEntity.getBlockPos()) + roll;
                instance.setRotationOffset(offset);
                if (coat != null) {
                    coat.setRotationOffset(offset);
                }
                for (RotatingInstance ring : tire) {
                    ring.setRotationOffset(offset);
                }
                changed = true;
            }
        }
        if (changed) {
            instance.setChanged();
            if (coat != null) {
                coat.setChanged();
            }
            for (RotatingInstance ring : tire) {
                ring.setChanged();
            }
        }

        long tick = level.getGameTime();
        if (tick != stressTick) {
            stressTick = tick;
            boolean tint = overstressEffect() != 0.0F;
            if (tint || tinted) {
                tinted = tint;
                applyOverstressEffect(blockEntity, new RotatingInstance[]{instance});
                paintCoat();
            }
        }
    }

    private float overstressEffect() {
        KineticEffectHandler effects = ((KineticBlockEntityEffectsAccessor)blockEntity).bnt$getEffects();
        return effects == null ? 0.0F : ((KineticEffectHandlerAccessor)effects).bnt$getOverStressedEffect();
    }

    private boolean far() {
        int distance = BntClientConfig.animationDistance();
        if (distance <= 0) {
            return false;
        }
        double edge = resting ? distance - SWITCH_MARGIN : distance + SWITCH_MARGIN;
        return BntFlywheel.vehicleDistanceSqr(blockEntity) > edge * edge;
    }

    private void clearCog() {
        if (cog != null) {
            cog.delete();
            cog = null;
        }
        if (coat != null) {
            coat.delete();
            coat = null;
        }
        modelState = null;
        clearTire();
    }

    private void clearTire() {
        for (RotatingInstance ring : tire) {
            ring.delete();
        }
        tire = NONE;
        tireKey = null;
    }

    private boolean leverHidden() {
        return blockEntity instanceof KineticBlockEntityPhysicsAccess access && access.bnt$isHiddenByLever();
    }

    @Nullable
    private BlockState modelState() {
        if (leverHidden()) {
            return null;
        }
        return BntFlangedCogwheelRenderer.modelState(blockEntity);
    }

    private boolean cutout(BlockState state) {
        return BntFlangedCogwheelRenderer.cutout(state);
    }

    private static Model bake(CogModel key) {
        BakedModel source = Minecraft.getInstance().getBlockRenderer().getBlockModel(key.state());
        BakedModel model = key.part() == Part.WHOLE
            ? BntSqueezedModel.of(source, key.state(), key.trim(), key.shafts())
            : BntPaintableModel.part(BntSqueezedModel.of(BntPaintableModel.painted(source), key.state(), key.trim(), key.shafts()), key.part() == Part.COAT);
        BakedModelBuilder builder = new BakedModelBuilder(model)
            .level(SinglePosVirtualBlockGetter.createFullDark().blockState(key.state()));
        return builder.materialFunc((type, shaded, ambientOcclusion) -> material(key.cutout() ? RenderType.cutout() : type, shaded, ambientOcclusion)).build();
    }

    @Nullable
    private static Material material(RenderType type, boolean shaded, boolean ambientOcclusion) {
        Material material = ModelUtil.getMaterial(type, shaded, ambientOcclusion);
        return material == null ? null : BntMaterials.ownDiscard(material);
    }

    private record CogModel(BlockState state, boolean cutout, int trim, BntShaftEnds shafts, Part part) {
    }

    private enum Part {
        WHOLE,
        BODY,
        COAT
    }
}
