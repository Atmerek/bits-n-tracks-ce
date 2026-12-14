package dev.qwxon.bitsntracks.client;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.qwxon.bitsntracks.BitsNTracks;
import dev.qwxon.bitsntracks.content.suspension.BntSuspensionControllerBlockEntity.Channel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class BntSuspensionControllerModels {
    public static final PartialModel SLIDER = PartialModel.of(BitsNTracks.asResource("block/suspension_controller/slider"));
    private static final PartialModel MARK_HEIGHT = PartialModel.of(BitsNTracks.asResource("block/suspension_controller/mark_height"));
    private static final PartialModel MARK_PITCH = PartialModel.of(BitsNTracks.asResource("block/suspension_controller/mark_pitch"));
    private static final PartialModel MARK_ROLL = PartialModel.of(BitsNTracks.asResource("block/suspension_controller/mark_roll"));

    private BntSuspensionControllerModels() {
    }

    public static PartialModel mark(Channel channel) {
        return switch (channel) {
            case HEIGHT -> MARK_HEIGHT;
            case PITCH -> MARK_PITCH;
            case ROLL -> MARK_ROLL;
        };
    }

    public static void init() {
    }
}
