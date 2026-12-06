package dev.qwxon.bitsntracks.client;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import dev.qwxon.bitsntracks.index.BitsNTracksParticles;
import dev.qwxon.bitsntracks.physics.BntBrakes;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class BntBrakeSmoke {
    private static final double RANGE = 48.0;
    private static final double RATE = 0.6;
    private static final double FULL_RPM = 32.0;
    private static final double SPREAD = 0.25;
    private static final double DRIFT = 0.02;
    private static final double LIFT = 0.04;

    private BntBrakeSmoke() {
    }

    public static void tick(BntFlangedCogwheelBlockEntity cogwheel) {
        int inputs = cogwheel.transmissionInputs();
        Level level = cogwheel.getLevel();
        Minecraft minecraft = Minecraft.getInstance();
        if (inputs == 0 || level == null || minecraft.options.particles().get() == ParticleStatus.MINIMAL) {
            return;
        }
        BlockPos pos = cogwheel.getBlockPos();
        SubLevel subLevel = Sable.HELPER.getContainingClient(cogwheel) instanceof SubLevel containing ? containing : null;
        Vec3 center = pos.getCenter();
        Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
        if ((subLevel == null ? center : subLevel.logicalPose().transformPosition(center)).distanceToSqr(camera) > RANGE * RANGE) {
            return;
        }

        for (Direction face : Direction.values()) {
            if ((inputs & 1 << face.ordinal()) != 0
                && level.getBlockEntity(pos.relative(face)) instanceof KineticBlockEntity input) {
                puff(level, subLevel, pos, face, cogwheel.transmissionSignal(), input.getSpeed());
            }
        }
    }

    public static void puff(Level level, SubLevel subLevel, BlockPos pos, Direction face, int signal, float inputSpeed) {
        RandomSource random = level.getRandom();
        double slip = Math.min(signal, BntBrakes.MAX) / (double)BntBrakes.MAX;
        double pace = Math.min(1.0, Math.abs(inputSpeed) / FULL_RPM);
        if (random.nextDouble() >= RATE * slip * pace) {
            return;
        }
        Vec3 normal = Vec3.atLowerCornerOf(face.getNormal());
        Vec3 jitter = new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5).scale(SPREAD);
        Vec3 flat = jitter.subtract(normal.scale(jitter.dot(normal)));
        Vec3 at = pos.getCenter().add(normal.scale(0.5)).add(flat);
        BntOverspeedEffects.emit(level, subLevel, BitsNTracksParticles.BRAKE_SMOKE.get(), at, normal.scale(DRIFT), LIFT * (0.5 + random.nextDouble()));
    }
}
