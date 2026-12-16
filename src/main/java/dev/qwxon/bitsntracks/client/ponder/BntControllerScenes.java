package dev.qwxon.bitsntracks.client.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.redstone.analogLever.AnalogLeverBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.qwxon.bitsntracks.access.KineticBlockEntityPhysicsAccess;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntBeltLinks;
import dev.qwxon.bitsntracks.content.suspension.BntSuspensionControllerBlockEntity;
import dev.qwxon.bitsntracks.content.suspension.BntSuspensionControllerBlockEntity.Channel;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.ParrotElement;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

public final class BntControllerScenes {
    private static final float ENGINE_RPM = 32.0F;
    private static final float FACE_TURN = 195.0F;
    private static final float SIDE_TURN = -40.0F;
    private static final float TILT = 5.0F;
    private static final double ZOOM = 2.4;
    private static final int NEUTRAL = BntSuspensionControllerBlockEntity.NEUTRAL_SETTING;
    private static final int HIGHEST = BntSuspensionControllerBlockEntity.DEFAULT_HEIGHT;
    private static final int RAISED = 15;
    private static final int LOWERED = 2;
    private static final int DRAG_TICKS = 4;
    private static final int LEVER_TICKS = 5;
    private static final BlockPos CONTROLLER = new BlockPos(5, 4, 3);
    private static final BlockPos ENGINE = new BlockPos(5, 3, 4);
    private static final BlockPos GEARBOX = new BlockPos(5, 3, 3);
    private static final BlockPos PITCH_LEVER = new BlockPos(6, 4, 3);
    private static final BlockPos ROLL_LEVER = new BlockPos(4, 4, 3);

    private BntControllerScenes() {
    }

