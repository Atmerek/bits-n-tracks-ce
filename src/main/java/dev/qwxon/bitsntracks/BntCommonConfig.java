package dev.qwxon.bitsntracks;

import java.util.EnumMap;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.Builder;

public final class BntCommonConfig {
    public static final ModConfigSpec SPEC;
    private static final BooleanValue AERONAUTICS_CREATIVE_TAB;
    private static final BooleanValue TEAM_HEADS;
    private static final BooleanValue DEBUG_LOGGING;
    private static final Map<BntDebug, BooleanValue> DEBUG_TOPICS = new EnumMap<>(BntDebug.class);

    private BntCommonConfig() {
    }

    public static boolean aeronauticsCreativeTab() {
        return SPEC.isLoaded() && AERONAUTICS_CREATIVE_TAB.get();
    }

    public static boolean teamHeads() {
        return !SPEC.isLoaded() || TEAM_HEADS.get();
    }

    static boolean debug(BntDebug topic) {
        return SPEC.isLoaded() && DEBUG_LOGGING.get() && DEBUG_TOPICS.get(topic).get();
    }

    static {
        Builder builder = new Builder();
        builder.push("modpack");
        AERONAUTICS_CREATIVE_TAB = builder.comment(
                "List Bits 'n' Tracks as a section of the Create Aeronautics creative tab instead of a tab of its own.",
                "The team heads only appear in the mod's own tab, so this leaves them out of the creative menu."
            )
            .define("aeronauticsCreativeTab", false);
        TEAM_HEADS = builder.comment(
                "Include the heads of the people behind the mod, their joke recipes and the Meet the Team advancements.",
                "Turn it off for a tidier modpack; heads already placed in a world stay where they are.",
                "The heads will not take it personally, they have no bodies to sulk with."
            )
            .worldRestart()
            .define("teamHeads", true);
        builder.pop();

        builder.comment("Debug lines in the game log, for tracking down a problem. Each line starts with its topic in brackets, such as [belts].").push("debug");
        DEBUG_LOGGING = builder.comment(
                "Main switch for the debug lines.",
                "Only the topics switched on below are written, and nothing is written while this is off."
            )
            .define("debugLogging", false);
        topic(builder, BntDebug.VEHICLES, "debugVehicles", true,
            "Once a second for every vehicle: where it is, its mass, and the load, grip and drive of each wheel near the ground.");
        topic(builder, BntDebug.WALLS, "debugWalls", false,
            "Every tick a track or wheel touches a wall or ceiling: each contact's push, grip and drive.",
            "Writes twenty lines a second per vehicle, so switch it on only while testing walls.");
        topic(builder, BntDebug.BELTS, "debugBelts", true,
            "Changes to how a track wraps its cogwheels: relatching, dropping a saved layout, losing its hold on a wheel and rebuilding its drive.");
        topic(builder, BntDebug.KINETICS, "debugKinetics", true,
            "Rotation repairs: loops of cogwheels driving each other stopped, and tracks spun too fast before they break.");
        topic(builder, BntDebug.DRIVING, "debugDriving", false,
            "Every five seconds for every player: the distance counted toward the driving advancements.");
        topic(builder, BntDebug.FRAMES, "debugFrames", false,
            "Once a second on the client: frames per second, the mean, slowest 1% and worst frame time, and whether Flywheel is drawing.");
        builder.pop();
        SPEC = builder.build();
    }

    private static void topic(Builder builder, BntDebug topic, String name, boolean on, String... comment) {
        DEBUG_TOPICS.put(topic, builder.comment(comment).define(name, on));
    }
}
