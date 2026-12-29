package dev.qwxon.bitsntracks.content;

import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviour;
import com.kipti.bnb.content.kinetics.cogwheel_chain.types.CogwheelChainType;
import com.simibubi.create.api.contraption.transformable.TransformableBlockEntity;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import com.simibubi.create.content.schematics.requirement.ItemRequirement.ItemUseType;
import com.simibubi.create.foundation.sound.SoundScapes;
import com.simibubi.create.foundation.sound.SoundScapes.AmbienceGroup;
import dev.qwxon.bitsntracks.access.KineticBlockEntityPhysicsAccess;
import dev.qwxon.bitsntracks.client.BntBrakeSmoke;
import dev.qwxon.bitsntracks.client.BntOverspeedEffects;
import dev.qwxon.bitsntracks.client.BntRolling;
import dev.qwxon.bitsntracks.client.BntWheelEffects;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltLinks;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltRefit;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltTension;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainEngagement;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntTrackPlane;
import dev.qwxon.bitsntracks.content.suspension.BntSuspension;
import dev.qwxon.bitsntracks.index.BitsNTracksItems;
import dev.qwxon.bitsntracks.physics.BntBrakes;
import dev.qwxon.bitsntracks.physics.BntTransmission;
import dev.qwxon.bitsntracks.physics.BntCogwheelCollision;
import dev.qwxon.bitsntracks.physics.BntExtraMass;
import dev.qwxon.bitsntracks.physics.BntOffsetCollider;
import dev.qwxon.bitsntracks.physics.BntPhysicsEvents;
import dev.qwxon.bitsntracks.physics.BntPhysicsRegistry;
import dev.qwxon.bitsntracks.physics.BntTuning;
import dev.qwxon.bitsntracks.physics.CogwheelSizeHelper;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.force.ForceTotal;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.Map;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

public class BntFlangedCogwheelBlockEntity extends SimpleKineticBlockEntity implements KineticBlockEntityPhysicsAccess, TransformableBlockEntity {
    private static final float RPM_PER_RADIAN_TICK = 190.9859F;
    private static final int DETACH_CHECK_TICKS = 20;
    private static final float AIR_SPIN_KEPT = 0.96F;
    private static final float AIR_SPIN_STOP = 0.5F;
    private static final double WEIGHT_STRESS_STEP = 0.05;
    private static final double WEIGHT_STRESS_SHARE = 0.02;

    private float physicalSpeed;
    private float alignmentOffsetX;
    private float alignmentOffsetY;
    private float alignmentOffsetZ;
    private boolean hiddenByLever;
    private int trackRouteSide = -1;
    private float beltTension = BntBeltTension.DEFAULT;
    private int beltLinks = BntBeltLinks.UNSET;
    private double beltFit;
    private int grousers;
    private int paint = BntPaint.NONE;
    private int trackPaint = BntPaint.NONE;
    private Item tire = Items.AIR;
    private Item tireTypeOf = Items.AIR;
    private CogwheelChainType tireType;
    private boolean trackStraight;
    private boolean trackFitIgnored;
    private boolean trackRolls;
    private float pivotOffsetX;
    private float pivotOffsetY;
    private float pivotOffsetZ;
    private long drawnDropTick = Long.MIN_VALUE;
    private double drawnDrop;
    private double lastDrawnDrop;
    private long trackLiftTick = Long.MIN_VALUE;
    private double trackLift;
    private long beltHoldTick = Long.MIN_VALUE;
    private double beltHold;
    private final int[] tuning = BntTuning.defaults();
    private double extension;
    private double lastExtension;
    private Object heldTerrain;
    private long groundDropTick = Long.MIN_VALUE;
    private double groundDrop;
    private long rawDropTick = Long.MIN_VALUE;
    private double rawDrop;
    private long armTick = Long.MIN_VALUE;
    private BntSuspension.Arm cachedArm;
    private Object terrainCast;
    private boolean liftedUp;
    private double maxAirExtension;
    private double springImpulse;
    private int suspensionSide;
    private int suspensionFacing;
    private Direction suspensionUp = Direction.UP;
    private final ForceTotal forceTotal = new ForceTotal();
    private boolean queuedForForceApplication;
    private boolean awaitingSupport;
    private boolean awaitingTrack;
    private int brakeSignal;
    private volatile int programBrake;
    private Object programOwner;
    private float rollRpm;
    private int transmissionSignal;
    private int transmissionInputs;
    private long transmissionRepaired = Long.MIN_VALUE;
    private boolean speedChanged;
    private final BntSpin spin = new BntSpin();
    private double weightStress;
    private double weightStressTarget;
    private long weightStressAimed;
    private boolean chargedAsVehicle;

