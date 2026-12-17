package dev.qwxon.bitsntracks;

import java.util.Locale;
import net.minecraft.world.level.Level;

public enum BntDebug {
    VEHICLES,
    WALLS,
    BELTS,
    KINETICS,
    DRIVING,
    FRAMES;

    private final String tag = "[" + this.name().toLowerCase(Locale.ROOT) + "] ";

    public boolean on() {
        return BntCommonConfig.debug(this);
    }

    public void log(String format, Object... arguments) {
        if (this.on()) {
            BitsNTracks.LOGGER.info(this.tag + format, arguments);
        }
    }

    public static String side(Level level) {
        return level != null && level.isClientSide ? "client" : "server";
    }
}
