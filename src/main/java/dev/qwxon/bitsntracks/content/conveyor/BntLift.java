package dev.qwxon.bitsntracks.content.conveyor;

import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltHelper;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.belt.transport.BeltInventory;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.item.ItemHelper;
import com.simibubi.create.foundation.utility.BlockHelper;
import com.simibubi.create.foundation.utility.ServerSpeedProvider;
import dev.qwxon.bitsntracks.access.BntBeltInventoryAccess;
import dev.qwxon.bitsntracks.access.BntConveyorAccess;
import dev.qwxon.bitsntracks.client.BntLiftBelts;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;

public final class BntLift {
    public static final float CLEAT_PITCH = 0.5F;
    public static final float SPEED_DIVISOR = 504.0F;
    private static final float TEXTURE_PERIOD = 1.0F;
    private static final float BLOCKED_LIMIT = -0.5F;
    private static final float OPEN_LIMIT = 0.5F;
    private static final float DRIFT_DECAY = 0.15F;
    private static final float HALT_SHARE = 0.5F;
    private static final float TOLERANCE = 0.001F;
    private static final double ITEM_OUT = 0.5;
    private static final double EJECT_OUT = 0.75;
    private static final double EJECT_HEIGHT = 0.85;
    private static final double PICKUP_OUT = 0.25;

    private enum Ending {
        INSERT(OPEN_LIMIT),
        BLOCKED(BLOCKED_LIMIT),
        EJECT(OPEN_LIMIT);

        private final float limit;

        Ending(float limit) {
            this.limit = limit;
        }
    }

    private BntLift() {
    }

    public static BntLiftState stateOf(BeltBlockEntity belt) {
        return ((BntConveyorAccess) belt).bnt$lift();
    }

    public static Direction rise(BeltBlockEntity belt) {
        Direction.Axis shaft = belt.getBlockState().getValue(BeltBlock.HORIZONTAL_FACING).getClockWise().getAxis();
        Direction rise = shaft == Direction.Axis.X ? Direction.NORTH : Direction.EAST;
        float spin = belt.getSpeed() == 0.0F ? stateOf(belt).spin : belt.getSpeed();
        return spin < 0.0F ? rise.getOpposite() : rise;
    }

    public static boolean startsAtBottom(BeltBlockEntity belt) {
        return belt.getBlockState().getValue(BeltBlock.HORIZONTAL_FACING).getAxisDirection() == Direction.AxisDirection.POSITIVE;
    }

    public static float height(BeltBlockEntity controller, float beltPosition) {
        return startsAtBottom(controller) ? beltPosition : controller.beltLength - beltPosition;
    }

    public static float stepOf(BeltBlockEntity belt) {
        return Math.abs(belt.getSpeed()) / SPEED_DIVISOR;
    }

    public static BlockPos positionAt(BeltBlockEntity controller, int offset) {
        return controller.getBlockPos().above(startsAtBottom(controller) ? offset : -offset);
    }

    public static BlockPos bottom(BeltBlockEntity controller) {
        return startsAtBottom(controller) ? controller.getBlockPos() : controller.getBlockPos().below(controller.beltLength - 1);
    }

    public static Vec3 vectorAt(BeltBlockEntity controller, float beltPosition) {
        float height = height(controller, beltPosition);
        Vec3 side = Vec3.atLowerCornerOf(rise(controller).getNormal()).scale(height > controller.beltLength ? 0.0 : ITEM_OUT);
        return Vec3.atBottomCenterOf(bottom(controller)).add(side.x, Math.min(height, controller.beltLength), side.z);
    }

    public static void keepShown(BeltBlockEntity belt, float shownPhase) {
        BntLiftState state = stateOf(belt);
        float drift = Mth.positiveModulo(shownPhase - state.phase + CLEAT_PITCH / 2.0F, CLEAT_PITCH) - CLEAT_PITCH / 2.0F;
        state.drift = drift;
        state.phase = wrap(state.phase + drift);
        float offset = startsAtBottom(belt) ? drift : -drift;
        for (TransportedItemStack item : belt.getInventory().getTransportedItems()) {
            item.beltPosition += offset;
            item.prevBeltPosition += offset;
        }
    }

