package dev.qwxon.bitsntracks.content;

import com.simibubi.create.AllItems;
import dev.qwxon.bitsntracks.access.BntWheelMountAccess;
import dev.qwxon.bitsntracks.index.BitsNTracksItems;
import dev.qwxon.bitsntracks.interaction.BntReach;
import dev.qwxon.bitsntracks.physics.BntPhysicsTuning;
import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;

@EventBusSubscriber
public final class BntMountOwnership {
    private static final String RIVAL = "tracks";
    private static final boolean CONTESTED = ModList.get().isLoaded(RIVAL);
    private static final ResourceLocation SUSPENSION_KEY = ResourceLocation.fromNamespaceAndPath(RIVAL, "suspension_key");

    private BntMountOwnership() {
    }

    public static boolean takesOver() {
        return CONTESTED && BntPhysicsTuning.takesOverWheelMounts();
    }

    public static boolean standsDown() {
        return CONTESTED && !BntPhysicsTuning.takesOverWheelMounts();
    }

    public static boolean active(BlockEntity be) {
        Level level = be.getLevel();
        return !standsDown() || level != null && level.isClientSide && level instanceof PonderLevel;
    }

    public static boolean invisible(BlockState state) {
        return state.getRenderShape() == RenderShape.INVISIBLE;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRightClickBlock(RightClickBlock event) {
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        if (!CONTESTED || !(level.getBlockEntity(pos) instanceof BntWheelMountAccess)) {
            return;
        }
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (standsDown()) {
            if (stack.is(BitsNTracksItems.COG_ALIGNMENT_LEVER.get()) || stack.is(BitsNTracksItems.SUSPENSION_TOOL.get())) {
                refuse(event, "bits_n_tracks.wheel_mounts.stand_down");
            }
            return;
        }
        if (BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(SUSPENSION_KEY)) {
            refuse(event, "bits_n_tracks.wheel_mounts.take_over");
            return;
        }
        BlockState state = level.getBlockState(pos);
        Direction face = event.getHitVec().getDirection();
        boolean top = face == Direction.UP;
        if (!player.isShiftKeyDown() || !top && face != BntWheelMounts.facing(state) || top && invisible(state)) {
            return;
        }
        BlockHitResult below = event.getHitVec().withDirection(Direction.DOWN);
        InteractionHand hand = event.getHand();
        if (AllItems.WRENCH.isIn(stack)) {
            finish(event, BntReach.block(level, player, pos) ? stack.useOn(new UseOnContext(player, hand, below)) : InteractionResult.FAIL);
        } else if (player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty()) {
            finish(event, top || !BntReach.block(level, player, pos)
                ? InteractionResult.PASS
                : state.useItemOn(stack, level, player, hand, below).result());
        }
    }

    private static void finish(RightClickBlock event, InteractionResult result) {
        event.setCanceled(true);
        event.setCancellationResult(result);
    }

    private static void refuse(RightClickBlock event, String key) {
        if (!event.getLevel().isClientSide) {
            String rival = ModList.get().getModContainerById(RIVAL).map(mod -> mod.getModInfo().getDisplayName()).orElse(RIVAL);
            event.getEntity().displayClientMessage(Component.translatable(key, rival), true);
        }
        finish(event, InteractionResult.FAIL);
    }
}