    public BntFlangedCogwheelBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.extension = this.restExtension(state);
        this.lastExtension = this.extension;
    }

    private double restExtension(BlockState state) {
        return CogwheelSizeHelper.getSuspensionRest(state.getBlock(), this);
    }

    @Override
    public void tick() {
        Level level = this.getLevel();
        if (level != null && level.isClientSide) {
            this.clientTick();
        }
        super.tick();
        if (level != null && !level.isClientSide) {
            this.serverTick(level);
        }
    }

    private void clientTick() {
        BntOverspeedEffects.tick(this);
        float target = 0.0F;
        SubLevel subLevel = Sable.HELPER.getContainingClient(this) instanceof SubLevel containing ? containing : null;
        if (this.bnt$isPhysicsEnabled() && subLevel != null) {
            BntPhysicsEvents.updateClientRollingSpeed(this, this, subLevel);
            target = BntRolling.freeRpm(this, subLevel, this.rollRpm, BntWheelEffects.tick(this, subLevel));
        }
        BntBrakeSmoke.tick(this);
        if (subLevel != null && this.getSpeed() != 0.0F) {
            target = 0.0F;
        }
        if (Float.isNaN(target)) {
            target = this.rollRpm * AIR_SPIN_KEPT;
            if (Math.abs(target) < AIR_SPIN_STOP) {
                target = 0.0F;
            }
        }
        this.rollRpm = target;
    }

    public float rollRate() {
        return this.rollRpm;
    }

    public double spinDegrees(float renderTime) {
        return this.spin.degrees(this.getSpeed(), this.rollRpm, renderTime);
    }

    public float visualSpeed() {
        return this.getSpeed() + this.rollRpm;
    }

    public int transmissionSignal() {
        return this.transmissionSignal;
    }

    public int transmissionInputs() {
        return this.transmissionInputs;
    }

    public void applyTransmission(int signal, int inputs) {
        this.transmissionSignal = signal;
        this.transmissionInputs = signal == 0 ? 0 : inputs;
        this.setChanged();
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        this.speedChanged = true;
    }

    public boolean takeSpeedChange() {
        boolean changed = this.speedChanged;
        this.speedChanged = false;
        return changed;
    }

    public long transmissionRepaired() {
        return this.transmissionRepaired;
    }

    public void transmissionRepaired(long time) {
        this.transmissionRepaired = time;
    }

    public int brakeSignal() {
        return this.brakeSignal;
    }

    public synchronized void programBrake(Object owner, int signal) {
        this.programBrake = Mth.clamp(signal, 0, BntBrakes.MAX);
        this.programOwner = this.programBrake == 0 ? null : owner;
    }

    public synchronized void releaseProgram(Object owner) {
        if (this.programOwner == owner) {
            this.programOwner = null;
            this.programBrake = 0;
        }
    }

    private void sampleBrake(Level level) {
        int signal = Math.max(BntBrakes.read(level, this.getBlockPos()), this.programBrake);
        if (signal != this.brakeSignal) {
            this.brakeSignal = signal;
            this.sendData();
        }
    }

    @Override
    public int getRotationAngleOffset(Axis axis) {
        Level level = this.getLevel();
        if (level == null || !level.isClientSide) {
            return super.getRotationAngleOffset(axis);
        }
        double turned = this.spinDegrees(AnimationTickHolder.getRenderTime(level));
        return super.getRotationAngleOffset(axis) + (int)Math.round(turned % 360.0);
    }

    private void serverTick(Level level) {
        BntExtraMass.tick(this);
        BntOffsetCollider.tick(this);
        this.settleWeightStress(level);
        this.sampleBrake(level);
        BntTransmission.tick(level, this);
        if (!this.bnt$isPhysicsEnabled()) {
            return;
        }
        BntPhysicsRegistry.add(this);
        this.lastExtension = this.extension;
        if (this.suspensionSide == 0 || (level.getGameTime() + this.getBlockPos().hashCode()) % DETACH_CHECK_TICKS != 0L) {
            return;
        }
        if (BntSuspension.stillHolds(level, this.getBlockPos(), this)) {
            this.awaitingSupport = false;
        } else if (!this.awaitingSupport) {
            Map<BlockPos, Integer> engagementBefore = BntChainEngagement.snapshot(level, this.getBlockPos());
            BntSuspension.detach(level, this.getBlockPos(), this, true);
            BntChainEngagement.refresh(level, this.getBlockPos(), engagementBefore);
            BntBeltRefit.refit(level, this.getBlockPos());
        }
    }

    public double weightStress() {
        return this.weightStress;
    }

    public boolean trackRolls() {
        return this.trackRolls;
    }

    public void setTrackRolls(boolean rolls) {
        this.trackRolls = rolls;
    }

    @Nullable
    public Item tire() {
        return this.tire == Items.AIR ? null : this.tire;
    }

    @Nullable
    public CogwheelChainType tireType() {
        if (this.tire == Items.AIR) {
            return null;
        }
        if (this.tireTypeOf != this.tire) {
            this.tireTypeOf = this.tire;
            this.tireType = CogwheelChainType.COGWHEEL_TYPE_BY_ITEM.get(this.tire);
        }
        return this.tireType;
    }

    public void setTire(@Nullable Item item) {
        this.tire = item == null ? Items.AIR : item;
        this.trackRolls = item != null;
        if (item == null) {
            this.grousers = 0;
            this.trackPaint = BntPaint.NONE;
        }
        BntTrackPlane.invalidate();
    }

    public void aimWeightStress(double target, long gameTime) {
        this.weightStressTarget = target;
        this.weightStressAimed = gameTime;
    }

    private void settleWeightStress(Level level) {
        long now = level.getGameTime();
        boolean vehicle = this.bnt$isPhysicsEnabled();
        if (!vehicle) {
            this.weightStressTarget = 0.0;
        } else if (this.weightStressTarget != 0.0 && now - this.weightStressAimed > DETACH_CHECK_TICKS
            && (now + this.getBlockPos().hashCode()) % DETACH_CHECK_TICKS == 0L
            && Sable.HELPER.getContaining(level, Vec3.atCenterOf(this.getBlockPos())) == null) {
            this.weightStressTarget = 0.0;
        }
        double target = this.weightStressTarget;
        double gap = Math.abs(target - this.weightStress);
        boolean settled = gap == 0.0 || target != 0.0 && gap < Math.max(WEIGHT_STRESS_STEP, this.weightStress * WEIGHT_STRESS_SHARE);
        if (settled && vehicle == this.chargedAsVehicle) {
            return;
        }
        if (!settled) {
            this.weightStress = target;
        }
        this.chargedAsVehicle = vehicle;
        if (this.hasNetwork()) {
            this.getOrCreateNetwork().updateStressFor(this, this.calculateStressApplied());
        }
        this.sendData();
    }

    @Override
    public float calculateStressApplied() {
        float impact = (this.bnt$isPhysicsEnabled() ? 0.0F : super.calculateStressApplied()) + (float)this.weightStress;
        this.lastStressApplied = impact;
        return impact;
    }

    public float networkCapacity() {
        return this.capacity;
    }

    public float networkStress() {
        return this.stress;
    }

    public double stressCharge() {
        return this.lastStressApplied * Math.abs(this.getTheoreticalSpeed());
    }

    public void stateChanging(BlockState state) {
        this.forgetArm();
        this.leaveSharedPiece(state);
        boolean enabled = BntFlangedCogwheelBlock.physics(state);
        if (BntFlangedCogwheelBlock.physics(this.getBlockState()) == enabled) {
            return;
        }
        if (enabled) {
            BntPhysicsRegistry.add(this);
        } else {
            BntPhysicsRegistry.remove(this);
            this.extension = this.restExtension(state);
            this.lastExtension = this.extension;
            this.liftedUp = false;
        }
    }

    private void leaveSharedPiece(BlockState state) {
        BlockState old = this.getBlockState();
        Direction toward = BntCogwheelPairing.partnerDirection(old);
        if (this.level == null || this.level.isClientSide || this.suspensionSide == 0 || Math.abs(this.suspensionSide) == BntSuspension.BOGIE
            || BntCogwheelPairing.sideOf(old) != BntWideSide.NEGATIVE || toward == BntCogwheelPairing.partnerDirection(state)) {
            return;
        }
        BlockPos twinPos = this.worldPosition.relative(toward);
        if (this.level.isLoaded(twinPos) && this.level.getBlockEntity(twinPos) instanceof KineticBlockEntityPhysicsAccess twin
            && twin.bnt$getSuspensionSide() == this.suspensionSide) {
            this.bnt$setSuspension(0, 0);
            this.bnt$setPivotOffset(0.0F, 0.0F, 0.0F);
            this.setChanged();
            this.sendData();
        }
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        BntCogwheelCollision.track(this);
        if (this.bnt$isPhysicsEnabled()) {
            BntPhysicsRegistry.add(this);
        }
    }

    @Override
    public void remove() {
        BntPhysicsRegistry.remove(this);
        BntExtraMass.release(this);
        super.remove();
    }

    @Override
    public void invalidate() {
        BntOffsetCollider.release(this);
        super.invalidate();
    }

    @Override
    protected void read(CompoundTag tag, Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        this.alignmentOffsetX = tag.getFloat("BntAlignmentOffsetX");
        this.alignmentOffsetY = tag.getFloat("BntAlignmentOffsetY");
        this.alignmentOffsetZ = tag.getFloat("BntAlignmentOffsetZ");
        this.hiddenByLever = tag.getBoolean("BntHiddenByLever");
        this.trackRouteSide = tag.contains("BntTrackRouteSide") ? tag.getInt("BntTrackRouteSide") : -1;
        this.beltTension = tag.contains("BntBeltTension") ? BntBeltTension.clamp(tag.getFloat("BntBeltTension")) : BntBeltTension.DEFAULT;
        this.beltLinks = tag.getInt("BntBeltLinks");
        this.beltFit = tag.getDouble("BntBeltFit");
        this.grousers = Math.max(0, tag.getInt("BntGrousers"));
        this.paint = tag.contains("BntPaint", Tag.TAG_INT) ? tag.getInt("BntPaint") & 0xFFFFFF : BntPaint.NONE;
        this.trackPaint = tag.contains("BntTrackPaint", Tag.TAG_INT) ? tag.getInt("BntTrackPaint") & 0xFFFFFF : BntPaint.NONE;
        ResourceLocation tireId = tag.contains("BntTire") ? ResourceLocation.tryParse(tag.getString("BntTire")) : null;
        this.tire = tireId == null ? Items.AIR : BuiltInRegistries.ITEM.get(tireId);
        this.trackStraight = tag.getBoolean("BntTrackStraight");
        this.trackFitIgnored = tag.getBoolean("BntTrackFitIgnored");
        this.trackRolls = tag.getBoolean("BntTrackRolls");
        this.weightStress = tag.getDouble("BntWeightStress");
        this.brakeSignal = tag.getInt("BntBrake");
        this.transmissionSignal = tag.getInt("BntTransmission");
        this.transmissionInputs = tag.getInt("BntTransmissionInputs");
        if (!clientPacket) {
            this.weightStressTarget = this.weightStress;
        }
        this.forgetArm();
        BntTrackPlane.invalidate();
        this.pivotOffsetX = tag.getFloat("BntPivotOffsetX");
        this.pivotOffsetY = tag.getFloat("BntPivotOffsetY");
        this.pivotOffsetZ = tag.getFloat("BntPivotOffsetZ");
        this.bnt$setSuspension(tag.getInt("BntSuspensionSide"), tag.getInt("BntSuspensionFacing"));
        this.suspensionUp = tag.contains("BntSuspensionUp", Tag.TAG_INT) && this.suspensionSide != 0
            ? Direction.from3DDataValue(tag.getInt("BntSuspensionUp"))
            : Direction.UP;
        boolean current = tag.contains("BntTuningLevels");
        CompoundTag levels = tag.getCompound(current ? "BntTuningLevels" : "BntTuning");
        for (BntTuning setting : BntTuning.values()) {
            int level = levels.getInt(setting.key());
            this.tuning[setting.ordinal()] = !levels.contains(setting.key()) ? BntTuning.DEFAULT
                : current ? BntTuning.clamp(level) : BntTuning.fromOldScale(level);
        }
        if (this.bnt$isPhysicsEnabled()) {
            this.extension = tag.contains("BntExtension", Tag.TAG_DOUBLE) ? tag.getDouble("BntExtension") : this.restExtension(this.getBlockState());
            this.lastExtension = this.extension;
        }
        if (!clientPacket && BntCogwheels.isPrinting()) {
            this.awaitingSupport = this.suspensionSide != 0;
            this.awaitingTrack = true;
        }
    }

    public boolean awaitingTrack() {
        return this.awaitingTrack;
    }

    public void trackSettled() {
        this.awaitingTrack = false;
    }

    @Override
    protected void write(CompoundTag tag, Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        this.writeSettings(tag);
        if (this.bnt$isPhysicsEnabled()) {
            tag.putDouble("BntExtension", this.extension);
        }
        if (this.weightStress != 0.0) {
            tag.putDouble("BntWeightStress", this.weightStress);
        }
        if (this.brakeSignal != 0) {
            tag.putInt("BntBrake", this.brakeSignal);
        }
        if (this.transmissionSignal != 0) {
            tag.putInt("BntTransmission", this.transmissionSignal);
            tag.putInt("BntTransmissionInputs", this.transmissionInputs);
        }
    }

    @Override
    public void writeSafe(CompoundTag tag, Provider registries) {
        super.writeSafe(tag, registries);
        this.writeSettings(tag);
    }

    private void writeSettings(CompoundTag tag) {
        tag.putFloat("BntAlignmentOffsetX", this.alignmentOffsetX);
        tag.putFloat("BntAlignmentOffsetY", this.alignmentOffsetY);
        tag.putFloat("BntAlignmentOffsetZ", this.alignmentOffsetZ);
        tag.putBoolean("BntHiddenByLever", this.hiddenByLever);
        tag.putInt("BntTrackRouteSide", this.trackRouteSide);
        tag.putFloat("BntBeltTension", this.beltTension);
        tag.putInt("BntBeltLinks", this.beltLinks);
        tag.putDouble("BntBeltFit", this.beltFit);
        if (this.grousers > 0) {
            tag.putInt("BntGrousers", this.grousers);
        }
        if (this.paint != BntPaint.NONE) {
            tag.putInt("BntPaint", this.paint);
        }
        if (this.trackPaint != BntPaint.NONE) {
            tag.putInt("BntTrackPaint", this.trackPaint);
        }
        if (this.tire != Items.AIR) {
            tag.putString("BntTire", BuiltInRegistries.ITEM.getKey(this.tire).toString());
        }
        if (this.trackStraight) {
            tag.putBoolean("BntTrackStraight", true);
        }
        if (this.trackFitIgnored) {
            tag.putBoolean("BntTrackFitIgnored", true);
        }
        if (this.trackRolls) {
            tag.putBoolean("BntTrackRolls", true);
        }
        if (this.pivotOffsetX != 0.0F || this.pivotOffsetY != 0.0F || this.pivotOffsetZ != 0.0F) {
            tag.putFloat("BntPivotOffsetX", this.pivotOffsetX);
            tag.putFloat("BntPivotOffsetY", this.pivotOffsetY);
            tag.putFloat("BntPivotOffsetZ", this.pivotOffsetZ);
        }
        if (this.suspensionSide != 0) {
            tag.putInt("BntSuspensionSide", this.suspensionSide);
            tag.putInt("BntSuspensionFacing", this.suspensionFacing);
            if (this.suspensionUp != Direction.UP) {
                tag.putInt("BntSuspensionUp", this.suspensionUp.get3DDataValue());
            }
        }
        CompoundTag levels = new CompoundTag();
        for (BntTuning setting : BntTuning.values()) {
            if (this.tuning[setting.ordinal()] != BntTuning.DEFAULT) {
                levels.putInt(setting.key(), this.tuning[setting.ordinal()]);
            }
        }
        if (!levels.isEmpty()) {
            tag.put("BntTuningLevels", levels);
        }
    }

    @Override
    public void transform(BlockEntity be, StructureTransform transform) {
        BntCogwheelTransform.apply(this, transform);
        int inputs = 0;
        for (Direction face : Direction.values()) {
            int both = 1 | 1 << BntTransmission.HELD_SHIFT;
            int turned = transform.rotateFacing(transform.mirrorFacing(face)).ordinal();
            inputs |= (this.transmissionInputs >> face.ordinal() & both) << turned;
        }
        this.transmissionInputs = inputs;
    }

    @Override
    public ItemRequirement getRequiredItems(BlockState state) {
        ItemRequirement requirement = super.getRequiredItems(state);
        boolean wrapped = this.tire != Items.AIR;
        if (wrapped) {
            requirement = requirement.union(new ItemRequirement(ItemUseType.CONSUME, this.tire));
        }
        if (this.grousers > 0 && (wrapped || this.getBehaviour(CogwheelChainBehaviour.TYPE) instanceof CogwheelChainBehaviour chain && chain.isController())) {
            requirement = requirement.union(new ItemRequirement(ItemUseType.CONSUME, new ItemStack(BitsNTracksItems.GROUSER.get(), this.grousers)));
        }
        return BntFlangedCogwheelBlock.physics(state) && this.suspensionSide != 0
            && (Math.abs(this.suspensionSide) == BntSuspension.BOGIE || BntCogwheelPairing.sideOf(state) != BntWideSide.NEGATIVE)
            ? requirement.union(new ItemRequirement(ItemUseType.CONSUME, BitsNTracksItems.SUSPENSION_PIECE.get()))
            : requirement;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void tickAudio() {
        float rolling = this.bnt$isPhysicsEnabled() ? Math.abs(this.physicalSpeed * RPM_PER_RADIAN_TICK) : 0.0F;
        float speed = Math.max(Math.max(Math.abs(this.getSpeed()), Math.abs(this.getTheoreticalSpeed())), rolling);
        if (speed == 0.0F) {
            return;
        }
        float pitch = Mth.clamp(speed / 256.0F + 0.45F, 0.85F, 1.0F);
        if (this.isNoisy()) {
            SoundScapes.play(AmbienceGroup.KINETIC, this.getBlockPos(), pitch);
        }
        SoundScapes.play(AmbienceGroup.COG, this.getBlockPos(), pitch);
    }

    @Override
    public boolean bnt$isPhysicsEnabled() {
        return BntFlangedCogwheelBlock.physics(this.getBlockState());
    }

    @Override
    public double bnt$getExtension() {
        return this.extension;
    }

    @Override
    public void bnt$setExtension(double extension) {
        this.extension = extension;
    }

    @Override
    public double bnt$getLerpedExtension(float partialTick) {
        return Mth.lerp(partialTick, this.lastExtension, this.extension);
    }

    @Override
    public Object bnt$getHeldTerrain() {
        return this.heldTerrain;
    }

    @Override
    public void bnt$setHeldTerrain(Object held) {
        this.heldTerrain = held;
    }

    @Override
    public long bnt$getGroundDropTick() {
        return this.groundDropTick;
    }

    @Override
    public double bnt$getGroundDrop() {
        return this.groundDrop;
    }

    @Override
    public void bnt$setGroundDrop(long gameTime, double drop) {
        this.groundDropTick = gameTime;
        this.groundDrop = drop;
    }

    @Override
    public long bnt$getRawDropTick() {
        return this.rawDropTick;
    }

    @Override
    public double bnt$getRawDrop() {
        return this.rawDrop;
    }

    @Override
    public void bnt$setRawDrop(long gameTime, double drop) {
        this.rawDropTick = gameTime;
        this.rawDrop = drop;
    }

    @Override
    public Object bnt$getTerrainCast() {
        return this.terrainCast;
    }

    @Override
    public void bnt$setTerrainCast(Object cast) {
        this.terrainCast = cast;
    }

    @Override
    public boolean bnt$isLiftedUp() {
        return this.liftedUp;
    }

    @Override
    public void bnt$setLiftedUp(boolean liftedUp) {
        this.liftedUp = liftedUp;
    }

    @Override
    public double bnt$getMaxAirExtension() {
        return this.maxAirExtension;
    }

    @Override
    public void bnt$setMaxAirExtension(double maxAirExtension) {
        this.maxAirExtension = maxAirExtension;
    }

    @Override
    public double bnt$getSpringImpulse() {
        return this.springImpulse;
    }

    @Override
    public void bnt$setSpringImpulse(double springImpulse) {
        this.springImpulse = springImpulse;
    }

    @Override
    public int bnt$getSuspensionSide() {
        return this.suspensionSide;
    }

    @Override
    public int bnt$getSuspensionFacing() {
        return this.suspensionFacing;
    }

    @Override
    public void bnt$setSuspension(int side, int facing) {
        boolean attached = side != 0 && facing != 0;
        this.suspensionSide = attached ? Mth.clamp(side, -BntSuspension.WIDE_BOGIE, BntSuspension.WIDE_BOGIE) : 0;
        this.suspensionFacing = attached ? Integer.signum(facing) : 0;
        if (!attached) {
            this.suspensionUp = Direction.UP;
        }
        this.springImpulse = 0.0;
        this.forgetArm();
    }

    @Override
    public Direction bnt$getSuspensionUp() {
        return this.suspensionUp;
    }

    @Override
    public void bnt$setSuspensionUp(Direction up) {
        this.suspensionUp = up == null ? Direction.UP : up;
        this.springImpulse = 0.0;
        this.forgetArm();
    }

    public BntSuspension.Arm cachedArm(long tick) {
        return this.armTick == tick ? this.cachedArm : null;
    }

    public void cacheArm(long tick, BntSuspension.Arm arm) {
        this.armTick = tick;
        this.cachedArm = arm;
    }

    private void forgetArm() {
        this.armTick = Long.MIN_VALUE;
        this.cachedArm = null;
    }

    @Override
    public ForceTotal bnt$getForceTotal() {
        return this.forceTotal;
    }

    @Override
    public void bnt$markQueuedForForceApplication() {
        this.queuedForForceApplication = true;
    }

    @Override
    public boolean bnt$consumeQueuedForForceApplication() {
        boolean queued = this.queuedForForceApplication;
        this.queuedForForceApplication = false;
        return queued;
    }

    @Override
    public void bnt$setPhysicalSpeed(float speed) {
        this.physicalSpeed = speed;
    }

    @Override
    public float bnt$getAlignmentOffsetX() {
        return this.alignmentOffsetX;
    }

    @Override
    public void bnt$setAlignmentOffsetX(float x) {
        this.alignmentOffsetX = x;
        this.forgetArm();
        BntTrackPlane.invalidate();
    }

    @Override
    public float bnt$getAlignmentOffsetY() {
        return this.alignmentOffsetY;
    }

    @Override
    public void bnt$setAlignmentOffsetY(float y) {
        this.alignmentOffsetY = y;
        this.forgetArm();
        BntTrackPlane.invalidate();
    }

    @Override
    public float bnt$getAlignmentOffsetZ() {
        return this.alignmentOffsetZ;
    }

    @Override
    public void bnt$setAlignmentOffsetZ(float z) {
        this.alignmentOffsetZ = z;
        this.forgetArm();
        BntTrackPlane.invalidate();
    }

    @Override
    public boolean bnt$isHiddenByLever() {
        return this.hiddenByLever;
    }

    @Override
    public void bnt$setHiddenByLever(boolean hidden) {
        this.hiddenByLever = hidden;
    }

    @Override
    public int bnt$getTrackRouteSide() {
        return this.trackRouteSide;
    }

    @Override
    public void bnt$setTrackRouteSide(int side) {
        this.trackRouteSide = side;
    }

    @Override
    public float bnt$getBeltTension() {
        return this.beltTension;
    }

    @Override
    public void bnt$setBeltTension(float tension) {
        this.beltTension = BntBeltTension.clamp(tension);
    }

    @Override
    public int bnt$getBeltLinks() {
        return this.beltLinks;
    }

    @Override
    public void bnt$setBeltLinks(int links) {
        this.beltLinks = Math.max(BntBeltLinks.UNSET, links);
    }

    public int paint() {
        return this.paint;
    }

    public void setPaint(int paint) {
        int colour = paint == BntPaint.NONE ? BntPaint.NONE : paint & 0xFFFFFF;
        if (colour == this.paint) {
            return;
        }
        this.paint = colour;
        this.setChanged();
        this.sendData();
    }

    public int trackPaint() {
        return this.trackPaint;
    }

    public void setTrackPaint(int paint) {
        this.trackPaint = paint == BntPaint.NONE ? BntPaint.NONE : paint & 0xFFFFFF;
        this.setChanged();
        this.sendData();
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput input) {
        super.applyImplicitComponents(input);
        DyedItemColor colour = input.get(DataComponents.DYED_COLOR);
        this.paint = colour == null ? BntPaint.NONE : colour.rgb() & 0xFFFFFF;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (this.paint != BntPaint.NONE) {
            components.set(DataComponents.DYED_COLOR, new DyedItemColor(this.paint, true));
        }
    }

    @Override
    public int bnt$getGrousers() {
        return this.grousers;
    }

    @Override
    public void bnt$setGrousers(int grousers) {
        this.grousers = Math.max(0, grousers);
    }

    @Override
    public boolean bnt$isTrackStraight() {
        return this.trackStraight;
    }

    @Override
    public void bnt$setTrackStraight(boolean straight) {
        this.trackStraight = straight;
        BntTrackPlane.invalidate();
    }

    @Override
    public boolean bnt$isTrackFitIgnored() {
        return this.trackFitIgnored;
    }

    @Override
    public void bnt$setTrackFitIgnored(boolean ignored) {
        this.trackFitIgnored = ignored;
        BntTrackPlane.invalidate();
    }

    @Override
    public float bnt$getPivotOffsetX() {
        return this.pivotOffsetX;
    }

    @Override
    public float bnt$getPivotOffsetY() {
        return this.pivotOffsetY;
    }

    @Override
    public float bnt$getPivotOffsetZ() {
        return this.pivotOffsetZ;
    }

    @Override
    public void bnt$setPivotOffset(float x, float y, float z) {
        this.pivotOffsetX = x;
        this.pivotOffsetY = y;
        this.pivotOffsetZ = z;
        this.forgetArm();
    }

    @Override
    public long bnt$getDrawnDropTick() {
        return this.drawnDropTick;
    }

    @Override
    public void bnt$advanceDrawnDrop(long gameTime, double sample, double rate) {
        boolean running = this.drawnDropTick == gameTime - 1L;
        this.lastDrawnDrop = running ? this.drawnDrop : sample;
        this.drawnDrop = running ? Mth.lerp(rate, this.drawnDrop, sample) : sample;
        this.drawnDropTick = gameTime;
    }

    @Override
    public double bnt$getDrawnDrop(float partialTick) {
        return Mth.lerp(partialTick, this.lastDrawnDrop, this.drawnDrop);
    }

    @Override
    public double bnt$getBeltFit() {
        return this.beltFit;
    }

    @Override
    public void bnt$setBeltFit(double fit) {
        this.beltFit = Math.max(0.0, fit);
    }

    @Override
    public long bnt$getTrackLiftTick() {
        return this.trackLiftTick;
    }

    @Override
    public double bnt$getTrackLift() {
        return this.trackLift;
    }

    @Override
    public void bnt$setTrackLift(long tick, double lift) {
        this.trackLiftTick = tick;
        this.trackLift = lift;
    }

    @Override
    public long bnt$getBeltHoldTick() {
        return this.beltHoldTick;
    }

    @Override
    public double bnt$getBeltHold() {
        return this.beltHold;
    }

    @Override
    public void bnt$setBeltHold(long tick, double hold) {
        this.beltHoldTick = tick;
        this.beltHold = hold;
    }

    @Override
    public int bnt$getTuning(BntTuning setting) {
        return this.tuning[setting.ordinal()];
    }

    @Override
    public void bnt$setTuning(BntTuning setting, int level) {
        this.tuning[setting.ordinal()] = BntTuning.clamp(level);
    }
}