    public static void tick(BeltInventory inventory, BeltBlockEntity belt) {
        BntBeltInventoryAccess access = (BntBeltInventoryAccess) inventory;
        BntLiftState state = stateOf(belt);
        access.bnt$ageLeaving();
        boolean reordered = access.bnt$orderBy(startsAtBottom(belt));
        if (access.bnt$applyPending() || reordered) {
            belt.notifyUpdate();
        }
        if (belt.getSpeed() == 0.0F) {
            return;
        }

        Level level = belt.getLevel();
        boolean client = level.isClientSide && !belt.isVirtual();
        int spin = belt.getSpeed() > 0.0F ? 1 : -1;
        if (state.spin != spin) {
            if (state.spin != 0) {
                state.phase = wrap(CLEAT_PITCH - state.phase);
            }
            state.spin = spin;
        }

        List<TransportedItemStack> items = inventory.getTransportedItems();
        items.removeIf(item -> item.stack.isEmpty());
        float step = client ? stepOf(belt) * ServerSpeedProvider.get() : stepOf(belt);
        float moved = client && state.stalled ? 0.0F : step;
        float limit = Float.MAX_VALUE;
        Ending ending = null;
        while (!items.isEmpty()) {
            TransportedItemStack front = items.getFirst();
            float height = height(belt, front.beltPosition);
            if (height + moved < belt.beltLength + BLOCKED_LIMIT) {
                break;
            }
            ending = ending == null ? ending(level, belt) : ending;
            limit = belt.beltLength + ending.limit;
            if (height + moved < limit || client && ending != Ending.BLOCKED) {
                break;
            }
            if (client || !leave(inventory, belt, front, ending)) {
                moved = Math.max(0.0F, limit - height);
                break;
            }
            items.removeFirst();
        }
        boolean halted = moved < step * HALT_SHARE;

        float shift = moved;
        if (client) {
            float correction = Math.abs(state.drift) < TOLERANCE ? state.drift : state.drift * DRIFT_DECAY;
            state.drift -= correction;
            shift -= correction;
        }
        float phase = state.phase;
        state.phase = wrap(phase + shift);
        state.moved = shift;

        TransportedItemStack ahead = null;
        for (TransportedItemStack item : items) {
            item.prevBeltPosition = item.beltPosition;
            item.prevSideOffset = item.sideOffset;
            float height = height(belt, item.beltPosition);
            float movement = shift <= 0.0F ? shift : Math.max(0.0F, shift - gapToCleat(height, phase));
            if (ahead == null) {
                movement = Math.min(movement, Math.max(0.0F, limit - height));
            } else if (movement > 0.0F) {
                movement = Math.clamp(height(belt, ahead.beltPosition) - BntConveyors.spacing(item, ahead) - height, 0.0F, movement);
            }
            item.beltPosition = height(belt, height + movement);
            ahead = item;
        }

        if (client) {
            BntLiftBelts.follow(belt, halted);
        } else if (state.stalled != halted) {
            state.stalled = halted;
            belt.notifyUpdate();
        }
    }

    private static float gapToCleat(float height, float phase) {
        float offset = height - phase;
        return offset - Mth.floor(offset / CLEAT_PITCH + TOLERANCE) * CLEAT_PITCH;
    }

    public static float wrap(float phase) {
        return Mth.positiveModulo(phase, TEXTURE_PERIOD);
    }

    private static BlockPos exit(BeltBlockEntity belt) {
        return bottom(belt).above(belt.beltLength - 1).relative(rise(belt).getOpposite());
    }

    private static Ending ending(Level level, BeltBlockEntity belt) {
        BlockPos exit = exit(belt);
        if (!level.isLoaded(exit)) {
            return Ending.BLOCKED;
        }
        if (BlockEntityBehaviour.get(level, exit, DirectBeltInputBehaviour.TYPE) != null) {
            return Ending.INSERT;
        }
        return BlockHelper.hasBlockSolidSide(level.getBlockState(exit), level, exit, rise(belt)) ? Ending.BLOCKED : Ending.EJECT;
    }

    private static boolean leave(BeltInventory inventory, BeltBlockEntity belt, TransportedItemStack item, Ending ending) {
        if (ending == Ending.BLOCKED) {
            return false;
        }
        if (ending == Ending.EJECT) {
            eject(belt, item.stack);
            belt.notifyUpdate();
            return true;
        }
        Direction out = rise(belt).getOpposite();
        DirectBeltInputBehaviour input = BlockEntityBehaviour.get(belt.getLevel(), exit(belt), DirectBeltInputBehaviour.TYPE);
        if (input == null || !input.canInsertFromSide(out)) {
            return false;
        }
        ItemStack remainder = input.handleInsertion(item, out, false);
        if (ItemStack.matches(remainder, item.stack)) {
            return false;
        }
        item.stack = remainder;
        if (remainder.isEmpty()) {
            item.prevBeltPosition = item.beltPosition;
            item.beltPosition = height(belt, belt.beltLength + ending.limit);
            ((BntBeltInventoryAccess) inventory).bnt$setLeaving(item);
        }
        belt.notifyUpdate();
        return remainder.isEmpty();
    }

