package dev.qwxon.bitsntracks.client.ponder;

import com.simibubi.create.AllItems;
import dev.qwxon.bitsntracks.index.BitsNTracksBlocks;
import dev.qwxon.bitsntracks.index.BitsNTracksItems;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public final class BntPonderScenes {
    private static final ResourceLocation WHEEL_MOUNT = ResourceLocation.fromNamespaceAndPath("offroad", "wheel_mount");

    private BntPonderScenes() {
    }

    public static void register(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.forComponents(
                BitsNTracksBlocks.TINY_FLANGED_COGWHEEL.getId(),
                BitsNTracksBlocks.INTERMEDIATE_FLANGED_COGWHEEL.getId(),
                BitsNTracksBlocks.SMALL_FLANGED_COGWHEEL.getId(),
                BitsNTracksBlocks.MEDIUM_FLANGED_COGWHEEL.getId(),
                BitsNTracksBlocks.MEDIUM_LARGE_FLANGED_COGWHEEL.getId(),
                BitsNTracksBlocks.LARGE_FLANGED_COGWHEEL.getId(),
                BitsNTracksBlocks.INDUSTRIAL_TINY_FLANGED_COGWHEEL.getId(),
                BitsNTracksBlocks.INTERMEDIATE_INDUSTRIAL_FLANGED_COGWHEEL.getId(),
                BitsNTracksBlocks.INDUSTRIAL_FLANGED_COGWHEEL.getId(),
                BitsNTracksBlocks.MEDIUM_INDUSTRIAL_FLANGED_COGWHEEL.getId(),
                BitsNTracksBlocks.MEDIUM_LARGE_INDUSTRIAL_FLANGED_COGWHEEL.getId(),
                BitsNTracksBlocks.LARGE_INDUSTRIAL_FLANGED_COGWHEEL.getId())
            .addStoryBoard("flanged_cogwheel/introduction", BntFlangedCogwheelScenes::introduction)
            .addStoryBoard("flanged_cogwheel/powering", BntFlangedCogwheelScenes::powering)
            .addStoryBoard("flanged_cogwheel/braking", BntFlangedCogwheelScenes::braking)
            .addStoryBoard("tire/rover", BntTireScenes::introduction)
            .addStoryBoard("track/introduction", BntFlangedCogwheelScenes::dyeing)
            .addStoryBoard("bob", BntBobScenes::collisions)
            .addStoryBoard("bob", BntBobScenes::rolling);

        helper.forComponents(
                BitsNTracksItems.TANK_TREAD.getId(),
                BitsNTracksItems.INDUSTRIAL_BELT.getId(),
                AllItems.BELT_CONNECTOR.getId())
            .addStoryBoard("track/introduction", BntFlangedCogwheelScenes::tracks)
            .addStoryBoard("track/introduction", BntFlangedCogwheelScenes::grousers)
            .addStoryBoard("tire/rover", BntTireScenes::introduction)
            .addStoryBoard("flanged_cogwheel/braking", BntFlangedCogwheelScenes::braking)
            .addStoryBoard("bob", BntBobScenes::rolling)
            .addStoryBoard("track/introduction", BntFlangedCogwheelScenes::dyeing);

        helper.forComponents(BitsNTracksItems.INDUSTRIAL_BELT.getId())
            .addStoryBoard("conveyor/transport", BntConveyorScenes::transport)
            .addStoryBoard("conveyor/lift", BntConveyorScenes::lift);

        helper.forComponents(BitsNTracksItems.GROUSER.getId())
            .addStoryBoard("track/introduction", BntFlangedCogwheelScenes::grousers)
            .addStoryBoard("tire/rover", BntTireScenes::introduction)
            .addStoryBoard("conveyor/lift", BntConveyorScenes::lift);

        helper.forComponents(BitsNTracksItems.COG_ALIGNMENT_LEVER.getId())
            .addStoryBoard("bob", BntBobScenes::collisions)
            .addStoryBoard("bob", BntBobScenes::rolling)
            .addStoryBoard("bob", BntBobScenes::customizing)
            .addStoryBoard("bob", BntBobScenes::shaping)
            .addStoryBoard("bob", BntBobScenes::tension)
            .addStoryBoard("bob_obstacle", BntSuspensionScenes::singleArm)
            .addStoryBoard("bob_bogie", BntSuspensionScenes::bogie)
            .addStoryBoard("bob_bogie", BntSuspensionScenes::pivot)
            .addStoryBoard("wheel_mount/tuning", BntWheelMountScenes::tuning)
            .addStoryBoard("wheel_mount/tuning", BntWheelMountScenes::size);

        helper.forComponents(WHEEL_MOUNT)
            .addStoryBoard("wheel_mount/tuning", BntWheelMountScenes::tuning)
            .addStoryBoard("wheel_mount/tuning", BntWheelMountScenes::size);

        helper.forComponents(BitsNTracksItems.SUSPENSION_PIECE.getId())
            .addStoryBoard("bob_obstacle", BntSuspensionScenes::singleArm)
            .addStoryBoard("bob_bogie", BntSuspensionScenes::bogie)
            .addStoryBoard("bob_bogie", BntSuspensionScenes::pivot)
            .addStoryBoard("suspension_controller/bob", BntControllerScenes::riding);

        helper.forComponents(BitsNTracksItems.SUSPENSION_TOOL.getId())
            .addStoryBoard("bob_bogie", BntSuspensionScenes::configuring)
            .addStoryBoard("wheel_mount/tuning", BntWheelMountScenes::tuning);

        helper.forComponents(BitsNTracksBlocks.SUSPENSION_CONTROLLER.getId())
            .addStoryBoard("suspension_controller/bob", BntControllerScenes::riding);
    }
}
