package dev.qwxon.bitsntracks.content.conveyor;

import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltHelper;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import com.simibubi.create.content.kinetics.belt.transport.BeltInventory;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.logistics.box.PackageItem;
import dev.qwxon.bitsntracks.access.BntBeltInventoryAccess;
import dev.qwxon.bitsntracks.access.BntConveyorAccess;
import dev.qwxon.bitsntracks.index.BitsNTracksItems;
import java.util.List;
import java.util.function.IntPredicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.jetbrains.annotations.Nullable;

public final class BntConveyors {
    public static final float SPACING = 0.5F;
    public static final float PACKAGE_SPACING = 1.0F;
    public static final int LENGTH_FACTOR = 2;
    private static final double LIFTED_ITEM_CENTRE = 0.21875;
    private static final ThreadLocal<Boolean> PLACING = ThreadLocal.withInitial(() -> false);

    private BntConveyors() {
    }

    public static <T> T asIndustrial(Supplier<T> action) {
        boolean before = PLACING.get();
        PLACING.set(true);
        try {
            return action.get();
        } finally {
            PLACING.set(before);
        }
    }

    public static boolean isPlacingIndustrial() {
        return PLACING.get();
    }

    public static boolean isIndustrial(@Nullable BlockEntity be) {
        return be instanceof BntConveyorAccess belt && belt.bnt$isIndustrial();
    }

    public static boolean isIndustrial(BlockGetter level, BlockPos pos) {
        return isIndustrial(level.getBlockEntity(pos));
    }

    public static boolean isFedByIndustrial(BeltBlockEntity controller, int segment, Direction movement) {
        return movement == controller.getMovementFacing()
            && isIndustrial(controller.getLevel(), BeltHelper.getPositionForOffset(controller, segment).relative(movement.getOpposite()));
    }

    public static boolean isVertical(BlockState state) {
        return AllBlocks.BELT.has(state) && state.getValue(BeltBlock.SLOPE) == BeltSlope.VERTICAL;
    }

    public static boolean isElevator(@Nullable BlockEntity be) {
        return isIndustrial(be) && isVertical(be.getBlockState());
    }

    public static boolean lifts(@Nullable BlockEntity be) {
        return be instanceof BntConveyorAccess belt && belt.bnt$lifts() && isElevator(be);
    }

    public static float spacing(@Nullable TransportedItemStack first, @Nullable TransportedItemStack second) {
        return isPackage(first) || isPackage(second) ? PACKAGE_SPACING : SPACING;
    }

    @Nullable
    public static TransportedItemStack aimedItem(BeltInventory inventory, BeltBlockEntity belt, Vec3 hit, float centre, float reach) {
        Vec3 aim = hit.subtract(Vec3.atCenterOf(belt.getBlockPos()));
        BeltBlockEntity controller = belt.getControllerBE();
        boolean lifted = lifts(controller);
        double middle = lifted ? BntLift.height(controller, centre) - LIFTED_ITEM_CENTRE : centre;
        double along = middle + (lifted
            ? aim.y
            : aim.dot(Vec3.atLowerCornerOf(belt.getBlockState().getValue(BeltBlock.HORIZONTAL_FACING).getNormal())));
        TransportedItemStack aimed = null;
        double closest = Double.MAX_VALUE;
        for (TransportedItemStack item : inventory.getTransportedItems()) {
            double position = lifted ? BntLift.height(controller, item.beltPosition) : item.beltPosition;
            double distance = Math.abs(position - along);
            if (Math.abs(position - middle) < reach && distance < closest && !((BntBeltInventoryAccess) inventory).bnt$isTaken(item)) {
                closest = distance;
                aimed = item;
            }
        }
        return aimed;
    }

    private static boolean isPackage(@Nullable TransportedItemStack stack) {
        return stack != null && PackageItem.isPackage(stack.stack);
    }

    public static boolean isConnector(ItemStack stack, boolean industrial) {
        return industrial ? stack.is(BitsNTracksItems.INDUSTRIAL_BELT.get()) : AllItems.BELT_CONNECTOR.isIn(stack);
    }

    public static ItemStack connector(boolean industrial) {
        return industrial ? BitsNTracksItems.INDUSTRIAL_BELT.asStack() : AllItems.BELT_CONNECTOR.asStack();
    }

    public static int cleatTotal(@Nullable BlockEntity be) {
        return be instanceof BntConveyorAccess belt ? belt.bnt$cleatTotal() : 0;
    }

    public static void mark(LevelAccessor level, BlockPos start) {
        for (BlockPos pos : BeltBlock.getBeltChain(level, start)) {
            if (BeltHelper.getSegmentBE(level, pos) instanceof BntConveyorAccess belt) {
                belt.bnt$setIndustrial(true);
            }
        }
    }

