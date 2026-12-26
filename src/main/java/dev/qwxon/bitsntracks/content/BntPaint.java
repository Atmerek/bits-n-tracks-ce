package dev.qwxon.bitsntracks.content;

import dev.qwxon.bitsntracks.interaction.BntReach;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

public final class BntPaint {
    public static final int NONE = -1;
    private static final int RGB = 0xFFFFFF;

    private BntPaint() {
    }

    public static int dye(ItemStack stack) {
        DyeColor colour = DyeColor.getColor(stack);
        return colour == null ? NONE : colour.getTextureDiffuseColor() & RGB;
    }

    public static boolean washes(ItemStack stack) {
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        return stack.is(Items.POTION) && contents != null && contents.is(Potions.WATER);
    }

    public static int of(ItemStack stack) {
        DyedItemColor colour = stack.get(DataComponents.DYED_COLOR);
        return colour == null ? NONE : colour.rgb() & RGB;
    }

    public static boolean handles(ItemStack stack) {
        return dye(stack) != NONE || washes(stack);
    }

    public static int colour(ItemStack stack) {
        return washes(stack) ? NONE : dye(stack);
    }

    public static ItemInteractionResult apply(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (!(level.getBlockEntity(pos) instanceof BntFlangedCogwheelBlockEntity cogwheel)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        int colour = colour(stack);
        if (cogwheel.paint() == colour) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (!BntReach.block(level, player, pos)) {
            return ItemInteractionResult.CONSUME;
        }
        cogwheel.setPaint(colour);
        BlockPos partnerPos = BntCogwheelPairing.partnerPos(level, pos);
        if (partnerPos != null && level.getBlockEntity(partnerPos) instanceof BntFlangedCogwheelBlockEntity partner) {
            partner.setPaint(colour);
        }
        spend(stack, level, pos, player, hand);
        return ItemInteractionResult.SUCCESS;
    }

    public static void spend(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand) {
        boolean washing = washes(stack);
        level.playSound(null, pos, washing ? SoundEvents.BOTTLE_EMPTY : SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        if (!player.hasInfiniteMaterials()) {
            if (washing) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
            } else {
                stack.shrink(1);
            }
        }
    }
}
