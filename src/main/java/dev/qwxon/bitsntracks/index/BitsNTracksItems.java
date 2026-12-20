package dev.qwxon.bitsntracks.index;

import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import com.tterrag.registrate.util.entry.ItemEntry;
import dev.qwxon.bitsntracks.BitsNTracks;
import dev.qwxon.bitsntracks.content.CogAlignmentLeverItem;
import dev.qwxon.bitsntracks.content.SuspensionToolItem;
import dev.qwxon.bitsntracks.content.conveyor.IndustrialBeltItem;
import dev.qwxon.bitsntracks.content.suspension.BntSuspensionPieceItem;
import net.minecraft.world.item.Item;

public class BitsNTracksItems {
    public static final ItemEntry<IndustrialBeltItem> INDUSTRIAL_BELT = BitsNTracks.REGISTRATE
        .item("industrial_belt", IndustrialBeltItem::new)
        .register();
    public static final ItemEntry<Item> TANK_TREAD = BitsNTracks.REGISTRATE.item("tank_tread", Item::new).register();
    public static final ItemEntry<Item> GROUSER = BitsNTracks.REGISTRATE.item("grouser", Item::new).register();
    public static final ItemEntry<CogAlignmentLeverItem> COG_ALIGNMENT_LEVER = BitsNTracks.REGISTRATE
        .item("cog_alignment_lever", CogAlignmentLeverItem::new)
        .properties(properties -> properties.stacksTo(1))
        .register();
    public static final ItemEntry<SuspensionToolItem> SUSPENSION_TOOL = BitsNTracks.REGISTRATE
        .item("suspension_tool", SuspensionToolItem::new)
        .properties(properties -> properties.stacksTo(1))
        .register();

    public static final ItemEntry<BntSuspensionPieceItem> SUSPENSION_PIECE = BitsNTracks.REGISTRATE
        .item("suspension_piece", BntSuspensionPieceItem::new)
        .register();

    public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_ATMEREK_HEAD = BitsNTracks.REGISTRATE
        .item("incomplete_atmerek_head", SequencedAssemblyItem::new)
        .register();

    public static void init() {
    }
}
