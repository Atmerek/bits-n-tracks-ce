package dev.qwxon.bitsntracks.physics;

import dev.qwxon.bitsntracks.content.CogwheelSize;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.Builder;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

public final class BntPhysicsTuning {
    public static final ModConfigSpec SPEC;

    public static final double SUSPENSION_GAIN = 15.0;
    public static final double SPRING_SCALE = 200.0;
    public static final double DAMPING_SCALE = 14.0;
    public static final double WHEEL_SPRING = 0.5;
    public static final double WHEEL_DAMPING = 0.3;
    public static final double BELT_SUPPORT = 0.6;

    private static final DoubleValue SUSPENSION_SMOOTHING;
    private static final DoubleValue IMPULSE_SCALE;
    private static final DoubleValue BUMP_STOP_SCALE;
    private static final DoubleValue MAX_SUSPENSION_SPEED;

    private static final DoubleValue TRACK_MAX_IMPULSE_MULTIPLIER;

    private static final Map<CogwheelSize, DoubleValue> TRACK_RADIUS;

    private static final DoubleValue TRACTION_RESPONSE;
    private static final DoubleValue DRIVE_POWER;
    private static final DoubleValue MAX_TURN_RATE;
    private static final BooleanValue CREATE_BELT_CLIMBING;
    private static final DoubleValue BARE_DRIVE_GRIP;
    private static final DoubleValue WATER_SPEED;
    private static final DoubleValue WATER_GRIP;

    private static final DoubleValue TRACK_GRIP;
    private static final DoubleValue SOFT_GROUND_PRESSURE;
    private static final DoubleValue SLIDING_GRIP;
    private static final DoubleValue WET_SOFT_GRIP;
    private static final DoubleValue PIVOT_SCRUB;
    private static final DoubleValue ROLLING_RESISTANCE;

    private static final BooleanValue BELT_COLLISION_ENABLED;
    private static final BooleanValue BELT_DRAPE_ENABLED;
    private static final DoubleValue BELT_NODE_SPACING;
    private static final DoubleValue BELT_SURFACE_CLEARANCE;
    private static final DoubleValue BELT_MAX_SAG;
    private static final DoubleValue BELT_STIFFNESS_RANGE;
    private static final DoubleValue BELT_TENSION_STEP;
    private static final DoubleValue BELT_LINK_PITCH;
    private static final IntValue BELT_LINKS_PER_TEXTURE;
    private static final IntValue BELT_MAX_SLACK_LINKS;
    private static final DoubleValue BELT_PRE_TENSION;
    private static final DoubleValue BELT_MASS_PER_BLOCK;
    private static final DoubleValue BELT_TIGHT_SIDE_BIAS;
    private static final DoubleValue BELT_TIGHT_SIDE_SPEED;
    private static final BooleanValue BELT_HOLD_ENABLED;
    private static final DoubleValue BELT_MAX_HOLD;

    private static final Map<CogwheelSize, DoubleValue> STRESS_IMPACT;
    private static final DoubleValue WEIGHT_STRESS_IMPACT;

    private static final BooleanValue LANDING_SOUNDS_ENABLED;
    private static final DoubleValue LANDING_SOUND_MIN_FALL_BLOCKS;

    private static final BooleanValue TAKE_OVER_WHEEL_MOUNTS;

    private BntPhysicsTuning() {
    }

