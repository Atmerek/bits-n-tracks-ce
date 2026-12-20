package dev.qwxon.bitsntracks.client;

import com.simibubi.create.Create;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.qwxon.bitsntracks.BitsNTracks;
import java.util.EnumMap;
import java.util.Map;
import net.createmod.catnip.render.SpriteShiftEntry;
import net.createmod.catnip.render.SpriteShifter;
import net.minecraft.world.item.DyeColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

@OnlyIn(Dist.CLIENT)
public final class BntConveyorModels {
    public static final PartialModel CLEAT = PartialModel.of(BitsNTracks.asResource("block/conveyor_cleat"));
    private static final Sprites PLAIN = new Sprites("");
    private static final Map<DyeColor, Sprites> DYED = new EnumMap<>(DyeColor.class);

    static {
        for (DyeColor color : DyeColor.values()) {
            DYED.put(color, new Sprites(color.getSerializedName() + "_"));
        }
    }

    private record Sprites(SpriteShiftEntry top, SpriteShiftEntry bottom, SpriteShiftEntry diagonal) {
        private Sprites(String prefix) {
            this(shift("belt", prefix + "scroll"), shift("belt_offset", prefix + "scroll"), shift("belt_diagonal", prefix + "diagonal_scroll"));
        }

        private static SpriteShiftEntry shift(String from, String to) {
            return SpriteShifter.get(Create.asResource("block/" + from), BitsNTracks.asResource("block/industrial_conveyor/" + to));
        }
    }

    private BntConveyorModels() {
    }

    public static void init() {
    }

    public static SpriteShiftEntry sprite(@Nullable DyeColor color, boolean diagonal, boolean bottom) {
        Sprites sprites = color == null ? PLAIN : DYED.get(color);
        return diagonal ? sprites.diagonal : bottom ? sprites.bottom : sprites.top;
    }
}
