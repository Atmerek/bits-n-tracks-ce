package dev.qwxon.bitsntracks.content;

import com.simibubi.create.foundation.item.ItemDescription;
import dev.qwxon.bitsntracks.compat.BntDriveBySable;
import net.createmod.catnip.lang.FontHelper.Palette;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

public final class BntCogwheelTooltip extends ItemDescription.Modifier {
    private static final String KEY = "bits_n_tracks.flanged_cogwheel.tooltip";

    public BntCogwheelTooltip(Item item, Palette palette) {
        super(item, palette);
    }

    public static boolean covers(Item item) {
        return item instanceof BlockItem blockItem && blockItem.getBlock() instanceof BntFlangedCogwheelBlock;
    }

    @Override
    public void modify(ItemTooltipEvent context) {
        if (this.checkLocale()) {
            this.description = build(this.palette);
        }
        if (this.description != null) {
            context.getToolTip().addAll(1, this.description.getCurrentLines());
        }
    }

    private static ItemDescription build(Palette palette) {
        if (!ItemDescription.canFillBuilder(KEY + ".summary")) {
            return null;
        }
        ItemDescription.Builder builder = new ItemDescription.Builder(palette);
        ItemDescription.fillBuilder(builder, KEY);
        if (BntDriveBySable.loaded() && I18n.exists(KEY + ".cable.condition")) {
            builder.addBehaviour(I18n.get(KEY + ".cable.condition"), I18n.get(KEY + ".cable.behaviour"));
        }
        return builder.build();
    }
}
