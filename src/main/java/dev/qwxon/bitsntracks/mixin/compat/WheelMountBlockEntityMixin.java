package dev.qwxon.bitsntracks.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.simibubi.create.api.contraption.transformable.TransformableBlockEntity;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.access.BntWheelMountAccess;
import dev.qwxon.bitsntracks.content.BntMountOwnership;
import dev.qwxon.bitsntracks.content.BntMountPart;
import dev.qwxon.bitsntracks.content.BntWheelMounts;
import dev.qwxon.bitsntracks.physics.BntTuning;
import dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlockEntity;
import dev.ryanhcode.offroad.content.components.TireLike;
import dev.ryanhcode.offroad.index.OffroadDataComponents;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlockEntity", remap = false, priority = 900)
public abstract class WheelMountBlockEntityMixin extends KineticBlockEntity implements BntWheelMountAccess, TransformableBlockEntity {
    @Unique
    private static final double BNT_MAX_YAW = Math.PI / 4.0 * (2.0 / 3.0);

    @Unique
    private float bnt$out;
    @Unique
    private float bnt$up;
    @Unique
    private float bnt$across;
    @Unique
    private boolean bnt$whole;
    @Unique
    private int bnt$hidden;
    @Unique
    private int bnt$size = BntWheelMounts.STOCK_SIZE;
    @Unique
    private int bnt$steering;
    @Unique
    private int bnt$steeringLeft;
    @Unique
    private int bnt$steeringRight;
    @Unique
    private double bnt$yaw;
    @Unique
    private double bnt$lastYaw;
    @Unique
    private double bnt$probeLift;
    @Unique
    private final int[] bnt$tuning = BntTuning.defaults();

    private WheelMountBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public int bnt$getMountTuning(BntTuning setting) {
        return bnt$tuning[setting.ordinal()];
    }

    @Override
    public void bnt$setMountTuning(BntTuning setting, int level) {
        bnt$tuning[setting.ordinal()] = BntTuning.clamp(level);
    }

    @Override
    public float bnt$getWheelOut() {
        return bnt$out;
    }

    @Override
    public float bnt$getWheelUp() {
        return bnt$up;
    }

    @Override
    public float bnt$getWheelAcross() {
        return bnt$across;
    }

    @Override
    public void bnt$setWheelOffset(float out, float up, float across) {
        bnt$out = out;
        bnt$up = up;
        bnt$across = across;
    }

    @Override
    public boolean bnt$isWheelWhole() {
        return bnt$whole;
    }

    @Override
    public void bnt$setWheelWhole(boolean whole) {
        bnt$whole = whole;
    }

    @Override
    public int bnt$getHiddenParts() {
        return bnt$hidden;
    }

    @Override
    public void bnt$setHiddenParts(int parts) {
        bnt$hidden = parts & BntMountPart.ALL;
    }

    @Override
    public int bnt$getWheelSize() {
        return bnt$size;
    }

    @Override
    public void bnt$setWheelSize(int size) {
        bnt$size = BntWheelMounts.clampSize(size);
    }

    @Override
    public ModelData getModelData() {
        return BntMountPart.HOUSING.in(bnt$hidden) && BntMountOwnership.active(this) ? ModelData.builder().with(BntWheelMounts.HOUSING_HIDDEN, true).build() : ModelData.EMPTY;
    }

    @Override
    public int bnt$getSteeringLeft() {
        return bnt$steeringLeft;
    }

    @Override
    public int bnt$getSteeringRight() {
        return bnt$steeringRight;
    }

    @Override
    public double bnt$getLerpedYaw(float partialTicks) {
        return Mth.lerp(partialTicks, bnt$lastYaw, bnt$yaw);
    }

    @Override
    public void transform(BlockEntity be, StructureTransform transform) {
        if (transform.mirror != null && transform.mirror != Mirror.NONE) {
            bnt$across = -bnt$across;
        }
    }

    @Override
    public void writeSafe(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeSafe(tag, registries);
        bnt$writeSettings(tag);
    }