    static {
        Builder builder = new Builder();

        builder.comment("Suspension response. Forces are sized per contact point: each cogwheel takes a share of the vehicle mass, so a long track does not apply the whole vehicle's suspension force once per wheel. Stiffness, damping, travel and spring strength are set on each cogwheel with the Suspension Tool.")
            .push("suspension");
        SUSPENSION_SMOOTHING = builder
            .comment("How fast a drawn wheel catches up to the terrain under it. One snaps to every block edge, lower eases the step out over several ticks.")
            .defineInRange("suspensionSmoothing", 0.7, 0.01, 1.0);
        IMPULSE_SCALE = builder
            .comment("Converts the suspension gain into the per-tick impulse ceiling.")
            .defineInRange("impulseScale", 200.0, 0.0, 10000.0);
        BUMP_STOP_SCALE = builder
            .comment("Extra impulse headroom while the suspension is fully compressed.")
            .defineInRange("bumpStopScale", 3.0, 1.0, 100.0);
        MAX_SUSPENSION_SPEED = builder
            .comment("Fastest a wheel may push its share of the vehicle off a surface, in blocks per second, on top of whatever it takes to stop the approach. Bounds the kick a wheel gets when it ends up buried in terrain or in another vehicle, which is what happens for a moment when a structure breaks in two.")
            .defineInRange("maxSuspensionSpeed", 6.0, 0.0, 1000.0);
        TRACK_MAX_IMPULSE_MULTIPLIER = builder.defineInRange("trackMaxImpulseMultiplier", 1.0, 0.0, 100.0);
        builder.pop();

        builder.comment("Per size geometry. Sizes are tiny, intermediate, small, medium, medium-large and large.").push("geometry");
        TRACK_RADIUS = perSize(builder, "TrackRadius", null, 0.01, new double[]{0.35, 0.425, 0.55, 0.74, 0.925, 1.1});
        builder.pop();

        builder.comment("How fast a track carries the vehicle. The speed a track aims for is fixed by its cogwheel sizes and its rotational speed, so a track always travels at the speed its links are moving. How hard it may push to get there is its grip.")
            .push("drive");
        TRACTION_RESPONSE = builder
            .comment("Share of the remaining difference between track speed and ground speed corrected each physics step.")
            .defineInRange("tractionResponse", 0.35, 0.0, 1.0);
        DRIVE_POWER = builder
            .comment("How hard a driven track can pull for each point of stress capacity its network has to spare, divided by the track's speed in blocks per second. The spare capacity is what the network's sources provide minus what everything other than tracks and powered cogwheels uses, shared between the driven tracks on that network by how hard each one can push. A stronger engine pulls harder, a slower track pulls harder and travels slower, and the number or size of the cogwheels adds nothing. Grip still limits it, and braking and holding still on a slope are not limited. 0 removes the limit.")
            .defineInRange("trackDrivePower", 0.5, 0.0, 10000.0);
        BARE_DRIVE_GRIP = builder
            .comment("Share of its grip a powered cogwheel without a track can use to drive, so wheels on bare cogwheels push only weakly and tracks do the real work. Turning by running bare cogwheels at different speeds is weakened by the same share. Holding against a sideways slide and braking are not affected. 0 lets bare cogwheels only roll.")
            .defineInRange("bareDriveGrip", 0.15, 0.0, 1.0);
        WATER_SPEED = builder
            .comment("Share of its own speed a track can drive a floating vehicle at by paddling with the underside of its belt in water. Paddling only pushes a vehicle up to that speed and never holds it back, so it glides on when its tracks stop. A track that also touches the bottom or the shore drives as on land as well, so it can climb out. 0 turns paddling off.")
            .defineInRange("waterSpeed", 0.15, 0.0, 1.0);
        WATER_GRIP = builder
            .comment("How hard a paddling track can push for each square block of belt underside in the water. The push is still limited by the power the track gets, like on land (see trackDrivePower).")
            .defineInRange("waterGrip", 80.0, 0.0, 10000.0);
        MAX_TURN_RATE = builder
            .comment("Fastest a vehicle turns by running its tracks or bare cogwheels at different speeds, in degrees per second, however different their speeds are; faster tracks slip instead. While moving, the turn is also held to what the tracks' sideways grip can carry, so a fast vehicle runs wide instead of spinning out.")
            .defineInRange("maxTurnRate", 120.0, 1.0, 3600.0);
        CREATE_BELT_CLIMBING = builder
            .comment("Let vehicles driving on Create's own belts climb edges up to a slab high. Off, those belts behave as they do without this mod and stop at any edge.")
            .define("createBeltClimbing", true);
        builder.pop();

        builder.comment("Grip of the track on the ground. Only the track grips: cogwheels shape it and carry the suspension, and a cogwheel without a track rolls freely.").push("friction");
        TRACK_GRIP = builder
            .comment("How hard a track grips ordinary ground, as a share of the weight resting on it. At 1 a track can push forward, sideways or both together with as much force as that weight. Slippery and sticky blocks scale it, and a redstone brake cannot hold beyond it.")
            .defineInRange("trackGrip", 1.25, 0.0, 10.0);
        SOFT_GROUND_PRESSURE = builder
            .comment("Ground pressure at which a track grips soft ground as well as that ground is listed for, in mass per square block of track touching it. A track pressing less, because it is wider, longer or carries less, grips soft ground better, and one pressing more grips it worse.")
            .defineInRange("softGroundPressure", 12.0, 0.01, 1000.0);
        SLIDING_GRIP = builder
            .comment("Share of its grip a track keeps once it skids sideways over the ground. It fades in as the skid grows from a quarter of a block per second to one block per second, and grip returns as the skid stops.")
            .defineInRange("slidingGrip", 0.8, 0.0, 1.0);
        WET_SOFT_GRIP = builder
            .comment("Share of its grip soft ground keeps while rain falls on it. It eases in and out with the rain, and ground under a roof or in a biome where it does not rain stays dry.")
            .defineInRange("wetSoftGrip", 0.75, 0.0, 1.0);
        PIVOT_SCRUB = builder
            .comment("How much of the turn the drive asks for the tracks may scrub through. At 0 they resist that turn as hard as any other sideways slide, which is what stops a vehicle from turning in place. At 1 the vehicle turns at exactly the rate its two track speeds work out to, which is quicker than a real tracked vehicle manages, since real tracks slip. Either way the vehicle stops turning as soon as the track speeds match again.")
            .defineInRange("pivotScrub", 0.7, 0.0, 1.0);
        ROLLING_RESISTANCE = builder
            .comment("Drag of a track that is not driven, as a share of the weight resting on it. Cogwheels without a track roll with a third of it. A redstone brake raises it toward the track's full grip.")
            .defineInRange("trackRollingResistance", 0.09, 0.0, 1.0);
        builder.pop();

        builder.comment("How the run of track between two cogwheels meets the ground, and how tension changes that. Tension is set per chain with the alignment lever, from fully slack to fully taut.").push("belt");
        BELT_COLLISION_ENABLED = builder
            .comment("Let the track between cogwheels rest on terrain. With this off only the cogwheels themselves touch the ground.")
            .define("beltCollisionEnabled", true);
        BELT_DRAPE_ENABLED = builder
            .comment("Let the run of track between two cogwheels bend over what it crosses instead of passing through it. Turning this off leaves it a straight line.")
            .define("beltDrapeEnabled", true);
        BELT_NODE_SPACING = builder
            .comment("Distance between the points a run of track is shaped by, in blocks. Smaller follows the ground more closely and costs more to work out.")
            .defineInRange("beltNodeSpacing", 0.25, 0.05, 4.0);
        BELT_SURFACE_CLEARANCE = builder
            .comment("Extra gap the track keeps above anything it climbs over, in blocks, on top of how it already sits on flat ground.")
            .defineInRange("beltSurfaceClearance", 0.15, 0.0, 1.0);
        BELT_MAX_SAG = builder
            .comment("Maximum belt hang, in blocks, so a long run does not droop through the floor.")
            .defineInRange("beltMaxSag", 1.0, 0.0, 8.0);
        BELT_STIFFNESS_RANGE = builder
            .comment("Spread between slack and taut. A taut belt pushes back this many times harder than a neutral one, a fully slack one this many times softer.")
            .defineInRange("beltStiffnessRange", 2.0, 1.0, 20.0);
        BELT_TENSION_STEP = builder
            .comment("Tension change from one click of the alignment lever.")
            .defineInRange("beltTensionStep", 0.1, 0.01, 1.0);
        BELT_LINK_PITCH = builder
            .comment("Length of one track link, in blocks. A loop is always a whole number of links, and slack is the surplus of that length over the taut path.")
            .defineInRange("beltLinkPitch", 0.25, 0.0625, 2.0);
        BELT_LINKS_PER_TEXTURE = builder
            .comment("Links drawn by one pass of the belt texture. The default texture is sixteen rows tall and shows four links.")
            .defineInRange("beltLinksPerTexture", 4, 1, 64);
        BELT_MAX_SLACK_LINKS = builder
            .comment("Links of slack a fully slack loop carries beyond the taut path. The hang follows the lever evenly, so this sets how deep the slackest setting hangs.")
            .defineInRange("beltMaxSlackLinks", 2, 0, 256);
        BELT_PRE_TENSION = builder
            .comment("Length a fully taut loop is fitted short by, in blocks, so it pulls on its wheels instead of merely reaching round them. At zero a taut loop is exactly the length of the path it wraps.")
            .defineInRange("beltPreTension", 0.3, 0.0, 8.0);
        BELT_MASS_PER_BLOCK = builder
            .comment("Mass of one block of track, in kilograms. Runs that are not resting on anything hang from the cogwheels under this weight.")
            .defineInRange("beltMassPerBlock", 0.1, 0.0, 1000.0);
        BELT_TIGHT_SIDE_BIAS = builder
            .comment("Share of its slack a run gives up when the sprocket is pulling into it. At zero the loop holds one tension all the way round.")
            .defineInRange("beltTightSideBias", 0.85, 0.0, 1.0);
        BELT_TIGHT_SIDE_SPEED = builder
            .comment("Chain speed at which the tight side reaches its full bias, in revolutions per minute.")
            .defineInRange("beltTightSideSpeed", 32.0, 1.0, 1024.0);
        BELT_HOLD_ENABLED = builder
            .comment("Let a loop that has run out of length hold its drooping wheels up instead of stretching to follow them.")
            .define("beltHoldEnabled", true);
        BELT_MAX_HOLD = builder
            .comment("Furthest the track may hold one wheel above the ground it would otherwise drop to, in blocks.")
            .defineInRange("beltMaxHold", 2.0, 0.0, 8.0);
        builder.pop();

        builder.comment("Create stress consumed by each cogwheel size while it works as a plain gear. Cogwheels with physics on charge only their share of the vehicle's weight.").push("stress");
        STRESS_IMPACT = perSize(builder, "StressImpact", null, 0.0, 1024.0, new double[]{2.0, 3.0, 4.0, 6.0, 7.0, 8.0});
        WEIGHT_STRESS_IMPACT = builder
            .comment("Stress impact a vehicle's weight puts on its tracks, per kpg of the whole vehicle. It is shared evenly between the vehicle's tracks and powered cogwheels without a track, and spread over the cogwheels each track wraps. Create charges it per rpm like any stress impact, and bigger cogwheels, which turn slower at the same speed, take more of it, so the cost follows how fast the vehicle travels whatever size its cogwheels are. The value is the cost per rpm on small cogwheels. A heavy vehicle needs a stronger engine to run at all. 0 makes weight cost nothing.")
            .defineInRange("weightStressImpact", 0.3, 0.0, 64.0);
        builder.pop();

        builder.comment("Sounds played by the suspension.").push("feedback");
        LANDING_SOUNDS_ENABLED = builder
            .comment("Play an impact sound when a wheel lands.")
            .define("landingSoundsEnabled", true);
        LANDING_SOUND_MIN_FALL_BLOCKS = builder
            .comment("Minimum fall height, in blocks, before a landing sound plays.")
            .defineInRange("landingSoundMinFallBlocks", 2.0, 0.0, 256.0);
        builder.pop();

        builder.comment("Sharing a world with other mods.").push("compatibility");
        TAKE_OVER_WHEEL_MOUNTS = builder
            .comment("Which mod adjusts Aeronautics wheel mounts when Create: Tracks or Create: Tracks+ is installed too. On, the Cog Alignment Lever and the Suspension Tool adjust them and the other mod's wheel mount settings are ignored. Off, the other mod adjusts them and this mod leaves them alone. Both mods keep their saved settings either way. Without the other mod this does nothing.",
                "We tried sharing custody of the wheels. It did not go well.")
            .worldRestart()
            .define("takeOverWheelMounts", true);
        builder.pop();

        SPEC = builder.build();
    }

