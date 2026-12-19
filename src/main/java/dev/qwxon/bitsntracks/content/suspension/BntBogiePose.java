package dev.qwxon.bitsntracks.content.suspension;

final class BntBogiePose {
    static final int PARTS = 10;
    private static final Joints NORMAL = new Joints(1.0, 0.20711F, 1.20711F, 0.73218F, 0.79281F, 0.08188F);
    private static final Joints LARGE = new Joints(2.0, 0.25, 1.25, 0.78828, 0.875, 0.125);
    final double[] affine = new double[PARTS * 6];
    final double[] turn = new double[PARTS * 2];
    final double[] follow = new double[PARTS * 3];
    private final Joints joints;

    private record Joints(double span, double pivotY, double topY, double shaftGap, double dropTop, double dropBottom) {
        private double middle() {
            return -this.span * 0.5;
        }
    }

    BntBogiePose(boolean large, double leadX, double leadY, double partnerX, double partnerY, double drop, double shiftX, double shiftY) {
        this.joints = large ? LARGE : NORMAL;
        this.set(0, 1.0, 0.0, 0.0, 1.0, shiftX, shiftY, 0.0);
        double height = this.joints.dropTop - this.joints.dropBottom;
        double stretch = (height + drop) / height;
        this.set(1, 1.0, 0.0, 0.0, stretch, shiftX, this.joints.dropTop * (1.0 - stretch) + shiftY, 0.0);
        this.follow[2] = 1.0;
        this.follow[5] = 1.0;
        this.side(0, 0.0, leadX, leadY, drop, shiftX, shiftY);
        this.side(1, -this.joints.span, partnerX, partnerY, drop, shiftX, shiftY);
    }

    private void side(int side, double restX, double dx, double dy, double drop, double shiftX, double shiftY) {
        double cogX = restX + dx;
        double cogY = dy - drop;
        double middle = this.joints.middle();
        double restPivotY = this.joints.pivotY;
        double restTopY = this.joints.topY;
        double pivotX = middle + shiftX;
        double pivotY = restPivotY + shiftY - drop;
        double topX = middle + shiftX;
        double topY = restTopY + shiftY;

        double swing = this.along(2 + side, middle, restPivotY, restX, 0.0, pivotX, pivotY, cogX, cogY, 1.0);
        this.rotate(8 + side, restX, 0.0, swing, cogX - restX, cogY);

        double lean = Math.atan2(cogY - topY, cogX - topX) - Math.atan2(-restTopY, restX - middle);
        this.rotate(4 + side, middle, restTopY, lean, shiftX, shiftY);

        double rest = Math.hypot(middle - restX, restTopY);
        double now = Math.hypot(topX - cogX, topY - cogY);
        double reach = Math.max(1.0, (now - this.joints.shaftGap) / (rest - this.joints.shaftGap));
        this.along(6 + side, restX, 0.0, middle, restTopY, cogX, cogY, topX, topY, reach * rest / now);

        this.follow(2 + side, cogX, cogY, pivotX, pivotY);
        this.follow(4 + side, cogX, cogY, topX, topY);
        this.follow(6 + side, cogX, cogY, topX, topY);
    }

    private void follow(int part, double cogX, double cogY, double frameX, double frameY) {
        double dx = frameX - cogX;
        double dy = frameY - cogY;
        double square = dx * dx + dy * dy;
        if (square < 1.0E-8) {
            return;
        }
        int at = part * 3;
        this.follow[at] = dx / square;
        this.follow[at + 1] = dy / square;
        this.follow[at + 2] = -(cogX * dx + cogY * dy) / square;
    }

    private double along(
        int part, double fromX, double fromY, double toX, double toY,
        double nowFromX, double nowFromY, double nowToX, double nowToY, double extra
    ) {
        double restLength = Math.hypot(toX - fromX, toY - fromY);
        double length = Math.hypot(nowToX - nowFromX, nowToY - nowFromY);
        double u0x = (toX - fromX) / restLength;
        double u0y = (toY - fromY) / restLength;
        double ux = (nowToX - nowFromX) / length;
        double uy = (nowToY - nowFromY) / length;
        double stretch = length / restLength * extra;
        double a = stretch * ux * u0x + uy * u0y;
        double b = stretch * ux * u0y - uy * u0x;
        double c = stretch * uy * u0x - ux * u0y;
        double d = stretch * uy * u0y + ux * u0x;
        double angle = Math.atan2(uy, ux) - Math.atan2(u0y, u0x);
        this.set(part, a, b, c, d, nowFromX - a * fromX - b * fromY, nowFromY - c * fromX - d * fromY, angle);
        return angle;
    }

    private void rotate(int part, double originX, double originY, double angle, double shiftX, double shiftY) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        this.set(part, cos, -sin, sin, cos,
            originX - cos * originX + sin * originY + shiftX,
            originY - sin * originX - cos * originY + shiftY, angle);
    }

    private void set(int part, double a, double b, double c, double d, double tx, double ty, double angle) {
        int at = part * 6;
        this.affine[at] = a;
        this.affine[at + 1] = b;
        this.affine[at + 2] = c;
        this.affine[at + 3] = d;
        this.affine[at + 4] = tx;
        this.affine[at + 5] = ty;
        this.turn[part * 2] = Math.cos(angle);
        this.turn[part * 2 + 1] = Math.sin(angle);
    }
}
