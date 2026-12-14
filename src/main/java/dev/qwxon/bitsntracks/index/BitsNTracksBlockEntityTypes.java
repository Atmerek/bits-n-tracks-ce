package dev.qwxon.bitsntracks.index;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import dev.qwxon.bitsntracks.BitsNTracks;
import dev.qwxon.bitsntracks.client.flywheel.BntCogwheelVisual;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import dev.qwxon.bitsntracks.content.BntHeadBlockEntity;
import dev.qwxon.bitsntracks.content.BntHeadRenderer;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelRenderer;
import dev.qwxon.bitsntracks.content.suspension.BntSuspensionControllerBlockEntity;
import dev.qwxon.bitsntracks.content.suspension.BntSuspensionControllerRenderer;

public class BitsNTracksBlockEntityTypes {
    public static final BlockEntityEntry<KineticBlockEntity> HIDDEN_COGWHEEL = BitsNTracks.REGISTRATE
        .blockEntity("hidden_cogwheel", KineticBlockEntity::new)
        .validBlocks(
            BitsNTracksBlocks.TINY_HIDDEN_FLANGED_COGWHEEL,
            BitsNTracksBlocks.SMALL_HIDDEN_FLANGED_COGWHEEL,
            BitsNTracksBlocks.MEDIUM_HIDDEN_FLANGED_COGWHEEL,
            BitsNTracksBlocks.LARGE_HIDDEN_FLANGED_COGWHEEL
        )
        .register();
    public static final BlockEntityEntry<BntFlangedCogwheelBlockEntity> SIMPLE_KINETIC = BitsNTracks.REGISTRATE
        .blockEntity("bnt_flanged_cogwheel", BntFlangedCogwheelBlockEntity::new)
        .visual(() -> BntCogwheelVisual::new, true)
        .validBlocks(
            BitsNTracksBlocks.TINY_FLANGED_COGWHEEL,
            BitsNTracksBlocks.INTERMEDIATE_FLANGED_COGWHEEL,
            BitsNTracksBlocks.INDUSTRIAL_TINY_FLANGED_COGWHEEL,
            BitsNTracksBlocks.INTERMEDIATE_INDUSTRIAL_FLANGED_COGWHEEL,
            BitsNTracksBlocks.SMALL_FLANGED_COGWHEEL,
            BitsNTracksBlocks.MEDIUM_FLANGED_COGWHEEL,
            BitsNTracksBlocks.MEDIUM_LARGE_FLANGED_COGWHEEL,
            BitsNTracksBlocks.LARGE_FLANGED_COGWHEEL,
            BitsNTracksBlocks.LARGE_INDUSTRIAL_FLANGED_COGWHEEL,
            BitsNTracksBlocks.MEDIUM_LARGE_INDUSTRIAL_FLANGED_COGWHEEL,
            BitsNTracksBlocks.MEDIUM_INDUSTRIAL_FLANGED_COGWHEEL,
            BitsNTracksBlocks.INDUSTRIAL_FLANGED_COGWHEEL
        )
        .renderer(() -> BntFlangedCogwheelRenderer::new)
        .register();
    public static final BlockEntityEntry<BntSuspensionControllerBlockEntity> SUSPENSION_CONTROLLER = BitsNTracks.REGISTRATE
        .blockEntity("suspension_controller", BntSuspensionControllerBlockEntity::new)
        .visual(() -> SingleAxisRotatingVisual::shaft, true)
        .validBlocks(BitsNTracksBlocks.SUSPENSION_CONTROLLER)
        .renderer(() -> BntSuspensionControllerRenderer::new)
        .register();
    public static final BlockEntityEntry<BntHeadBlockEntity> HEAD = BitsNTracks.REGISTRATE
        .blockEntity("head", BntHeadBlockEntity::new)
        .validBlocks(
            BitsNTracksBlocks.QWXONN_HEAD,
            BitsNTracksBlocks.ATMEREK_HEAD,
            BitsNTracksBlocks.CUBESTER_HEAD,
            BitsNTracksBlocks.ALESRR_HEAD,
            BitsNTracksBlocks.TRANSLATORS_HEAD,
            BitsNTracksBlocks.SPECIAL_THANKS_HEAD
        )
        .renderer(() -> BntHeadRenderer::new)
        .register();

    public static void init() {
    }
}
