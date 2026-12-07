package dev.qwxon.bitsntracks.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.qwxon.bitsntracks.access.BntWheelMountAccess;
import dev.qwxon.bitsntracks.content.BntMountPart;
import dev.qwxon.bitsntracks.index.BitsNTracksItems;
import dev.qwxon.bitsntracks.physics.BntTuning;
import java.util.List;
import java.util.function.Consumer;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

public final class BntWheelMountScenes {
    private static final int STEP_TICKS = 10;
    private static final int OFFSET_STEPS = 4;
    private static final float STEP = 1.0F / 16.0F;

    private BntWheelMountScenes() {
    }

    public static void tuning(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("wheel_mount_tuning", "Tuning wheel mounts");
        scene.configureBasePlate(0, 0, 9);

        ItemStack lever = BitsNTracksItems.COG_ALIGNMENT_LEVER.asStack();
        ItemStack tool = BitsNTracksItems.SUSPENSION_TOOL.asStack();
        BlockPos first = util.grid().at(3, 3, 2);
        List<BlockPos> mounts = List.of(first, util.grid().at(5, 3, 2), util.grid().at(3, 3, 6), util.grid().at(5, 3, 6));
        Vec3 top = util.vector().topOf(first);

        scene.showBasePlate();
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(4, 1, 4, 4, 2, 4), Direction.UP);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(3, 3, 2, 5, 4, 6), Direction.DOWN);
        scene.idle(25);

        scene.overlay().showText(90)
            .text("The Cog Alignment Lever and the Suspension Tool also work on wheel mounts");
        scene.idle(100);

        scene.overlay().showText(140)
            .text(BntBobScenes.tint(ChatFormatting.GRAY, "In Offset mode, right-click a wheel mount to select it, Shift + scroll to pick a direction, and scroll to move its wheel up to two blocks"))
            .placeNearTarget()
            .pointAt(top);
        scene.addKeyframe();
        scene.idle(20);
        scene.overlay().showControls(top, Pointing.DOWN, 15).rightClick().withItem(lever);
        scene.idle(10);
        scene.overlay().showOutline(PonderPalette.WHITE, "mount", util.select().position(first), 110);
        scene.idle(20);
        scene.overlay().showControls(top, Pointing.DOWN, 15).scroll().whileSneaking().withItem(lever);
        scene.idle(25);
        for (int step = 1; step <= OFFSET_STEPS; step++) {
            scene.overlay().showControls(top, Pointing.DOWN, 10).scroll().withItem(lever);
            scene.idle(STEP_TICKS / 2);
            float out = step * STEP;
            apply(scene, List.of(first), mount -> mount.bnt$setWheelOffset(out, 0.0F, 0.0F));
            scene.idle(STEP_TICKS);
        }
        scene.idle(30);

        scene.overlay().showText(110)
            .text("Ctrl + left-click switches the lever to " + ChatFormatting.GOLD + "Per-track" + ChatFormatting.RESET
                + ", which on wheel mounts means every mount of the vehicle")
            .placeNearTarget()
            .pointAt(top);
        scene.addKeyframe();
        scene.idle(30);
        scene.overlay().showControls(top, Pointing.DOWN, 15).leftClick().whileCTRL().withItem(lever);
        scene.idle(25);
        for (int step = 1; step <= OFFSET_STEPS; step++) {
            scene.overlay().showControls(top, Pointing.DOWN, 10).scroll().withItem(lever);
            scene.idle(STEP_TICKS / 2);
            float out = step * STEP;
            apply(scene, mounts.subList(1, mounts.size()), mount -> mount.bnt$setWheelOffset(out, 0.0F, 0.0F));
            scene.idle(STEP_TICKS);
        }
        scene.idle(50);

        scene.overlay().showText(90)
            .text(BntBobScenes.tint(ChatFormatting.GRAY, "In Visibility mode, Shift + scroll picks the housing, arm or spring, and right-click hides or shows it"))
            .placeNearTarget()
            .pointAt(top);
        scene.addKeyframe();
        scene.idle(30);
        scene.overlay().showControls(top, Pointing.DOWN, 15).rightClick().withItem(lever);
        scene.idle(10);
        apply(scene, mounts, mount -> mount.bnt$setHiddenParts(BntMountPart.SPRING.bit()));
        scene.idle(70);

        scene.overlay().showText(90)
            .text(BntBobScenes.tint(ChatFormatting.GRAY, "Reset mode, right-clicked twice, puts the wheels, hidden parts and tuning back"))
            .placeNearTarget()
            .pointAt(top);
        scene.addKeyframe();
        scene.idle(30);
        scene.overlay().showControls(top, Pointing.DOWN, 10).rightClick().withItem(lever);
        scene.idle(15);
        scene.overlay().showControls(top, Pointing.DOWN, 10).rightClick().withItem(lever);
        scene.idle(10);
        apply(scene, mounts, mount -> {
            mount.bnt$setWheelOffset(0.0F, 0.0F, 0.0F);
            mount.bnt$setHiddenParts(0);
        });
        scene.idle(60);

        scene.overlay().showText(130)
            .text("The Suspension Tool sets a wheel mount's " + ChatFormatting.YELLOW + "Stiffness" + ChatFormatting.RESET + ", "
                + ChatFormatting.YELLOW + "Damping" + ChatFormatting.RESET + ", " + ChatFormatting.YELLOW + "Travel" + ChatFormatting.RESET
                + " and " + ChatFormatting.YELLOW + "Grip" + ChatFormatting.RESET + ", here Travel, which is how far the wheel can drop")
            .placeNearTarget()
            .pointAt(top);
        scene.addKeyframe();
        scene.idle(30);
        scene.overlay().showControls(top, Pointing.DOWN, 15).rightClick().withItem(tool);
        scene.idle(20);
        for (int level = BntTuning.DEFAULT + 1; level <= BntTuning.MAX - 2; level++) {
            scene.overlay().showControls(top, Pointing.DOWN, 8).scroll().withItem(tool);
            int travel = level;
            apply(scene, mounts, mount -> mount.bnt$setMountTuning(BntTuning.TRAVEL, travel));
            scene.idle(STEP_TICKS);
        }
        scene.idle(70);
        scene.markAsFinished();
    }

    private static void apply(CreateSceneBuilder scene, List<BlockPos> mounts, Consumer<BntWheelMountAccess> change) {
        for (BlockPos pos : mounts) {
            scene.world().modifyBlockEntity(pos, BlockEntity.class, be -> {
                if (be instanceof BntWheelMountAccess mount) {
                    change.accept(mount);
                }
            });
        }
    }
}
