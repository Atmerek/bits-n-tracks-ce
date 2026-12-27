package dev.qwxon.bitsntracks.physics;

import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.BntDebug;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;

public final class BntPowerDrive {
    private static final double MIN_SPEED = 0.05;
    private static final double LOAD_EPSILON = 1.0E-6;
    private static final double HELD_SPEED = 1.0E-4;

    private BntPowerDrive() {
    }

    public static final class Meter {
        private Long network;
        private double capacity;
        private double stress;
        private double charge;

        public void add(KineticBlockEntity kinetic) {
            if (!(kinetic instanceof BntFlangedCogwheelBlockEntity cogwheel) || cogwheel.network == null) {
                return;
            }
            if (this.network == null) {
                this.network = cogwheel.network;
                this.capacity = cogwheel.networkCapacity();
                this.stress = cogwheel.networkStress();
            }
            if (this.network.equals(cogwheel.network)) {
                this.charge += cogwheel.stressCharge();
            }
        }
    }

    public record Driver(BlockPos key, Meter meter, double speed, double load) {
    }

    public static Map<BlockPos, Double> pulls(List<Driver> drivers, boolean report) {
        Map<BlockPos, Double> pulls = new HashMap<>();
        double force = BntPhysicsTuning.getDrivePower();
        if (force <= 0.0 || !IRotate.StressImpact.isEnabled()) {
            for (Driver driver : drivers) {
                pulls.put(driver.key(), Double.POSITIVE_INFINITY);
            }
            return pulls;
        }
        Map<Long, double[]> networks = new HashMap<>();
        for (Driver driver : drivers) {
            Meter meter = driver.meter();
            if (meter.network == null) {
                continue;
            }
            double[] network = networks.computeIfAbsent(meter.network, ignored -> new double[]{meter.capacity - meter.stress, 0.0, 0.0});
            network[0] += meter.charge;
            network[1]++;
            network[2] += Math.max(0.0, driver.load());
        }
        for (Driver driver : drivers) {
            double[] network = driver.meter().network == null ? null : networks.get(driver.meter().network);
            double share = network == null ? 0.0 : network[2] > LOAD_EPSILON ? Math.max(0.0, driver.load()) / network[2] : 1.0 / network[1];
            double budget = network == null ? 0.0 : Math.max(0.0, network[0]) * share;
            double pull = Math.abs(driver.speed()) < HELD_SPEED
                ? Double.POSITIVE_INFINITY
                : force * budget / Math.max(Math.abs(driver.speed()), MIN_SPEED);
            pulls.put(driver.key(), pull);
            if (report) {
                Meter meter = driver.meter();
                BntDebug.VEHICLES.log("power {} network {} capacity {} stress {} own {} spare {} tracks {} share {} speed {} pull {}",
                    driver.key().toShortString(), meter.network, String.format("%.0f", meter.capacity), String.format("%.0f", meter.stress),
                    String.format("%.0f", meter.charge), network == null ? "none" : String.format("%.0f", network[0]),
                    network == null ? 0 : (int)network[1], String.format("%.2f", share), String.format("%.2f", driver.speed()),
                    String.format("%.1f", pull));
            }
        }
        return pulls;
    }
}