    private static void eject(BeltBlockEntity belt, ItemStack stack) {
        Level level = belt.getLevel();
        Vec3 out = Vec3.atLowerCornerOf(rise(belt).getOpposite().getNormal());
        Vec3 from = Vec3.atBottomCenterOf(bottom(belt).above(belt.beltLength - 1)).add(out.scale(EJECT_OUT)).add(0.0, EJECT_HEIGHT, 0.0);
        ItemEntity entity = new ItemEntity(level, from.x, from.y, from.z, stack);
        entity.setDeltaMovement(out.scale(Math.max(stepOf(belt), 0.125F)).add(0.0, 0.125, 0.0));
        entity.setDefaultPickUpDelay();
        entity.hurtMarked = true;
        level.addFreshEntity(entity);
    }

    private static float slot(BeltBlockEntity controller, int segment) {
        float phase = stateOf(controller).phase;
        float centre = height(controller, segment + 0.5F);
        float slot = phase + Math.round((centre - phase) / CLEAT_PITCH) * CLEAT_PITCH;
        return slot > controller.beltLength - CLEAT_PITCH ? slot - CLEAT_PITCH : slot;
    }

    public static void place(BeltBlockEntity controller, TransportedItemStack stack) {
        stack.beltPosition = height(controller, slot(controller, stack.insertedAt));
        stack.prevBeltPosition = stack.beltPosition;
        stack.prevSideOffset = stack.sideOffset;
    }

    public static boolean hasRoom(BeltInventory inventory, BeltBlockEntity controller, int segment) {
        if (controller.beltLength == 0) {
            return false;
        }
        float slot = slot(controller, segment);
        return isClear(controller, inventory.getTransportedItems(), slot)
            && isClear(controller, ((BntBeltInventoryAccess) inventory).bnt$pending(), slot);
    }

    private static boolean isClear(BeltBlockEntity controller, List<TransportedItemStack> items, float slot) {
        for (TransportedItemStack item : items) {
            if (Math.abs(height(controller, item.beltPosition) - slot) < BntConveyors.spacing(item, null) - TOLERANCE) {
                return false;
            }
        }
        return true;
    }

    public static boolean accepts(BeltBlockEntity belt, Direction movement) {
        return belt.getSpeed() != 0.0F && movement.getAxis().isHorizontal() && movement != rise(belt);
    }

    public static boolean isOccupied(BeltBlockEntity belt, Direction movement) {
        BeltBlockEntity controller = belt.getControllerBE();
        return controller == null || !accepts(belt, movement) || !hasRoom(controller.getInventory(), controller, belt.index);
    }

    public static ItemStack insert(BeltBlockEntity belt, TransportedItemStack item, Direction movement, boolean simulate) {
        if (isOccupied(belt, movement)) {
            return item.stack;
        }
        if (!simulate) {
            BeltBlockEntity controller = belt.getControllerBE();
            TransportedItemStack copy = item.copy();
            copy.insertedAt = belt.index;
            copy.insertedFrom = movement;
            controller.getInventory().addItem(copy);
            controller.setChanged();
            controller.sendData();
        }
        return ItemStack.EMPTY;
    }

    public static void collect(Level level, BlockPos pos, Entity entity) {
        BeltBlockEntity belt = BeltHelper.getSegmentBE(level, pos);
        if (!BntConveyors.lifts(belt) || belt.getSpeed() == 0.0F) {
            return;
        }
        ItemStack stack = ItemHelper.fromItemEntity(entity);
        if (stack.isEmpty()) {
            return;
        }
        Vec3 centre = Vec3.atCenterOf(pos);
        SubLevel subLevel = Sable.HELPER.getContaining(level, centre);
        Vec3 position = subLevel == null ? entity.position() : subLevel.logicalPose().transformPositionInverse(entity.position());
        if (position.subtract(centre).dot(Vec3.atLowerCornerOf(rise(belt).getNormal())) < PICKUP_OUT) {
            return;
        }
        IItemHandler handler = ((BntConveyorAccess) belt).bnt$itemHandler();
        if (handler == null) {
            return;
        }
        ItemStack remainder = handler.insertItem(0, stack.copy(), false);
        if (remainder.isEmpty()) {
            entity.discard();
        } else if (entity instanceof ItemEntity item && remainder.getCount() != stack.getCount()) {
            item.setItem(remainder);
        }
    }
}
