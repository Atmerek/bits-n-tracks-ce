package dev.qwxon.bitsntracks.physics;

import dev.qwxon.bitsntracks.access.BntWheelMountAccess;
import dev.qwxon.bitsntracks.access.KineticBlockEntityPhysicsAccess;
import dev.qwxon.bitsntracks.content.BntWheelMounts;
import dev.qwxon.bitsntracks.content.suspension.BntSuspension;
import java.util.Arrays;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

public enum BntTuning {
    STIFFNESS("stiffness", 0.03, 8.0, 0.15, 3.0),
    DAMPING("damping", 0.08, 8.0, 0.35, 2.0),
    TRAVEL("travel", 0.35, 2.5, 0.35, 2.5),
    SUPPORT("support", 0.1, 5.0, 0.1, 2.0);

    public static final int MIN = 1;
    public static final int MAX = 15;
    public static final int DEFAULT = 8;
    private static final int OLD_MAX = 11;
    private static final int OLD_DEFAULT = 4;
    private static final BntTuning[] VALUES = values();

    private final String key;
    private final double weakest;
    private final double strongest;
    private final double mountWeakest;
    private final double mountStrongest;

    BntTuning(String key, double weakest, double strongest, double mountWeakest, double mountStrongest) {
        this.key = key;
        this.weakest = weakest;
        this.strongest = strongest;
        this.mountWeakest = mountWeakest;
        this.mountStrongest = mountStrongest;
    }

    public String key() {
        return this.key;
    }

    public String translationKey() {
        return "bits_n_tracks.tuning." + this.key;
    }

    public static int clamp(int level) {
        return Mth.clamp(level, MIN, MAX);
    }

    public static int fromOldScale(int level) {
        int old = Mth.clamp(level, MIN, OLD_MAX);
        double position = old <= OLD_DEFAULT
            ? DEFAULT - (DEFAULT - MIN) * (OLD_DEFAULT - old) / (double)(OLD_DEFAULT - MIN)
            : DEFAULT + (MAX - DEFAULT) * (old - OLD_DEFAULT) / (double)(OLD_MAX - OLD_DEFAULT);
        return clamp((int)Math.round(position));
    }

    public double scale(int level) {
        return this.scale(level, this.weakest, this.strongest);
    }

    public double mountScale(int level) {
        return this.scale(level, this.mountWeakest, this.mountStrongest);
    }

    private double scale(int level, double bottom, double top) {
        int clamped = clamp(level);
        return clamped <= DEFAULT
            ? Math.pow(bottom, (DEFAULT - clamped) / (double)(DEFAULT - MIN))
            : Math.pow(top, (clamped - DEFAULT) / (double)(MAX - DEFAULT));
    }

    public double scale(Object blockEntity) {
        return blockEntity instanceof BntWheelMountAccess
            ? this.mountScale(this.levelOf(blockEntity))
            : this.scale(this.levelOf(blockEntity));
    }

    public int levelOf(Object blockEntity) {
        if (blockEntity instanceof KineticBlockEntityPhysicsAccess access) {
            return access.bnt$getTuning(this);
        }
        return blockEntity instanceof BntWheelMountAccess mount ? mount.bnt$getMountTuning(this) : DEFAULT;
    }

    public String translationKey(Object blockEntity) {
        return this == SUPPORT && blockEntity instanceof BntWheelMountAccess ? "bits_n_tracks.tuning.grip" : this.translationKey();
    }

    public static boolean tunable(@Nullable BlockEntity blockEntity) {
        return BntSuspension.hasPiece(blockEntity) || BntWheelMounts.is(blockEntity);
    }

    public BntTuning cycle(int direction) {
        return byIndex(this.ordinal() + direction);
    }

    public static BntTuning byIndex(int index) {
        return VALUES[Math.floorMod(index, VALUES.length)];
    }

    public static int[] defaults() {
        int[] levels = new int[VALUES.length];
        Arrays.fill(levels, DEFAULT);
        return levels;
    }
}
