package dev.qwxon.bitsntracks.client;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.qwxon.bitsntracks.BitsNTracks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class BntWheelMountModels {
    public static final PartialModel ROD = PartialModel.of(BitsNTracks.asResource("block/wheel_mount_rod"));
    public static final PartialModel TUBE_CAPS = PartialModel.of(BitsNTracks.asResource("block/wheel_mount_tube_caps"));

    private BntWheelMountModels() {
    }

    public static void init() {
    }
}