    public static void riding(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("suspension_controller_riding", "Adjusting the ride with the Suspension Controller");
        scene.configureBasePlate(0, 0, 9);
        scene.scaleSceneView(0.9F);

        double rest = BntBobScenes.restingDrop();
        Vec3 resting = new Vec3(0.0, -rest, 0.0);
        BlockPos assembler = util.grid().at(4, 5, 7);
        Vec3 front = new Vec3(5.5, 4.5, 4.0).add(resting);
        Vec3 engineTop = new Vec3(5.5, 4.0, 4.5).add(resting);
        Vec3 pitchSide = new Vec3(6.2, 4.6, 3.5).add(resting);
        Vec3 rollSide = new Vec3(4.5, 4.4, 3.5).add(resting);

        BntBobRig rig = new BntBobRig(util, BntBobScenes.SEAT, rest);
        Selection whole = BntBobScenes.wholeOf(BntBobScenes.rowsOf(util, BntBobScenes.blocksOfBob(builder)));
        Selection levers = util.select().position(PITCH_LEVER).add(util.select().position(ROLL_LEVER));
        scene.world().setBlocks(levers, Blocks.AIR.defaultBlockState(), false);
        ElementLink<WorldSectionElement> plate = scene.world().showIndependentSectionImmediately(util.select().fromTo(0, 0, 0, 8, 0, 8));
        ElementLink<WorldSectionElement> bob = scene.world().showIndependentSectionImmediately(whole);
        ElementLink<ParrotElement> parrot = scene.special().createBirb(BntBobScenes.SEAT, BntBobScenes.Perched::new);
        rig.bind(bob, plate, parrot);
        scene.world().modifyBlockEntity(assembler, BlockEntity.class, be -> BntBobScenes.flickLever(be, true));
        scene.addInstruction(rig.driver());
        for (int z = 3; z <= 6; z++) {
            for (int x : new int[]{2, 6}) {
                BlockPos wheel = util.grid().at(x, 2, z);
                int facing = x == 2 ? 1 : -1;
                scene.world().modifyBlockEntity(wheel, KineticBlockEntity.class, be -> mount(be, facing));
                scene.addInstruction(rig.suspend(wheel));
            }
        }
        for (int x : new int[]{2, 6}) {
            scene.world().modifyBlockEntity(util.grid().at(x, 3, 2), KineticBlockEntity.class, BntControllerScenes::fitBelt);
        }
        scene.addInstruction(rig.control(CONTROLLER));
        scene.addInstruction(rig.settle());
        scene.idle(20);

        BntBobScenes.caption(scene, "With a Suspension Controller, Bob can raise, lower and tilt the whole vehicle", 80);

        scene.addInstruction(BntPonderCamera.glide(front, ZOOM, TILT, FACE_TURN, 40));
        scene.idle(50);
        scene.overlay().showText(90)
            .text("Place it with the sliders facing the driver, so its back points to the front of the vehicle")
            .placeNearTarget()
            .pointAt(front);
        scene.addKeyframe();
        scene.idle(100);

        scene.overlay().showText(90)
            .text(BntBobScenes.tint(ChatFormatting.GRAY, "Hold right-click on a slider and drag it to set the Ride Height, Pitch or Roll"))
            .placeNearTarget()
            .pointAt(slider(Channel.HEIGHT, HIGHEST).add(resting));
        scene.idle(25);
        drag(scene, Channel.HEIGHT, HIGHEST, LOWERED, resting);
        scene.idle(25);

        scene.overlay().showText(110)
            .text("It needs rotation from above or below to move the suspension, and adjusts faster the faster it turns")
            .placeNearTarget()
            .pointAt(engineTop);
        scene.addKeyframe();
        scene.idle(40);
        scene.overlay().showControls(engineTop, Pointing.DOWN, 20).rightClick().withItem(new ItemStack(Items.COAL));
        scene.idle(10);
        scene.world().modifyBlock(ENGINE, state -> BntBobScenes.flag(state, "lit", true), false);
        scene.world().setKineticSpeed(util.select().position(ENGINE).add(util.select().position(GEARBOX)), -ENGINE_RPM);
        scene.world().setKineticSpeed(util.select().position(CONTROLLER), ENGINE_RPM);
        scene.addInstruction(BntPonderCamera.glideHome(0.0F, SIDE_TURN, 40));
        scene.idle(110);

        drag(scene, Channel.HEIGHT, LOWERED, HIGHEST, resting);
        scene.overlay().showText(120)
            .text("It holds its position without rotation, and only uses stress while it adjusts or carries the vehicle");
        scene.idle(150);

        scene.overlay().showText(150)
            .text("Pitch lifts the front or the back, and Roll lifts one side");
        drag(scene, Channel.PITCH, NEUTRAL, RAISED, resting);
        scene.idle(90);
        drag(scene, Channel.PITCH, RAISED, NEUTRAL, resting);
        drag(scene, Channel.ROLL, NEUTRAL, RAISED, resting);
        scene.idle(100);
        drag(scene, Channel.ROLL, RAISED, NEUTRAL, resting);
        scene.idle(50);

        scene.addInstruction(BntPonderCamera.glide(front, ZOOM, 0.0F, -SIDE_TURN, 40));
        scene.idle(45);
        scene.overlay().showText(180)
            .text("A redstone signal takes over a slider: Pitch from the driver's right, Roll from the left and Ride Height from behind the controller");
        scene.addKeyframe();
        scene.idle(40);
        place(scene, util, PITCH_LEVER, Channel.PITCH, pitchSide);
        scene.idle(15);
        turn(scene, util, PITCH_LEVER, Channel.PITCH, pitchSide, 0, BntSuspensionControllerBlockEntity.NEUTRAL);
        scene.idle(5);
        scene.addInstruction(BntPonderCamera.glide(front, ZOOM, 0.0F, -FACE_TURN, 50));
        scene.idle(55);
        place(scene, util, ROLL_LEVER, Channel.ROLL, rollSide);
        scene.idle(15);
        turn(scene, util, ROLL_LEVER, Channel.ROLL, rollSide, 0, BntSuspensionControllerBlockEntity.NEUTRAL);
        scene.idle(20);

        scene.addInstruction(BntPonderCamera.glideHome(-TILT, 0.0F, 40));
        scene.idle(45);
        scene.overlay().showText(120)
            .text("Signal 8 is neutral, while 0 and 15 move that slider all the way to either end");
        scene.idle(10);
        turn(scene, util, ROLL_LEVER, Channel.ROLL, rollSide, BntSuspensionControllerBlockEntity.NEUTRAL, 15);
        scene.idle(80);
        turn(scene, util, ROLL_LEVER, Channel.ROLL, rollSide, 15, BntSuspensionControllerBlockEntity.NEUTRAL);
        turn(scene, util, PITCH_LEVER, Channel.PITCH, pitchSide, BntSuspensionControllerBlockEntity.NEUTRAL, 0);
        scene.idle(80);
        turn(scene, util, PITCH_LEVER, Channel.PITCH, pitchSide, 0, BntSuspensionControllerBlockEntity.NEUTRAL);
        scene.idle(60);

        scene.overlay().showText(90)
            .text("Only cogwheels with a Suspension Piece follow the controller")
            .placeNearTarget()
            .pointAt(new Vec3(2.0, 2.5, 4.5).add(resting));
        scene.addKeyframe();
        scene.idle(100);
        scene.markAsFinished();
    }

