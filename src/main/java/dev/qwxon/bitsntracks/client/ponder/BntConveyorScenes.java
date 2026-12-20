package dev.qwxon.bitsntracks.client.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import com.simibubi.create.content.logistics.funnel.FunnelBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.qwxon.bitsntracks.content.conveyor.BntConveyors;
import dev.qwxon.bitsntracks.index.BitsNTracksItems;
import java.util.Optional;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class BntConveyorScenes {
    private static final int PLATE = 6;
    private static final float RPM = -32.0F;
    private static final int PLAIN_PULSE = 16;
    private static final int PACKED_PULSE = 8;
    private static final float UNLOAD_AT = 1.49F;
    private static final Item[] CARGO = {Items.IRON_INGOT, Items.COPPER_BLOCK, Items.GOLD_INGOT, Items.OAK_LOG};

    private BntConveyorScenes() {
    }

    public static void transport(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("industrial_conveyor", "Using Industrial Belts as Conveyors");
        scene.configureBasePlate(0, 0, PLATE);
        scene.scaleSceneView(1.35F);
        scene.setSceneOffsetY(-0.5F);

        BlockPos plainStart = util.grid().at(0, 1, 1);
        BlockPos start = util.grid().at(0, 1, 3);
        BlockPos end = util.grid().at(4, 1, 3);
        Selection belt = util.select().fromTo(start, end);
        Vec3 middle = util.vector().topOf(2, 1, 3).subtract(0.0, 0.1875, 0.0);
        Vec3 side = util.vector().topOf(1, 1, 3).subtract(0.0, 0.1875, 0.0);
        BlockState shaft = AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Direction.Axis.Z);
        scene.world().setBlocks(belt, Blocks.AIR.defaultBlockState(), false);
        scene.world().setBlock(start, shaft, false);
        scene.world().setBlock(end, shaft, false);
        scene.world().setKineticSpeed(util.select().position(start), RPM);

        scene.showBasePlate();
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(0, 0, 6, 1, 1, 6).add(util.select().fromTo(0, 1, 2, 0, 1, 5)).add(belt), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(0, 1, 1, 4, 1, 1), Direction.SOUTH);
        scene.world().showSection(util.select().position(5, 1, 1).add(util.select().position(5, 1, 3)), Direction.WEST);
        scene.idle(20);
        caption(scene, "Besides driving vehicles, Industrial Belts can also carry items", side, 80);

        scene.addKeyframe();
        for (BlockPos pos : new BlockPos[] {start, end}) {
            scene.overlay().showControls(util.vector().topOf(pos), Pointing.DOWN, 15).rightClick().withItem(BitsNTracksItems.INDUSTRIAL_BELT.asStack());
            scene.idle(20);
        }
        for (int x = start.getX(); x <= end.getX(); x++) {
            scene.world().restoreBlocks(util.select().position(x, start.getY(), start.getZ()));
        }
        scene.effects().indicateSuccess(start);
        scene.effects().indicateSuccess(end);
        scene.idle(15);
        caption(scene, "They join two shafts just like a Mechanical Belt, and reach twice as far", side, 80);

        scene.overlay().showText(130)
            .text("An Industrial Belt packs two stacks into every block, so it moves twice as much at the same speed")
            .placeNearTarget()
            .pointAt(side);
        scene.addKeyframe();
        for (int pulse = 0; pulse < 24; pulse++) {
            scene.world().createItemOnBeltLike(start, Direction.DOWN, cargo(pulse));
            if (pulse % (PLAIN_PULSE / PACKED_PULSE) == 0) {
                scene.world().createItemOnBeltLike(plainStart, Direction.DOWN, cargo(pulse));
            }
            scene.idle(PACKED_PULSE);
        }
        scene.idle(10);

        scene.addKeyframe();
        scene.overlay().showControls(middle.add(0.0, 0.25, 0.0), Pointing.DOWN, 20).rightClick().withItem(new ItemStack(Items.ORANGE_DYE));
        scene.idle(10);
        for (int x = start.getX(); x <= end.getX(); x++) {
            scene.world().modifyBlockEntity(start.east(x), BeltBlockEntity.class, be -> be.color = Optional.of(DyeColor.ORANGE));
        }
        scene.idle(20);
        caption(scene, "Dyes, funnels and machines work with it as usual", side, 80);
        scene.markAsFinished();
    }

    public static void lift(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("industrial_lift", "Lifting Items with an Industrial Belt");
        scene.configureBasePlate(0, 0, PLATE);
        scene.scaleSceneView(1.05F);
        scene.setSceneOffsetY(-1.5F);

        BlockPos feed = util.grid().at(0, 1, 2);
        BlockPos bottom = util.grid().at(2, 1, 2);
        BlockPos exit = util.grid().at(4, 4, 2);
        BlockPos funnel = exit.above();
        Vec3 rising = util.vector().blockSurface(util.grid().at(2, 3, 2), Direction.WEST);

        scene.showBasePlate();
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(2, 0, 6, 3, 1, 6).add(util.select().fromTo(1, 1, 3, 2, 1, 5)), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(2, 1, 2, 2, 4, 2), Direction.SOUTH);
        scene.idle(20);
        caption(scene, "An Industrial Belt can also carry items straight up", rising, 70);

        scene.addKeyframe();
        caption(scene, "It needs grousers for that, one for every block. A bare vertical belt carries nothing", rising, 90);
        scene.overlay().showControls(rising, Pointing.LEFT, 25).rightClick().withItem(BitsNTracksItems.GROUSER.asStack());
        scene.idle(15);
        scene.world().modifyBlockEntity(bottom, BeltBlockEntity.class, be -> BntConveyors.setCleats(be.getLevel(), be.getBlockPos(), true));
        scene.effects().indicateSuccess(bottom);
        scene.idle(25);

        scene.world().showSection(util.select().fromTo(0, 1, 2, 1, 1, 2), Direction.EAST);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(5, 1, 2, 5, 5, 2), Direction.WEST);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(2, 4, 3, 3, 4, 3).add(util.select().fromTo(3, 4, 2, 4, 5, 2)), Direction.DOWN);
        scene.idle(15);

        scene.addKeyframe();
        int pulse = feed(scene, feed, exit, funnel, 0, 8);
        scene.overlay().showText(90)
            .text("Items ride up on the grousers, over the top, and leave on the other side")
            .placeNearTarget()
            .pointAt(rising);
        pulse = feed(scene, feed, exit, funnel, pulse, 14);
        scene.overlay().showText(100)
            .text("Belts, funnels and hoppers can load it at any height. Loose items only need to touch the rising side")
            .placeNearTarget()
            .pointAt(rising);
        pulse = feed(scene, feed, exit, funnel, pulse, 15);
        scene.addKeyframe();
        scene.overlay().showText(100)
            .text("Items always go up, whichever way the shafts turn. The direction picks the side they rise on")
            .placeNearTarget()
            .pointAt(util.vector().topOf(2, 4, 2));
        feed(scene, feed, exit, funnel, pulse, 16);
        scene.markAsFinished();
    }

    private static int feed(CreateSceneBuilder scene, BlockPos feed, BlockPos exit, BlockPos funnel, int from, int pulses) {
        for (int i = 0; i < pulses; i++) {
            scene.world().createItemOnBeltLike(feed, Direction.DOWN, cargo(from + i));
            scene.world().modifyBlockEntity(exit, BeltBlockEntity.class, be -> unload(be, funnel));
            scene.idle(PACKED_PULSE);
        }
        return from + pulses;
    }

    private static void unload(BeltBlockEntity exit, BlockPos funnel) {
        BeltBlockEntity controller = exit.getControllerBE();
        if (controller != null && controller.getInventory().getTransportedItems().removeIf(item -> item.beltPosition >= UNLOAD_AT)
            && exit.getLevel().getBlockEntity(funnel) instanceof FunnelBlockEntity be) {
            be.flap(true);
        }
    }

    private static ItemStack cargo(int pulse) {
        return new ItemStack(CARGO[pulse / 2 % CARGO.length], 16);
    }

    private static void caption(CreateSceneBuilder scene, String text, Vec3 target, int ticks) {
        scene.overlay().showText(ticks).text(text).placeNearTarget().pointAt(target);
        scene.idle(ticks + 10);
    }
}
