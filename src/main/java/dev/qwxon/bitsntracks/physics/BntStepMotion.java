package dev.qwxon.bitsntracks.physics;

import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.Map;
import java.util.WeakHashMap;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public final class BntStepMotion {
    private static final double LEAD_MEMORY = 0.5;
    private static final double UNSEEN_MEMORY = 0.1;
    private static final double MAX_CHANGE = 0.25;
    private static final Map<ServerSubLevel, BntStepMotion> MOTIONS = new WeakHashMap<>();

    private final Vector3d position = new Vector3d();
    private final Quaterniond orientation = new Quaterniond();
    private final Vector3d speed = new Vector3d();
    private final Vector3d spin = new Vector3d();
    private final Vector3d leadLinear = new Vector3d();
    private final Vector3d leadAngular = new Vector3d();
    private final Vector3d unseenLinear = new Vector3d();
    private final Vector3d unseenAngular = new Vector3d();
    private final Vector3d seenSpeed = new Vector3d();
    private final Vector3d seenSpin = new Vector3d();
    private final Vector3d changeLinear = new Vector3d();
    private final Vector3d changeAngular = new Vector3d();
    private double timeStep;
    private long step = Long.MIN_VALUE;
    private boolean predicted;

    private BntStepMotion() {
    }

    public static void sample(ServerSubLevel body, long step, double timeStep, Vector3dc gravity) {
        RigidBodyHandle handle = RigidBodyHandle.of(body);
        if (handle == null || !handle.isValid()) {
            MOTIONS.remove(body);
            return;
        }
        BntStepMotion motion = MOTIONS.computeIfAbsent(body, ignored -> new BntStepMotion());
        if (motion.step == step) {
            return;
        }
        Pose3d pose = body.logicalPose();
        Vector3d speed = handle.getLinearVelocity(new Vector3d());
        Vector3d spin = handle.getAngularVelocity(new Vector3d());
        Vector3d rise = new Vector3d(gravity).mul(-0.5 * timeStep);
        boolean followed = motion.step == step - 1L;
        boolean slept = speed.lengthSquared() == 0.0 && spin.lengthSquared() == 0.0;
        if (followed && !slept) {
            double weight = Math.min(1.0, timeStep / LEAD_MEMORY);
            Vector3d moved = new Vector3d(pose.position()).sub(motion.position).div(timeStep);
            Quaterniond turn = new Quaterniond(pose.orientation()).mul(motion.orientation.conjugate(new Quaterniond()));
            Vector3d turned = new Vector3d(turn.x, turn.y, turn.z).mul((turn.w < 0.0 ? -2.0 : 2.0) / timeStep);
            moved.sub(speed);
            turned.sub(spin);
            if (moved.distance(rise) <= MAX_CHANGE && turned.length() <= MAX_CHANGE) {
                motion.leadLinear.lerp(moved, weight);
                motion.leadAngular.lerp(turned, weight);
            }
        } else if (!followed) {
            motion.leadLinear.set(rise);
            motion.leadAngular.zero();
        }
        if (followed && motion.predicted) {
            if (!slept) {
                double weight = Math.min(1.0, timeStep / UNSEEN_MEMORY);
                motion.unseenLinear.lerp(limited(new Vector3d(speed).sub(motion.speed)), weight);
                motion.unseenAngular.lerp(limited(new Vector3d(spin).sub(motion.spin)), weight);
            }
        } else {
            motion.unseenLinear.zero();
            motion.unseenAngular.zero();
        }
        if (followed) {
            double weight = Math.min(1.0, timeStep / UNSEEN_MEMORY);
            motion.changeLinear.lerp(limited(new Vector3d(speed).sub(motion.seenSpeed)), weight);
            motion.changeAngular.lerp(limited(new Vector3d(spin).sub(motion.seenSpin)), weight);
        } else {
            motion.changeLinear.zero();
            motion.changeAngular.zero();
        }
        motion.seenSpeed.set(speed);
        motion.seenSpin.set(spin);
        motion.timeStep = timeStep;
        motion.position.set(pose.position());
        motion.orientation.set(pose.orientation());
        motion.speed.set(speed);
        motion.spin.set(spin);
        motion.step = step;
        motion.predicted = false;
    }

    public static void predict(ServerSubLevel body, Vector3dc linear, Vector3dc angular) {
        BntStepMotion motion = MOTIONS.get(body);
        if (motion != null && linear.isFinite() && angular.isFinite()) {
            motion.speed.add(linear);
            motion.spin.add(angular);
            motion.predicted = true;
        }
    }

    private static Vector3d limited(Vector3d change) {
        double size = change.length();
        return size > MAX_CHANGE ? change.mul(MAX_CHANGE / size) : change;
    }

    public static Vector3d lead(ServerSubLevel body, Vector3dc point) {
        BntStepMotion motion = MOTIONS.get(body);
        return motion == null ? new Vector3d() : at(body, point, motion.leadLinear, motion.leadAngular);
    }

    public static Vector3d unseen(ServerSubLevel body, Vector3dc point) {
        BntStepMotion motion = MOTIONS.get(body);
        return motion == null ? new Vector3d() : at(body, point, motion.unseenLinear, motion.unseenAngular);
    }

    public static Vector3d change(ServerSubLevel body, Vector3dc point) {
        BntStepMotion motion = MOTIONS.get(body);
        return motion == null ? new Vector3d() : at(body, point, motion.changeLinear, motion.changeAngular);
    }

    public static Vector3d swing(ServerSubLevel body, Vector3dc point) {
        BntStepMotion motion = MOTIONS.get(body);
        if (motion == null) {
            return new Vector3d();
        }
        Vector3d turning = at(body, point, new Vector3d(), motion.seenSpin);
        return motion.seenSpin.cross(turning, turning).mul(motion.timeStep);
    }

    private static Vector3d at(ServerSubLevel body, Vector3dc point, Vector3dc linear, Vector3dc angular) {
        Pose3d pose = body.logicalPose();
        Vector3d lever = pose.transformPosition(point, new Vector3d()).sub(pose.position());
        return angular.cross(lever, lever).add(linear);
    }
}
