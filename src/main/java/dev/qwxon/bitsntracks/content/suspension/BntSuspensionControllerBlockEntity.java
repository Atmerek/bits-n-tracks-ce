package dev.qwxon.bitsntracks.content.suspension;

import com.simibubi.create.api.contraption.transformable.TransformableBlockEntity;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.qwxon.bitsntracks.BntDebug;
import dev.qwxon.bitsntracks.access.KineticBlockEntityPhysicsAccess;
import dev.qwxon.bitsntracks.compat.BntDriveBySable;
import dev.qwxon.bitsntracks.index.BitsNTracksAdvancements;
import dev.qwxon.bitsntracks.index.BitsNTracksBlocks;
import dev.qwxon.bitsntracks.interaction.BntControllerSliderPayload;
import dev.qwxon.bitsntracks.interaction.BntReach;
import dev.simulated_team.simulated.content.blocks.behaviour.HoldTipBehaviour;
import dev.simulated_team.simulated.util.hold_interaction.BlockHoldInteraction;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainEngagement;
import dev.ryanhcode.sable.Sable;
import dev.qwxon.bitsntracks.physics.BntPhysicsRegistry;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.server.level.ServerLevel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.util.Mth;
import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class BntSuspensionControllerBlockEntity extends KineticBlockEntity implements TransformableBlockEntity {
    public static final int NEUTRAL = 8;
    public static final int MAX_SETTING = 16;
    public static final int NEUTRAL_SETTING = MAX_SETTING / 2;
    public static final int DEFAULT_HEIGHT = MAX_SETTING;
    public static final float SLIDER_TRAVEL_PX = 3.5F;
    private static final double CHASE_SPEED = 0.25;
    private static final double SLOT_HALF_WIDTH = 1.5 / 16.0;
    private static final double SLOT_BOTTOM = 3.0 / 16.0;
    private static final double SLOT_TOP = 13.0 / 16.0;
    private static final double SLOT_DEPTH = 2.5 / 16.0;
    private static final double ACTUATOR_RATE = 0.08;
    private static final double FULL_SPEED = 256.0;
    private static final double SETTLED = 1.0E-4;
    private static final int GEOMETRY_TICKS = 20;
    private static final int MOVING_SYNC_TICKS = 5;
    private static final double MIN_HALF_SPAN = 0.5;
    private static final float STRESS_PER_COG = 0.5F;
    private static final int FIGHT_HOLD_TICKS = 40;
    private static final int BELT_WAIT_TICKS = 15;
    private static final double BELT_HOLD_STEP = 1.0 / 5.0;
    private static final double BELT_RELEASE_STEP = 1.0 / 40.0;

    private static final float[] NO_PROGRAM = {Float.NaN, Float.NaN, Float.NaN};

    private volatile float[] program = NO_PROGRAM;
    private float[] syncedProgram = NO_PROGRAM;
    private final Object[] programOwners = new Object[Channel.COUNT];
    private final int[] signals = new int[Channel.COUNT];
    private final boolean[] wired = new boolean[Channel.COUNT];
    private final int[] settings = new int[] {DEFAULT_HEIGHT, NEUTRAL_SETTING, NEUTRAL_SETTING};
    private final double[] actuators = new double[Channel.COUNT];
    private final LerpedFloat[] shownValue = new LerpedFloat[Channel.COUNT];
    private final LerpedFloat[] shownSignal = new LerpedFloat[Channel.COUNT];
    private final List<BlockPos> controlled = new ArrayList<>();
    private final List<BlockPos> snapshotAt = new ArrayList<>();
    private final List<Map<BlockPos, Integer>> snapshots = new ArrayList<>();
    private double centreX;
    private double centreZ;
    private double halfLength = MIN_HALF_SPAN;
    private double halfWidth = MIN_HALF_SPAN;
    private int geometryAge;
    private int movingTicks;
    private boolean moving;
    private boolean steered;
    private boolean steering;
    private double engaged;
    private double beltFollow = 1.0;
    private int stillTicks;
    private int fightHold;
    private float chargedImpact;
    @Nullable
    public Channel hoveredSlot;

    public BntSuspensionControllerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        for (int i = 0; i < Channel.COUNT; i++) {
            this.actuators[i] = this.value(Channel.values()[i]);
            this.shownValue[i] = LerpedFloat.linear().startWithValue(this.actuators[i]);
            this.shownSignal[i] = LerpedFloat.linear().startWithValue(0.0);
        }
    }

    public enum Channel {
        HEIGHT(0),
        PITCH(-3),
        ROLL(3);

        public static final int COUNT = values().length;

        public final int sliderOffset;

        Channel(int sliderOffset) {
            this.sliderOffset = sliderOffset;
        }

        public Direction side(Direction facing) {
            return switch (this) {
                case HEIGHT -> facing.getOpposite();
                case PITCH -> facing.getCounterClockWise();
                case ROLL -> facing.getClockWise();
            };
        }

        public Component label() {
            return Component.translatable("bits_n_tracks.suspension_controller." + this.name().toLowerCase(Locale.ROOT));
        }

        @Nullable
        public static Channel at(Direction facing, Direction side) {
            for (Channel channel : values()) {
                if (channel.side(facing) == side) {
                    return channel;
                }
            }
            return null;
        }
    }

    public static float value(int signal) {
        return signal >= NEUTRAL ? (signal - NEUTRAL) / 7.0F : (signal - NEUTRAL) / (float)NEUTRAL;
    }

    public static String formatOffset(int setting) {
        int offset = setting - NEUTRAL_SETTING;
        return offset > 0 ? "+" + offset : Integer.toString(offset);
    }

    public int signal(Channel channel) {
        return this.signals[channel.ordinal()];
    }

    public boolean wired(Channel channel) {
        return this.wired[channel.ordinal()];
    }

    public int setting(Channel channel) {
        return this.settings[channel.ordinal()];
    }

    public boolean programmed(Channel channel) {
        return !Float.isNaN(this.program[channel.ordinal()]);
    }

    public boolean taken(Channel channel) {
        return this.programmed(channel) || this.wired(channel);
    }

    public synchronized void program(Object owner, Channel channel, double value) {
        float[] next = this.program.clone();
        next[channel.ordinal()] = (float)Mth.clamp(value, -1.0, 1.0);
        this.programOwners[channel.ordinal()] = owner;
        this.program = next;
    }

    public synchronized void releaseProgram(Object owner) {
        float[] next = this.program.clone();
        boolean released = false;
        boolean held = false;
        for (int i = 0; i < Channel.COUNT; i++) {
            if (this.programOwners[i] == owner) {
                this.programOwners[i] = null;
                next[i] = Float.NaN;
                released = true;
            }
            held |= !Float.isNaN(next[i]);
        }
        if (released) {
            this.program = held ? next : NO_PROGRAM;
        }
    }

    public float value(Channel channel) {
        float programmed = this.program[channel.ordinal()];
        if (!Float.isNaN(programmed)) {
            return programmed;
        }
        if (this.wired(channel)) {
            return value(this.signal(channel));
        }
        return (this.setting(channel) - NEUTRAL_SETTING) / (float)NEUTRAL_SETTING;
    }

    public float shownValue(Channel channel, float partialTicks) {
        return this.shownValue[channel.ordinal()].getValue(partialTicks);
    }

    public float shownSignal(Channel channel, float partialTicks) {
        return this.shownSignal[channel.ordinal()].getValue(partialTicks);
    }

    @Nullable
    public Channel slotAt(Vec3 localHit) {
        BlockState state = this.getBlockState();
        if (!state.hasProperty(BntSuspensionControllerBlock.FACING)) {
            return null;
        }
        float angle = AngleHelper.horizontalAngle(state.getValue(BntSuspensionControllerBlock.FACING)) + 180.0F;
        Vec3 hit = VecHelper.rotateCentered(localHit, -angle, Direction.Axis.Y);
        if (hit.y < SLOT_BOTTOM || hit.y > SLOT_TOP || hit.z > SLOT_DEPTH) {
            return null;
        }
        for (Channel channel : Channel.values()) {
            if (Math.abs(hit.x - (8.0 + channel.sliderOffset) / 16.0) <= SLOT_HALF_WIDTH) {
                return channel;
            }
        }
        return null;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(new HoldTipBehaviour(this, (player, pos, state) -> this.holdTip()));
    }

    @Nullable
    private MutableComponent holdTip() {
        Channel slot = this.hoveredSlot;
        if (slot == null) {
            return null;
        }
        if (this.programmed(slot)) {
            return Component.translatable("bits_n_tracks.suspension_controller.computer_tip", slot.label());
        }
        if (this.wired(slot)) {
            return Component.translatable("bits_n_tracks.suspension_controller.redstone_tip", slot.label());
        }
        return Component.translatable("bits_n_tracks.suspension_controller.hold_tip", slot.label());
    }

    public void setSetting(Channel channel, int setting) {
        int clamped = Math.clamp(setting, 0, MAX_SETTING);
        int i = channel.ordinal();
        if (this.level == null || this.taken(channel) || this.settings[i] == clamped) {
            return;
        }
        this.settings[i] = clamped;
        this.setChanged();
        this.sendData();
    }

    public void wire(Channel channel, int signal) {
        this.signals[channel.ordinal()] = Math.clamp(signal, 0, 15);
        this.wired[channel.ordinal()] = true;
    }

    @Override
    public void transform(BlockEntity be, StructureTransform transform) {
        if (transform.mirror == null || transform.mirror == Mirror.NONE) {
            return;
        }
        int roll = Channel.ROLL.ordinal();
        this.settings[roll] = MAX_SETTING - this.settings[roll];
        this.actuators[roll] = -this.actuators[roll];
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.sendData();
        }
    }

    public static void sliderFromClient(ServerPlayer player, BntControllerSliderPayload payload) {
        if (player == null || payload.channel() < 0 || payload.channel() >= Channel.COUNT) {
            return;
        }
        if (!BlockHoldInteraction.inInteractionRange(player, payload.pos().getCenter(), 1.0)
            || !BntReach.mayUse(player.level(), player, payload.pos())) {
            return;
        }
        if (player.level().getBlockEntity(payload.pos()) instanceof BntSuspensionControllerBlockEntity be) {
            be.setSetting(Channel.values()[payload.channel()], payload.setting());
        }
    }

    public double engaged() {
        return this.engaged;
    }

    public double beltFollow() {
        return this.beltFollow;
    }

    public double liftAt(BlockPos pos) {
        BlockState state = this.getBlockState();
        if (!state.hasProperty(BntSuspensionControllerBlock.FACING)) {
            return 0.0;
        }
        Direction forward = state.getValue(BntSuspensionControllerBlock.FACING).getOpposite();
        Direction right = forward.getClockWise();
        double dx = pos.getX() + 0.5 - this.centreX;
        double dz = pos.getZ() + 0.5 - this.centreZ;
        double along = (dx * forward.getStepX() + dz * forward.getStepZ()) / this.halfLength;
        double across = (dx * right.getStepX() + dz * right.getStepZ()) / this.halfWidth;
        double height = this.actuators[Channel.HEIGHT.ordinal()];
        double pitch = this.actuators[Channel.PITCH.ordinal()];
        double roll = this.actuators[Channel.ROLL.ordinal()];
        double tilt = Math.abs(pitch) + Math.abs(roll);
        double leaning = (pitch * along + roll * across) / Math.max(1.0, tilt);
        return Mth.clamp(height * (1.0 - Math.min(1.0, tilt)) + leaning, -1.0, 1.0);
    }

    public double actuator(Channel channel) {
        return this.actuators[channel.ordinal()];
    }

    public boolean isAdjusting() {
        return this.moving;
    }

    @Override
    public void initialize() {
        super.initialize();
        BntRideControl.add(this);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        BntRideControl.remove(this);
    }

    private boolean chaseActuators() {
        double rate = Math.abs(this.getSpeed()) / FULL_SPEED * ACTUATOR_RATE;
        if (rate <= 0.0) {
            return false;
        }
        this.steered = false;
        for (Channel channel : Channel.values()) {
            int i = channel.ordinal();
            double gap = this.value(channel) - this.actuators[i];
            if (Math.abs(gap) > SETTLED) {
                this.actuators[i] += Mth.clamp(gap, -rate, rate);
                this.steered = true;
            }
        }
        boolean engaging = this.engaged < 1.0;
        this.engaged = Math.min(1.0, this.engaged + rate);
        return this.steered || engaging;
    }

    private void followBelt(boolean moved) {
        this.stillTicks = moved ? 0 : Math.min(this.stillTicks + 1, BELT_WAIT_TICKS);
        double step = moved ? -BELT_HOLD_STEP : this.stillTicks < BELT_WAIT_TICKS ? 0.0 : BELT_RELEASE_STEP;
        this.beltFollow = Mth.clamp(this.beltFollow + step, 0.0, 1.0);
    }

    private void refreshGeometry() {
        this.controlled.clear();
        if (this.level instanceof ServerLevel server && Sable.HELPER.getContaining(this) instanceof SubLevel subLevel) {
            for (KineticBlockEntity cog : BntPhysicsRegistry.getEnabled(server)) {
                if (!cog.isRemoved() && Sable.HELPER.getContaining(cog) == subLevel && BntSuspension.hasPiece(cog)) {
                    this.controlled.add(cog.getBlockPos());
                }
            }
        }
        this.span(this.controlled);
    }

    public void span(List<BlockPos> cogs) {
        double centreX = 0.0;
        double centreZ = 0.0;
        for (BlockPos pos : cogs) {
            centreX += pos.getX() + 0.5;
            centreZ += pos.getZ() + 0.5;
        }
        if (!cogs.isEmpty()) {
            centreX /= cogs.size();
            centreZ /= cogs.size();
        }
        Direction forward = this.getBlockState().getValue(BntSuspensionControllerBlock.FACING).getOpposite();
        Direction right = forward.getClockWise();
        double halfLength = MIN_HALF_SPAN;
        double halfWidth = MIN_HALF_SPAN;
        for (BlockPos pos : cogs) {
            double dx = pos.getX() + 0.5 - centreX;
            double dz = pos.getZ() + 0.5 - centreZ;
            halfLength = Math.max(halfLength, Math.abs(dx * forward.getStepX() + dz * forward.getStepZ()));
            halfWidth = Math.max(halfWidth, Math.abs(dx * right.getStepX() + dz * right.getStepZ()));
        }
        if (centreX != this.centreX || centreZ != this.centreZ || halfLength != this.halfLength || halfWidth != this.halfWidth) {
            this.centreX = centreX;
            this.centreZ = centreZ;
            this.halfLength = halfLength;
            this.halfWidth = halfWidth;
            this.sendData();
        }
    }

    private void holdEngagement() {
        this.snapshotAt.clear();
        this.snapshots.clear();
        for (BlockPos pos : this.controlled) {
            boolean covered = false;
            for (Map<BlockPos, Integer> taken : this.snapshots) {
                if (taken.containsKey(pos)) {
                    covered = true;
                    break;
                }
            }
            if (!covered) {
                this.snapshotAt.add(pos);
                this.snapshots.add(BntChainEngagement.snapshot(this.level, pos));
            }
        }
    }

    private void releaseEngagement() {
        for (int i = 0; i < this.snapshotAt.size(); i++) {
            BlockPos pos = this.snapshotAt.get(i);
            BntChainEngagement.refresh(this.level, pos, this.snapshots.get(i));
        }
        this.snapshotAt.clear();
        this.snapshots.clear();
    }

    private void report() {
        if (!BntDebug.VEHICLES.on() || this.level.getGameTime() % 20L != 0L || this.controlled.isEmpty()) {
            return;
        }
        StringBuilder line = new StringBuilder();
        for (BlockPos pos : this.controlled) {
            if (!(this.level.getBlockEntity(pos) instanceof KineticBlockEntity cog)) {
                continue;
            }
            BntSuspension.Arm arm = BntSuspension.arm(cog);
            if (arm == null) {
                continue;
            }
            double travel = BntSuspension.travel(cog);
            line.append(String.format(" [%s lift%.2f ride%.3f up%.3f down%.3f]", pos.toShortString(), this.liftAt(pos),
                arm.ride(), arm.upTravel(travel), arm.downTravel(travel)));
        }
        BntDebug.VEHICLES.log("controller {} engaged{} height{} pitch{} roll{} centre {} {} half {} {}{}", this.worldPosition.toShortString(),
            String.format("%.2f", this.engaged), String.format("%.2f", this.actuators[0]), String.format("%.2f", this.actuators[1]), String.format("%.2f", this.actuators[2]),
            String.format("%.2f", this.centreX), String.format("%.2f", this.centreZ),
            String.format("%.2f", this.halfLength), String.format("%.2f", this.halfWidth), line);
    }

    private boolean groundLoaded() {
        for (BlockPos pos : this.controlled) {
            if (this.level.getBlockEntity(pos) instanceof KineticBlockEntityPhysicsAccess cog && !cog.bnt$isLiftedUp()) {
                return true;
            }
        }
        return false;
    }

    private void chargeStress(boolean fighting) {
        if (fighting) {
            this.fightHold = FIGHT_HOLD_TICKS;
        } else if (this.fightHold > 0) {
            this.fightHold--;
        }
        float impact = this.fightHold > 0 ? this.controlled.size() * STRESS_PER_COG : 0.0F;
        if (impact == this.chargedImpact) {
            return;
        }
        this.chargedImpact = impact;
        if (this.hasNetwork()) {
            this.getOrCreateNetwork().updateStressFor(this, this.calculateStressApplied());
        }
        this.sendData();
    }

    @Override
    public float calculateStressApplied() {
        this.lastStressApplied = this.chargedImpact;
        return this.chargedImpact;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level == null) {
            return;
        }
        if (this.level.isClientSide) {
            this.moving = this.chaseActuators();
            this.followBelt(this.moving);
            for (Channel channel : Channel.values()) {
                int i = channel.ordinal();
                this.shownValue[i].chase(this.value(channel), CHASE_SPEED, LerpedFloat.Chaser.EXP);
                this.shownValue[i].tickChaser();
                this.shownSignal[i].chase(this.signals[i], CHASE_SPEED, LerpedFloat.Chaser.EXP);
                this.shownSignal[i].tickChaser();
            }
            return;
        }
        if (--this.geometryAge <= 0) {
            this.geometryAge = GEOMETRY_TICKS;
            this.refreshGeometry();
        }
        boolean moved = this.chaseActuators();
        this.followBelt(moved);
        if (moved && this.steered && !this.steering && !this.controlled.isEmpty()) {
            BitsNTracksAdvancements.RIDE_CONTROL.awardNearby(this.level, this.worldPosition);
        }
        this.steering = moved && this.steered;
        if (moved && !this.moving) {
            this.holdEngagement();
            this.movingTicks = 0;
        }
        if (moved) {
            this.setChanged();
            if (++this.movingTicks % MOVING_SYNC_TICKS == 0) {
                this.sendData();
            }
        } else if (this.moving) {
            this.releaseEngagement();
            this.sendData();
        }
        this.moving = moved;
        this.chargeStress((moved || this.groundLoaded()) && BntRideControl.controllerOf(this) == this);
        this.report();
        float[] programmed = this.program;
        boolean changed = programmed != this.syncedProgram;
        this.syncedProgram = programmed;
        Direction facing = this.getBlockState().getValue(BntSuspensionControllerBlock.FACING);
        for (Channel channel : Channel.values()) {
            int i = channel.ordinal();
            Direction side = channel.side(facing);
            BlockPos neighbour = this.worldPosition.relative(side);
            int signal = this.level.getSignal(neighbour, side);
            int cable = BntDriveBySable.cableOnFace(this.level, this.worldPosition, side);
            BlockState source = this.level.getBlockState(neighbour);
            boolean connected = cable >= 0 || signal > 0
                || source.isSignalSource() && (this.wired[i] || !source.is(BitsNTracksBlocks.SILENT_SIGNAL_SOURCES));
            signal = Math.min(15, Math.max(signal, cable));
            if (signal != this.signals[i] || connected != this.wired[i]) {
                this.signals[i] = signal;
                this.wired[i] = connected;
                changed = true;
            }
        }
        if (changed) {
            this.sendData();
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        this.writeSettings(tag);
        tag.putDouble("LiftHeight", this.actuators[Channel.HEIGHT.ordinal()]);
        tag.putDouble("LiftPitch", this.actuators[Channel.PITCH.ordinal()]);
        tag.putDouble("LiftRoll", this.actuators[Channel.ROLL.ordinal()]);
        tag.putDouble("LiftEngaged", this.engaged);
        tag.putIntArray("Signals", this.signals.clone());
        byte wiredBits = 0;
        for (int i = 0; i < Channel.COUNT; i++) {
            if (this.wired[i]) {
                wiredBits |= (byte)(1 << i);
            }
        }
        tag.putByte("Wired", wiredBits);
        if (clientPacket) {
            tag.putFloat("Impact", this.chargedImpact);
            tag.putDouble("CentreX", this.centreX);
            tag.putDouble("CentreZ", this.centreZ);
            tag.putDouble("HalfLength", this.halfLength);
            tag.putDouble("HalfWidth", this.halfWidth);
            float[] programmed = this.program;
            if (programmed != NO_PROGRAM) {
                int[] bits = new int[Channel.COUNT];
                for (int i = 0; i < Channel.COUNT; i++) {
                    bits[i] = Float.floatToIntBits(programmed[i]);
                }
                tag.putIntArray("Program", bits);
            }
        }
    }

    @Override
    public void writeSafe(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeSafe(tag, registries);
        this.writeSettings(tag);
    }

    private void writeSettings(CompoundTag tag) {
        tag.putIntArray("Sliders", this.settings.clone());
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (tag.contains("Sliders")) {
            int[] stored = tag.getIntArray("Sliders");
            for (int i = 0; i < Channel.COUNT && i < stored.length; i++) {
                this.settings[i] = Math.clamp(stored[i], 0, MAX_SETTING);
            }
        }
        if (tag.contains("LiftHeight")) {
            this.actuators[Channel.HEIGHT.ordinal()] = Mth.clamp(tag.getDouble("LiftHeight"), -1.0, 1.0);
            this.actuators[Channel.PITCH.ordinal()] = Mth.clamp(tag.getDouble("LiftPitch"), -1.0, 1.0);
            this.actuators[Channel.ROLL.ordinal()] = Mth.clamp(tag.getDouble("LiftRoll"), -1.0, 1.0);
            this.engaged = Mth.clamp(tag.getDouble("LiftEngaged"), 0.0, 1.0);
        }
        if (clientPacket && tag.contains("HalfLength")) {
            this.centreX = tag.getDouble("CentreX");
            this.centreZ = tag.getDouble("CentreZ");
            this.halfLength = Math.max(MIN_HALF_SPAN, tag.getDouble("HalfLength"));
            this.halfWidth = Math.max(MIN_HALF_SPAN, tag.getDouble("HalfWidth"));
        }
        if (clientPacket) {
            this.chargedImpact = tag.getFloat("Impact");
            int[] bits = tag.getIntArray("Program");
            float[] received = NO_PROGRAM;
            if (bits.length == Channel.COUNT) {
                received = new float[Channel.COUNT];
                for (int i = 0; i < Channel.COUNT; i++) {
                    received[i] = Float.intBitsToFloat(bits[i]);
                }
            }
            this.program = received;
        }
        if (tag.contains("Signals")) {
            int[] received = tag.getIntArray("Signals");
            byte wiredBits = tag.getByte("Wired");
            for (int i = 0; i < Channel.COUNT && i < received.length; i++) {
                this.signals[i] = received[i];
                this.wired[i] = (wiredBits & (1 << i)) != 0;
            }
        }
    }
}