    public static boolean takesOverWheelMounts() {
        return SPEC.isLoaded() && TAKE_OVER_WHEEL_MOUNTS.get();
    }

    public static boolean isCreateBeltClimbingEnabled() {
        return CREATE_BELT_CLIMBING.get();
    }

    public static boolean isBeltCollisionEnabled() {
        return BELT_COLLISION_ENABLED.get();
    }

    public static boolean isBeltDrapeEnabled() {
        return BELT_DRAPE_ENABLED.get();
    }

    public static double getBeltNodeSpacing() {
        return BELT_NODE_SPACING.get();
    }

    public static double getBeltSurfaceClearance() {
        return BELT_SURFACE_CLEARANCE.get();
    }

    public static double getBeltMaxSag() {
        return BELT_MAX_SAG.get();
    }

    public static double getBeltStiffnessRange() {
        return BELT_STIFFNESS_RANGE.get();
    }

    public static double getBeltTensionStep() {
        return BELT_TENSION_STEP.get();
    }

    public static double getBeltLinkPitch() {
        return BELT_LINK_PITCH.get();
    }

    public static int getBeltLinksPerTexture() {
        return BELT_LINKS_PER_TEXTURE.get();
    }

    public static int getBeltMaxSlackLinks() {
        return BELT_MAX_SLACK_LINKS.get();
    }

