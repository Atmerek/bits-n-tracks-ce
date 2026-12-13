package dev.qwxon.bitsntracks.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntTires;
import dev.qwxon.bitsntracks.index.BitsNTracksBlocks;
import dev.qwxon.bitsntracks.index.BitsNTracksItems;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.ParrotElement;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BntTireScenes {
    private static final int PLATE = 9;
    private static final double FLOOR = 1.0;
    private static final float WHEEL_RPM = -32.0F;
    private static final double DRIVE_DISTANCE = 9.0;
    private static final double TRACK_WIDTH = 4.0;
    private static final int[] WHEEL_ROWS = {2, 4, 6};
    private static final int ORBIT_STEPS = 24;
    private static final Vec3 SEAT = new Vec3(4.5, 4.5, 3.5);
    private static final Vec3 PIVOT = new Vec3(4.5, 2.5, 4.5);

    private BntTireScenes() {
    }

    public static void introduction(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("tire_introduction", "Wrapping cogwheels in tires");
        scene.configureBasePlate(0, 0, PLATE);
        scene.scaleSceneView(0.9F);

        Block wheelBlock = BitsNTracksBlocks.SMALL_FLANGED_COGWHEEL.get();
        Item belt = BitsNTracksItems.INDUSTRIAL_BELT.get();
        ItemStack lever = BitsNTracksItems.COG_ALIGNMENT_LEVER.asStack();
        List<BlockPos> westWheels = new ArrayList<>();
        List<BlockPos> wheels = new ArrayList<>();
        for (int z : WHEEL_ROWS) {
            westWheels.add(util.grid().at(2, 2, z));
            wheels.add(util.grid().at(2, 2, z));
            wheels.add(util.grid().at(6, 2, z));
        }
        BlockPos assembler = util.grid().at(3, 4, 3);
        BlockPos throttle = util.grid().at(4, 4, 5);
        BlockPos forwardLink = util.grid().at(5, 4, 5);
        BlockPos reverseLink = util.grid().at(3, 4, 5);
        BlockPos leftShift = util.grid().at(4, 3, 2);
        BlockPos leftLink = util.grid().at(4, 4, 2);

        List<BlockPos> parts = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, PLATE - 1, 5, PLATE - 1)) {
            if (!builder.getScene().getWorld().getBlockState(pos).isAir()) {
                parts.add(pos.immutable());
            }
        }
        TreeMap<Integer, Selection> rows = BntBobScenes.rowsOf(util, parts);
        Selection whole = BntBobScenes.wholeOf(rows);
        Side left = new Side(util, 2, 3, util.grid().at(3, 3, 2), leftShift);
        Side right = new Side(util, 6, 5, util.grid().at(5, 3, 6), util.grid().at(4, 3, 6));
        Selection centre = util.select().fromTo(3, 3, 3, 5, 3, 5).add(util.select().position(5, 3, 2))
            .add(util.select().position(3, 3, 6)).add(util.select().fromTo(4, 4, 4, 4, 4, 6));

        scene.showBasePlate();
        scene.idle(15);
        ElementLink<WorldSectionElement> rover = scene.world().showIndependentSection(util.select().layer(2), Direction.DOWN);
        scene.idle(8);
        scene.world().showSectionAndMerge(util.select().layer(3), Direction.DOWN, rover);
        scene.idle(8);
        scene.world().showSectionAndMerge(util.select().layer(4), Direction.DOWN, rover);
        scene.world().configureCenterOfRotation(rover, PIVOT);
        scene.idle(20);
        ElementLink<ParrotElement> parrot = scene.special().createBirb(SEAT.add(0.0, 3.5, 0.0), BntBobScenes.Flying::new);
        scene.special().moveParrot(parrot, new Vec3(0.0, -3.5, 0.0), 40);
        scene.idle(40);
        scene.special().changeBirbPose(parrot, BntBobScenes.Perched::new);
        scene.idle(15);

        scene.overlay().showText(110)
            .text("Bob built a small rover. Each wheel is a single physics cogwheel, and a row of Cogwheels on each side links its three wheels")
            .placeNearTarget()
            .pointAt(SEAT.add(0.0, 0.5, 0.0));
        scene.addKeyframe();
        scene.idle(120);

        Vec3 firstFace = util.vector().blockSurface(westWheels.get(0), Direction.WEST);
        scene.overlay().showText(140)
            .text(BntBobScenes.tint(ChatFormatting.GRAY, "Right-click a physics cogwheel twice with a belt to wrap it in a tire"))
            .placeNearTarget()
            .pointAt(firstFace);
        scene.addKeyframe();
        scene.idle(25);
        for (BlockPos wheel : westWheels) {
            Vec3 face = util.vector().blockSurface(wheel, Direction.WEST);
            for (int click = 0; click < 2; click++) {
                scene.overlay().showControls(face, Pointing.RIGHT, 8).rightClick().withItem(new ItemStack(belt));
                scene.idle(12);
            }
            scene.world().modifyBlockEntity(wheel, BntFlangedCogwheelBlockEntity.class, be -> be.setTire(belt));
            scene.effects().indicateSuccess(wheel);
            scene.idle(12);
        }
        for (BlockPos wheel : wheels) {
            scene.world().modifyBlockEntity(wheel, BntFlangedCogwheelBlockEntity.class, be -> be.setTire(belt));
        }
        scene.idle(25);

        scene.overlay().showText(100)
            .text("Tires take Create's belt or the Industrial Belt. The Tank Tread doesn't wrap a single cogwheel");
        scene.idle(110);

        Vec3 middleFace = util.vector().blockSurface(westWheels.get(1), Direction.WEST);
        scene.overlay().showText(100)
            .text(BntBobScenes.tint(ChatFormatting.GRAY, "Right-click a tire with grousers to fit them, just like on a track"))
            .placeNearTarget()
            .pointAt(middleFace);
        scene.addKeyframe();
        scene.idle(25);
        scene.overlay().showControls(middleFace, Pointing.RIGHT, 15).rightClick().withItem(BitsNTracksItems.GROUSER.asStack());
        scene.idle(10);
        int grousers = BntTires.grouserCost(wheelBlock);
        for (BlockPos wheel : wheels) {
            scene.world().modifyBlockEntity(wheel, BntFlangedCogwheelBlockEntity.class, be -> be.bnt$setGrousers(grousers));
        }
        scene.idle(75);

        Vec3 rest = new Vec3(0.0, -(2.5 - BntTires.radius(wheelBlock) - FLOOR), 0.0);
        BntBobScenes.clickAssembler(scene, util, assembler, true);
        scene.world().moveSection(rover, rest, 8);
        scene.special().moveParrot(parrot, rest, 8);
        scene.idle(25);

        Vec3 restFace = middleFace.add(rest);
        scene.overlay().showText(90)
            .text("A tire that is not powered rolls freely, like a plain wheel")
            .placeNearTarget()
            .pointAt(restFace);
        scene.addKeyframe();
        scene.idle(100);

        scene.overlay().showText(120)
            .text(BntBobScenes.tint(ChatFormatting.GRAY, "Shift + right-click it with the Cog Alignment Lever in Physics mode to make it hold the vehicle in place instead"))
            .placeNearTarget()
            .pointAt(restFace);
        scene.idle(30);
        scene.overlay().showControls(restFace, Pointing.RIGHT, 15).rightClick().whileSneaking().withItem(lever);
        scene.idle(100);

        Vec3 throttleSide = util.vector().blockSurface(reverseLink, Direction.WEST).add(rest);
        scene.overlay().showText(110)
            .text("The engine drives a Directional Gearshift, and its two Redstone Links pick forward or reverse")
            .placeNearTarget()
            .pointAt(throttleSide);
        scene.addKeyframe();
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.WHITE, "throttle", box(throttle, rest), 110);
        scene.idle(120);

        AABB body = new AABB(3.0, 3.0, 2.0, 6.0, 4.0, 7.0).move(rest);
        scene.overlay().showText(110)
            .text("Inside the body the drive splits in two, and each half runs through a Gearshift down into one side's Cogwheels")
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(util.grid().at(3, 3, 4), Direction.WEST).add(rest));
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.WHITE, "body", body, 110);
        scene.idle(120);

        Vec3 leftTop = util.vector().topOf(leftLink).add(rest);
        scene.overlay().showText(110)
            .text("A Redstone Link on each Gearshift reverses its side, and with the sides turning opposite ways the rover spins on the spot")
            .placeNearTarget()
            .pointAt(leftTop);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.WHITE, "turn", box(leftShift, rest).minmax(box(leftLink, rest)), 110);
        scene.idle(120);

        signal(scene, forwardLink, true);
        scene.world().modifyBlock(throttle, state -> BntBobScenes.flag(state, "left_powered", true), false);
        signal(scene, leftLink, true);
        scene.world().modifyBlock(leftShift, state -> BntBobScenes.flag(state, "powered", true), false);
        scene.world().setKineticSpeed(centre, WHEEL_RPM);
        right.spin(scene, WHEEL_RPM);
        left.spin(scene, -WHEEL_RPM);
        int step = Math.max(1, (int)Math.round(spinTicks(wheelBlock) / (double)ORBIT_STEPS));
        scene.world().rotateSection(rover, 0.0, 360.0, 0.0, step * ORBIT_STEPS);
        Vec3 arm = new Vec3(SEAT.x - PIVOT.x, 0.0, SEAT.z - PIVOT.z);
        for (int i = 0; i < ORBIT_STEPS; i++) {
            Vec3 from = arm.yRot((float)(2.0 * Math.PI * i / ORBIT_STEPS));
            Vec3 to = arm.yRot((float)(2.0 * Math.PI * (i + 1) / ORBIT_STEPS));
            scene.special().moveParrot(parrot, to.subtract(from), step);
            scene.idle(step);
        }
        scene.idle(10);

        signal(scene, leftLink, false);
        scene.world().modifyBlock(leftShift, state -> BntBobScenes.flag(state, "powered", false), false);
        left.spin(scene, WHEEL_RPM);
        scene.special().changeBirbPose(parrot, BntBobScenes.Cheering::new);
        scene.overlay().showText(110)
            .text("Bind the four links to a Linked Controller, and Bob can drive and steer from his seat");
        scene.idle(5);
        int ticks = driveTicks(wheelBlock);
        scene.addInstruction(new BntBobScenes.Departure(rover, parrot, whole, rows, (int)SEAT.z, ticks, DRIVE_DISTANCE));
        scene.idle(Math.max(ticks + BntBobScenes.FADE_TICKS, 110));
        scene.markAsFinished();
    }

    private record Side(Selection wheels, Selection evenGears, Selection oddGears, Selection drive) {
        Side(SceneBuildingUtil util, int wheelX, int gearX, BlockPos feed, BlockPos shift) {
            this(util.select().position(wheelX, 2, 2).add(util.select().position(wheelX, 2, 4)).add(util.select().position(wheelX, 2, 6)),
                util.select().position(gearX, 2, 2).add(util.select().position(gearX, 2, 4)).add(util.select().position(gearX, 2, 6)),
                util.select().position(gearX, 2, 3).add(util.select().position(gearX, 2, 5)),
                util.select().position(feed).add(util.select().position(shift)));
        }

        void spin(CreateSceneBuilder scene, float rpm) {
            scene.world().setKineticSpeed(wheels, rpm);
            scene.world().setKineticSpeed(evenGears, rpm);
            scene.world().setKineticSpeed(oddGears, -rpm);
            scene.world().setKineticSpeed(drive, -rpm);
        }
    }

    private static void signal(CreateSceneBuilder scene, BlockPos link, boolean on) {
        scene.world().modifyBlock(link, state -> BntBobScenes.flag(state, "powered", on), false);
    }

    private static AABB box(BlockPos pos, Vec3 rest) {
        return new AABB(pos).move(rest);
    }

    private static double groundSpeed(Block wheel) {
        return Math.abs(WHEEL_RPM) / 60.0 * 2.0 * Math.PI * BntTires.radius(wheel);
    }

    private static int driveTicks(Block wheel) {
        return (int)Math.round(DRIVE_DISTANCE / groundSpeed(wheel) * 20.0);
    }

    private static int spinTicks(Block wheel) {
        double turnRate = 2.0 * groundSpeed(wheel) / TRACK_WIDTH;
        return (int)Math.round(2.0 * Math.PI / turnRate * 20.0);
    }
}