    private static Vec3 slider(Channel channel, int setting) {
        double height = (setting - NEUTRAL) / (double)NEUTRAL * BntSuspensionControllerBlockEntity.SLIDER_TRAVEL_PX / 16.0;
        return new Vec3(5.5 - channel.sliderOffset / 16.0, 4.5 + height, 4.0);
    }

    private static void drag(CreateSceneBuilder scene, Channel channel, int from, int to, Vec3 resting) {
        int step = Integer.signum(to - from);
        scene.overlay().showControls(slider(channel, from).add(resting), Pointing.DOWN, Math.abs(to - from) * DRAG_TICKS + 10).rightClick();
        scene.idle(8);
        for (int setting = from + step; setting != to + step; setting += step) {
            int moved = setting;
            scene.world().modifyBlockEntity(CONTROLLER, BntSuspensionControllerBlockEntity.class, be -> be.setSetting(channel, moved));
            scene.idle(DRAG_TICKS);
        }
    }

    private static void place(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos lever, Channel channel, Vec3 at) {
        scene.overlay().showControls(at, Pointing.DOWN, 20).rightClick().withItem(AllBlocks.ANALOG_LEVER.asStack());
        scene.idle(8);
        scene.world().restoreBlocks(util.select().position(lever));
        wire(scene, channel, 0);
    }

    private static void turn(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos lever, Channel channel, Vec3 at, int from, int to) {
        int step = Integer.signum(to - from);
        scene.overlay().showControls(at, Pointing.DOWN, Math.abs(to - from) * LEVER_TICKS + 5).rightClick();
        for (int signal = from + step; signal != to + step; signal += step) {
            int power = signal;
            scene.world().modifyBlockEntityNBT(util.select().position(lever), AnalogLeverBlockEntity.class, nbt -> nbt.putInt("State", power));
            wire(scene, channel, power);
            scene.idle(LEVER_TICKS);
        }
    }

    private static void wire(CreateSceneBuilder scene, Channel channel, int signal) {
        scene.world().modifyBlockEntity(CONTROLLER, BntSuspensionControllerBlockEntity.class, be -> be.wire(channel, signal));
    }

    private static void fitBelt(KineticBlockEntity be) {
        if (be instanceof KineticBlockEntityPhysicsAccess access) {
            access.bnt$setBeltFit(BntBeltLinks.fitLength(be.getLevel(), be.getBlockPos()));
        }
    }

    private static void mount(KineticBlockEntity be, int facing) {
        if (be instanceof KineticBlockEntityPhysicsAccess access) {
            access.bnt$setSuspension(1, facing);
        }
    }
}
