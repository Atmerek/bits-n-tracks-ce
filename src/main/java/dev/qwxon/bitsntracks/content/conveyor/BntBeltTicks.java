package dev.qwxon.bitsntracks.content.conveyor;

public final class BntBeltTicks {
    private static final ThreadLocal<Boolean> INDUSTRIAL = ThreadLocal.withInitial(() -> false);

    private BntBeltTicks() {
    }

    public static void industrial(Runnable tick) {
        INDUSTRIAL.set(true);
        try {
            tick.run();
        } finally {
            INDUSTRIAL.set(false);
        }
    }

    public static boolean isIndustrial() {
        return INDUSTRIAL.get();
    }
}