    public static void unify(LevelAccessor level, List<BlockPos> chain) {
        if (chain.isEmpty()) {
            return;
        }
        boolean industrial = false;
        int cleats = 0;
        for (BlockPos pos : chain) {
            BeltBlockEntity belt = BeltHelper.getSegmentBE(level, pos);
            industrial |= isIndustrial(belt);
            if (belt instanceof BntConveyorAccess access && access.bnt$hasCleats()) {
                cleats++;
            }
        }
        boolean lifts = industrial && cleats == chain.size() && isVertical(level.getBlockState(chain.getFirst()));
        for (BlockPos pos : chain) {
            BeltBlockEntity belt = BeltHelper.getSegmentBE(level, pos);
            if (belt instanceof BntConveyorAccess access) {
                access.bnt$setIndustrial(industrial);
                access.bnt$setCleatTotal(cleats);
                if (access.bnt$lifts() != lifts) {
                    access.bnt$setLifts(lifts);
                    belt.invalidateItemHandler();
                }
            }
        }
        if (industrial && isVertical(level.getBlockState(chain.getFirst()))) {
            carryOver(level, chain);
        }
    }

    private static void carryOver(LevelAccessor level, List<BlockPos> chain) {
        BeltBlockEntity start = BeltHelper.getSegmentBE(level, chain.getFirst());
        BeltBlockEntity end = BeltHelper.getSegmentBE(level, chain.getLast());
        if (start == null || end == null || start == end || start.isController() || !end.isController()) {
            return;
        }
        BeltInventory from = end.getInventory();
        start.setController(chain.getFirst());
        BeltInventory to = start.getInventory();
        to.read(from.write(level.registryAccess()), level.registryAccess());
        ((BntBeltInventoryAccess) to).bnt$turnOver(chain.size());
        from.getTransportedItems().clear();
        ((BntConveyorAccess) start).bnt$lift().copy(((BntConveyorAccess) end).bnt$lift());
    }

    public static void settle(BeltBlockEntity belt) {
        if (isElevator(belt)) {
            ((BntBeltInventoryAccess) belt.getInventory()).bnt$applyPending();
        }
    }

    public static boolean setCleats(Level level, BlockPos start, boolean cleats) {
        return setCleats(level, start, segment -> cleats);
    }

    public static boolean setCleats(Level level, BlockPos start, IntPredicate fitted) {
        List<BlockPos> chain = BeltBlock.getBeltChain(level, start);
        boolean changed = false;
        int segment = 0;
        for (BlockPos pos : chain) {
            boolean cleats = fitted.test(segment++);
            if (BeltHelper.getSegmentBE(level, pos) instanceof BntConveyorAccess access && access.bnt$hasCleats() != cleats) {
                access.bnt$setCleats(cleats);
                changed = true;
            }
        }
        if (!changed) {
            return false;
        }
        unify(level, chain);
        for (BlockPos pos : chain) {
            BeltBlockEntity belt = BeltHelper.getSegmentBE(level, pos);
            if (belt != null) {
                belt.notifyUpdate();
            }
        }
        return true;
    }

    @Nullable
    public static ItemInteractionResult fitCleats(Level level, BlockPos pos, Player player, ItemStack held) {
        BeltBlockEntity controller = BeltHelper.getControllerBE(level, pos);
        if (!held.is(BitsNTracksItems.GROUSER.get()) || !isElevator(controller)) {
            return null;
        }
        int missing = controller.beltLength - cleatTotal(controller);
        if (missing <= 0) {
            return null;
        }
        if (!player.hasInfiniteMaterials() && !ChainConveyorBlockEntity.getChainsFromInventory(player, held, missing, true)) {
            return ItemInteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            if (!player.hasInfiniteMaterials()) {
                ChainConveyorBlockEntity.getChainsFromInventory(player, held, missing, false);
            }
            setCleats(level, controller.getBlockPos(), true);
            level.playSound(null, pos, SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return ItemInteractionResult.SUCCESS;
    }

    public static boolean stripCleats(Level level, BlockPos pos, Player player) {
        BeltBlockEntity controller = BeltHelper.getControllerBE(level, pos);
        int count = cleatTotal(controller);
        if (count == 0) {
            return false;
        }
        if (!level.isClientSide) {
            if (lifts(controller)) {
                settle(controller);
                controller.getInventory().ejectAll();
            }
            setCleats(level, controller.getBlockPos(), false);
            if (!player.isCreative()) {
                player.getInventory().placeItemBackInInventory(BitsNTracksItems.GROUSER.asStack(count));
            }
            level.playSound(null, pos, SoundEvents.NETHERITE_BLOCK_HIT, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return true;
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, AllBlockEntityTypes.BELT.get(),
            (belt, side) -> lifts(belt) ? ((BntConveyorAccess) belt).bnt$itemHandler() : null);
    }
}
