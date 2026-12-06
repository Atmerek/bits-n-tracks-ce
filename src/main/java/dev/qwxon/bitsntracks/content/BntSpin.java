package dev.qwxon.bitsntracks.content;

public final class BntSpin {
    private static final double DEGREES_PER_RPM_TICK = 0.3;

    private float speed = Float.NaN;
    private double phase;
    private double turned;
    private double at = Double.NaN;
    private float rate;

    public double degrees(float speed, float rollRate, double ticks) {
        if (!Double.isNaN(this.at)) {
            this.turned += this.rate * DEGREES_PER_RPM_TICK * (ticks - this.at);
        }
        this.at = ticks;
        this.rate = rollRate;
        if (speed != this.speed) {
            if (!Float.isNaN(this.speed)) {
                this.phase += (this.speed - speed) * DEGREES_PER_RPM_TICK * ticks;
            }
            this.speed = speed;
        }
        return this.turned + this.phase;
    }
}