    public static double getBeltPreTension() {
        return BELT_PRE_TENSION.get();
    }

    public static double getBeltMassPerBlock() {
        return BELT_MASS_PER_BLOCK.get();
    }

    public static double getBeltTightSideBias() {
        return BELT_TIGHT_SIDE_BIAS.get();
    }

    public static double getBeltTightSideSpeed() {
        return BELT_TIGHT_SIDE_SPEED.get();
    }

    public static boolean isBeltHoldEnabled() {
        return BELT_HOLD_ENABLED.get();
    }

    public static double getBeltMaxHold() {
        return BELT_MAX_HOLD.get();
    }

    public static double getSuspensionSmoothing() {
        return SUSPENSION_SMOOTHING.get();
    }

    public static double getImpulseScale() {
        return IMPULSE_SCALE.get();
    }

    public static double getBumpStopScale() {
        return BUMP_STOP_SCALE.get();
    }

    public static double getMaxSuspensionSpeed() {
        return MAX_SUSPENSION_SPEED.get();
    }

    public static double getTrackMaxImpulseMultiplier() {
        return TRACK_MAX_IMPULSE_MULTIPLIER.get();
    }

    private static Map<CogwheelSize, DoubleValue> perSize(Builder builder, String name, String comment, double min, double[] defaults) {
        return perSize(builder, name, comment, min, 8.0, defaults);
    }

