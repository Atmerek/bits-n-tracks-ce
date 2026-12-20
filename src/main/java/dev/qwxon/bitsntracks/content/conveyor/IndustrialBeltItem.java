package dev.qwxon.bitsntracks.content.conveyor;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public class IndustrialBeltItem extends Item {
    public IndustrialBeltItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        boolean started = context.getItemInHand().has(AllDataComponents.BELT_FIRST_SHAFT);
        if (player == null || !started && (player.isShiftKeyDown() || !BeltConnectorItem.validateAxis(context.getLevel(), context.getClickedPos()))) {
            return InteractionResult.PASS;
        }
        InteractionResult result = BntConveyors.asIndustrial(() -> AllItems.BELT_CONNECTOR.get().useOn(context));
        if (result.consumesAction() && !context.getLevel().isClientSide) {
            player.getCooldowns().addCooldown(this, 5);
        }
        return result;
    }
}
