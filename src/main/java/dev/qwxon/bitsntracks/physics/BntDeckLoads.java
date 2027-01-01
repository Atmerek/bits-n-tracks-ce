package dev.qwxon.bitsntracks.physics;

import dev.ryanhcode.sable.api.physics.force.ForceTotal;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import net.createmod.catnip.data.WorldAttached;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3d;
import org.joml.Vector3dc;

final class BntDeckLoads {
    private static final double MEMORY = 0.25;
    private static final double MAX_WEIGHTS = 4.0;
    private static final double FAINT = 1.0E-3;
    private static final WorldAttached<Map<ServerSubLevel, Load>> LOADS = new WorldAttached<>(ignored -> new IdentityHashMap<>());

    private static final class Load {
        final ForceTotal pressed = new ForceTotal();
        final Vector3d force = new Vector3d();
        final Vector3d torque = new Vector3d();
    }

    private BntDeckLoads() {
    }

    static void press(ServerLevel level, ServerSubLevel deck, Vector3dc point, Vector3dc impulse) {
        MassData mass = deck.getMassTracker();
        if (deck.isRemoved() || mass == null || mass.isInvalid() || mass.getCenterOfMass() == null) {
            return;
        }
        Pose3dc pose = deck.logicalPose();
        LOADS.get(level).computeIfAbsent(deck, ignored -> new Load())
            .pressed.applyImpulseAtPoint(mass, pose.transformPositionInverse(point, new Vector3d()),
                pose.transformNormalInverse(impulse, new Vector3d()));
    }

    static void apply(ServerLevel level, double timeStep) {
        Map<ServerSubLevel, Load> loads = LOADS.get(level);
        if (loads.isEmpty()) {
            return;
        }
        double weight = Math.min(1.0, timeStep / MEMORY);
        double gravity = DimensionPhysicsData.getGravity(level).length();
        Iterator<Map.Entry<ServerSubLevel, Load>> entries = loads.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<ServerSubLevel, Load> entry = entries.next();
            ServerSubLevel deck = entry.getKey();
            Load load = entry.getValue();
            MassData mass = deck.isRemoved() ? null : deck.getMassTracker();
            RigidBodyHandle handle = mass == null || mass.isInvalid() ? null : RigidBodyHandle.of(deck);
            if (handle == null || !handle.isValid()) {
                entries.remove();
                continue;
            }
            load.force.lerp(load.pressed.getLocalForce(), weight);
            load.torque.lerp(load.pressed.getLocalTorque(), weight);
            load.pressed.reset();
            double own = mass.getMass() * gravity * timeStep;
            double size = load.force.length();
            if (size <= FAINT * own) {
                entries.remove();
                continue;
            }
            double scale = Math.min(1.0, MAX_WEIGHTS * own / size);
            handle.applyLinearAndAngularImpulse(load.force.mul(scale, new Vector3d()), load.torque.mul(scale, new Vector3d()));
        }
    }
}