    @Unique
    private void bnt$writeSettings(CompoundTag tag) {
        if (bnt$out != 0.0F) {
            tag.putFloat(BntWheelMounts.OFFSET_OUT, bnt$out);
        }
        if (bnt$up != 0.0F) {
            tag.putFloat(BntWheelMounts.OFFSET_UP, bnt$up);
        }
        if (bnt$across != 0.0F) {
            tag.putFloat(BntWheelMounts.OFFSET_ACROSS, bnt$across);
        }
        if (bnt$whole) {
            tag.putBoolean(BntWheelMounts.WHOLE, true);
        }
        if (bnt$hidden != 0) {
            tag.putInt(BntWheelMounts.HIDDEN_PARTS, bnt$hidden);
        }
        if (bnt$size != BntWheelMounts.STOCK_SIZE) {
            tag.putInt(BntWheelMounts.SIZE, bnt$size);
        }
        if (!Arrays.equals(bnt$tuning, BntTuning.defaults())) {
            tag.putIntArray(BntWheelMounts.TUNING, Arrays.copyOf(bnt$tuning, bnt$tuning.length));
        }
    }

    @Inject(method = "write", at = @At("RETURN"), require = 0)
    private void bnt$write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        bnt$writeSettings(tag);
    }

    @Inject(method = "read", at = @At("RETURN"), require = 0)
    private void bnt$read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        float limit = BntWheelMounts.LIMIT;
        bnt$out = Mth.clamp(tag.getFloat(BntWheelMounts.OFFSET_OUT), -limit, limit);
        bnt$up = Mth.clamp(tag.getFloat(BntWheelMounts.OFFSET_UP), -limit, limit);
        bnt$across = Mth.clamp(tag.getFloat(BntWheelMounts.OFFSET_ACROSS), -limit, limit);
        bnt$whole = tag.getBoolean(BntWheelMounts.WHOLE);
        int hidden = tag.getInt(BntWheelMounts.HIDDEN_PARTS) | (tag.getBoolean(BntWheelMounts.SPRING_HIDDEN) ? BntMountPart.SPRING.bit() : 0);
        boolean housingChanged = BntMountPart.HOUSING.in(hidden) != BntMountPart.HOUSING.in(bnt$hidden);
        bnt$setHiddenParts(hidden);
        bnt$setWheelSize(tag.contains(BntWheelMounts.SIZE) ? tag.getInt(BntWheelMounts.SIZE) : BntWheelMounts.STOCK_SIZE);
        int[] levels = tag.getIntArray(BntWheelMounts.TUNING);
        for (BntTuning setting : BntTuning.values()) {
            bnt$tuning[setting.ordinal()] = setting.ordinal() < levels.length ? BntTuning.clamp(levels[setting.ordinal()]) : BntTuning.DEFAULT;
        }
        if (clientPacket) {
            if (tag.contains("SteeringSignalStrength")) {
                bnt$steering = tag.getInt("SteeringSignalStrength");
                bnt$steeringLeft = tag.getInt("SteeringSignalStrengthLeft");
                bnt$steeringRight = tag.getInt("SteeringSignalStrengthRight");
            }
            invalidateRenderBoundingBox();
            if (housingChanged && level != null && level.isClientSide) {
                requestModelDataUpdate();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
            }
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), require = 0)
    private void bnt$chaseYaw(CallbackInfo ci) {
        if (level != null && level.isClientSide) {
            bnt$lastYaw = bnt$yaw;
            bnt$yaw = Mth.lerp(0.4, bnt$yaw, -bnt$steering / 15.0 * BNT_MAX_YAW);
        }
    }

    @ModifyExpressionValue(method = "sable$physicsTick", at = @At(value = "CONSTANT", args = "doubleValue=40.0"), require = 0)
    private double bnt$stiffness(double original) {
        return bnt$stock(original, 40.0) * bnt$scale(BntTuning.STIFFNESS);
    }

    @ModifyExpressionValue(method = "sable$physicsTick", at = @At(value = "CONSTANT", args = "doubleValue=10.0"), require = 0)
    private double bnt$stockDamping(double original) {
        return bnt$stock(original, 10.0);
    }

    @ModifyExpressionValue(method = "sable$physicsTick", at = @At(value = "CONSTANT", args = "doubleValue=1.75"), require = 0)
    private double bnt$stockDrive(double original) {
        return bnt$stock(original, 1.75);
    }

    @Unique
    private static double bnt$stock(double incoming, double stock) {
        return BntMountOwnership.takesOver() ? stock : incoming;
    }

    @Unique
    private double bnt$scale(BntTuning setting) {
        return BntMountOwnership.standsDown() ? 1.0 : setting.mountScale(bnt$tuning[setting.ordinal()]);
    }

    @ModifyVariable(method = "sable$physicsTick", at = @At("STORE"), name = "dampingStrength", require = 0)
    private double bnt$damping(double original) {
        return original * bnt$scale(BntTuning.DAMPING);
    }

    @ModifyExpressionValue(
        method = {"sable$physicsTick", "computeMaxExtension"},
        at = @At(value = "CONSTANT", args = "doubleValue=0.65"),
        require = 0
    )
    private double bnt$travel(double original) {
        return original * bnt$scale(BntTuning.TRAVEL);
    }

    @ModifyExpressionValue(method = "sable$physicsTick", at = @At(value = "CONSTANT", args = "doubleValue=-0.6"), require = 0)
    private double bnt$grip(double original) {
        return bnt$stock(original, -0.6) * bnt$scale(BntTuning.SUPPORT);
    }

    @ModifyExpressionValue(
        method = "sable$physicsTick",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;getCenter()Lnet/minecraft/world/phys/Vec3;"),
        require = 0
    )
    private Vec3 bnt$shiftWheel(Vec3 centre) {
        return BntWheelMounts.shifted(this, centre);
    }

    @ModifyExpressionValue(
        method = "computeMaxExtensionToTerrain",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;getCenter()Lnet/minecraft/world/phys/Vec3;"),
        require = 0
    )
    private Vec3 bnt$startProbe(Vec3 centre) {
        Vec3 shifted = BntWheelMounts.shifted(this, centre);
        bnt$probeLift = BntWheelMounts.buriedLift(this, shifted);
        return shifted.add(0.0, bnt$probeLift, 0.0);
    }

    @ModifyArg(
        method = "computeMaxExtensionToTerrain",
        at = @At(
            value = "INVOKE",
            target = "Ldev/ryanhcode/offroad/content/blocks/wheel_mount/WheelMountBlockEntity$TerrainCastResult;<init>(DLnet/minecraft/core/Direction;Ldev/ryanhcode/sable/sublevel/SubLevel;Lnet/minecraft/core/BlockPos;)V"
        ),
        index = 0,
        require = 0
    )
    private double bnt$measureFromWheel(double extension) {
        return extension - bnt$probeLift;
    }

    @ModifyExpressionValue(
        method = {"sable$physicsTick", "tick", "createRenderBoundingBox"},
        at = @At(value = "INVOKE", target = "Ldev/ryanhcode/offroad/content/components/TireLike;radius()F"),
        require = 0
    )
    private float bnt$scaleRadius(float radius) {
        return radius * BntWheelMounts.scale(this);
    }

    @ModifyExpressionValue(method = "computeMaxExtension", at = @At(value = "CONSTANT", args = "doubleValue=-0.45"), require = 0)
    private double bnt$liftWheel(double original) {
        TireLike tire = ((WheelMountBlockEntity)(Object)this).getHeldItem().get(OffroadDataComponents.TIRE);
        return tire == null ? original : original - BntWheelMounts.extraClearance(this, tire.radius());
    }

    @ModifyExpressionValue(method = "computeMaxExtensionToTerrain", at = @At(value = "CONSTANT", args = "doubleValue=5.0"), require = 0)
    private double bnt$reachGround(double original) {
        TireLike tire = ((WheelMountBlockEntity)(Object)this).getHeldItem().get(OffroadDataComponents.TIRE);
        return tire == null || !BntMountOwnership.active(this)
            ? original
            : BntWheelMounts.probeLength(this, original, tire.radius() * BntWheelMounts.scale(this)) + bnt$probeLift;
    }

    @ModifyExpressionValue(
        method = "computeMaxExtensionToTerrain",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;scale(D)Lnet/minecraft/world/phys/Vec3;"),
        require = 0
    )
    private Vec3 bnt$narrowProbes(Vec3 spacing) {
        return spacing.scale(Math.min(1.0F, BntWheelMounts.scale(this)));
    }

    @Inject(method = "createRenderBoundingBox", at = @At("RETURN"), cancellable = true, require = 0)
    private void bnt$widenRenderBox(CallbackInfoReturnable<AABB> cir) {
        if (BntMountOwnership.active(this) && BntWheelMounts.tuned(this)) {
            cir.setReturnValue(cir.getReturnValue().inflate(BntWheelMounts.LIMIT + BntWheelMounts.extraTravel(this)));
        }
    }
}