    private static Map<CogwheelSize, DoubleValue> perSize(
        Builder builder, String name, String comment, double min, double max, double[] defaults
    ) {
        Map<CogwheelSize, DoubleValue> values = new EnumMap<>(CogwheelSize.class);
        for (CogwheelSize size : CogwheelSize.values()) {
            if (comment != null && size.ordinal() == 0) {
                builder.comment(comment);
            }
            values.put(size, builder.defineInRange(configName(size) + name, defaults[size.ordinal()], min, max));
        }
        return values;
    }

    private static String configName(CogwheelSize size) {
        String[] words = size.name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder name = new StringBuilder(words[0]);
        for (int i = 1; i < words.length; i++) {
            name.append(Character.toUpperCase(words[i].charAt(0))).append(words[i].substring(1));
        }
        return name.toString();
    }

    public static double trackRadius(CogwheelSize size) {
        return TRACK_RADIUS.get(size).get();
    }

    public static double stressImpact(CogwheelSize size) {
        return STRESS_IMPACT.get(size).get();
    }

    public static double defaultStressImpact(CogwheelSize size) {
        return STRESS_IMPACT.get(size).getDefault();
    }

    public static double getTrackGrip() {
        return TRACK_GRIP.get();
    }

    public static double getSoftGroundPressure() {
        return SOFT_GROUND_PRESSURE.get();
    }

    public static double getSlidingGrip() {
        return SLIDING_GRIP.get();
    }

    public static double getDrivePower() {
        return DRIVE_POWER.get();
    }

    public static double getBareDriveGrip() {
        return BARE_DRIVE_GRIP.get();
    }

    public static double getWaterSpeed() {
        return WATER_SPEED.get();
    }

    public static double getWaterGrip() {
        return WATER_GRIP.get();
    }

    public static double getWeightStressImpact() {
        return WEIGHT_STRESS_IMPACT.get();
    }

    public static double getMaxTurnRate() {
        return MAX_TURN_RATE.get();
    }

    public static double getTractionResponse() {
        return TRACTION_RESPONSE.get();
    }

    public static double getWetSoftGrip() {
        return WET_SOFT_GRIP.get();
    }

    public static double getPivotScrub() {
        return PIVOT_SCRUB.get();
    }

    public static double getRollingResistance() {
        return ROLLING_RESISTANCE.get();
    }

    public static boolean isLandingSoundsEnabled() {
        return LANDING_SOUNDS_ENABLED.get();
    }

    public static double getLandingSoundMinFallBlocks() {
        return LANDING_SOUND_MIN_FALL_BLOCKS.get();
    }

}
