package dev.qwxon.bitsntracks.content;

import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviour;
import com.kipti.bnb.content.kinetics.cogwheel_chain.block.IExclusiveCogwheelChainBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import dev.qwxon.bitsntracks.access.KineticBlockEntityPhysicsAccess;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChainEngagement;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntChains;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntGrousers;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntTires;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntTrackPaint;
import dev.qwxon.bitsntracks.interaction.BntReach;
import dev.qwxon.bitsntracks.interaction.BntToolSounds;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import dev.qwxon.bitsntracks.content.suspension.BntSuspension;
import dev.qwxon.bitsntracks.index.BitsNTracksAdvancements;
import dev.qwxon.bitsntracks.index.BitsNTracksBlockEntityTypes;
import dev.qwxon.bitsntracks.index.BitsNTracksItems;
import dev.qwxon.bitsntracks.physics.BntOffsetCollider;
import dev.ryanhcode.sable.api.block.BlockWithSubLevelCollisionCallback;
import dev.ryanhcode.sable.api.physics.callback.BlockSubLevelCollisionCallback;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BntFlangedCogwheelBlock extends RotatedPillarKineticBlock
    implements IBE<BntFlangedCogwheelBlockEntity>, IExclusiveCogwheelChainBlock, BlockWithSubLevelCollisionCallback {
    public static final BooleanProperty PHYSICS = BooleanProperty.create("physics");

    private final CogwheelSize size;
    private final CogwheelMaterial material;

    public BntFlangedCogwheelBlock(Properties properties, CogwheelSize size, CogwheelMaterial material) {
        super(properties);
        this.size = size;
        this.material = material;
        this.registerDefaultState(this.defaultBlockState().setValue(PHYSICS, false));
    }

    public CogwheelSize size() {
        return this.size;
    }

    public CogwheelMaterial material() {
        return this.material;
    }

    @Override
    public BlockSubLevelCollisionCallback sable$getCallback() {
        return BntOffsetCollider.CALLBACK;
    }

    public static boolean physics(BlockState state) {
        return state.getBlock() instanceof BntFlangedCogwheelBlock && state.getValue(PHYSICS);
    }

    public static boolean setPhysics(Level level, BlockPos pos, boolean enabled) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BntFlangedCogwheelBlock) || state.getValue(PHYSICS) == enabled) {
            return false;
        }
        if (!enabled && level.getBlockEntity(pos) instanceof KineticBlockEntity kinetic) {
            BntSuspension.detach(level, pos, kinetic, true);
            if (kinetic instanceof BntFlangedCogwheelBlockEntity cogwheel) {
                BntTires.drop(level, pos, cogwheel);
            }
        }
        level.setBlock(pos, state.setValue(PHYSICS, enabled), Block.UPDATE_ALL);
        BntChainEngagement.rebuild(level, pos);
        return true;
    }

    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(BntCogwheelPairing.WIDE, PHYSICS, BntCogwheelWidth.TRIM, BntCogwheelShafts.SHAFTS));
    }

    public BlockState rotate(BlockState state, Rotation rotation) {
        return reoriented(super.rotate(state, rotation), rotation.rotate(positiveEnd(state)));
    }

    protected BlockState mirror(BlockState state, Mirror mirror) {
        return reoriented(super.mirror(state, mirror), mirror.mirror(positiveEnd(state)));
    }

    private static Direction positiveEnd(BlockState state) {
        return Direction.fromAxisAndDirection(state.getValue(AXIS), AxisDirection.POSITIVE);
    }

    private static BlockState reoriented(BlockState state, Direction formerPositive) {
        if (formerPositive.getAxisDirection() == AxisDirection.POSITIVE) {
            return state;
        }
        return BntCogwheelShafts.flipped(state.setValue(BntCogwheelPairing.WIDE, state.getValue(BntCogwheelPairing.WIDE).opposite()));
    }

    protected boolean areStatesKineticallyEquivalent(BlockState oldState, BlockState newState) {
        if (!super.areStatesKineticallyEquivalent(oldState, newState)) {
            return false;
        }
        for (AxisDirection direction : AxisDirection.values()) {
            Direction end = Direction.fromAxisAndDirection(newState.getValue(AXIS), direction);
            if (BntCogwheelShafts.has(oldState, end) != BntCogwheelShafts.has(newState, end)) {
                return false;
            }
        }
        return true;
    }

    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return BntCogwheelPairing.pairOnPlacement(super.getStateForPlacement(context), context);
    }

    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        BntCogwheelPairing.linkPartner(level, pos, state);
        BntCogwheelPairing.adoptPartnerSettings(level, pos);
        if (placer instanceof Player player && BntCogwheelPairing.sideOf(state) != BntWideSide.NONE) {
            BitsNTracksAdvancements.WIDE.award(player);
        }
    }

    protected BlockState updateShape(
        BlockState state, Direction direction, BlockState neighbourState, LevelAccessor level, BlockPos pos, BlockPos neighbourPos
    ) {
        return BntCogwheelPairing.unlinkBrokenPair(
            super.updateShape(state, direction, neighbourState, level, pos, neighbourPos), direction, neighbourState
        );
    }

    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    public Axis getRotationAxis(BlockState state) {
        return state.getValue(AXIS);
    }

    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == state.getValue(AXIS) && BntCogwheelShafts.has(state, face);
    }

    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return BntCogwheels.offsetShapeForSuspension(this.getGridShape(state), level, pos);
    }

    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (context instanceof EntityCollisionContext entityContext && entityContext.getEntity() != null) {
            return this.entityCollisionShape(state, level, pos);
        }
        return state.getValue(PHYSICS) ? Shapes.empty() : this.getGridShape(state);
    }

    public VoxelShape entityCollisionShape(BlockState state, BlockGetter level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof KineticBlockEntityPhysicsAccess access && access.bnt$isHiddenByLever()) {
            return Shapes.empty();
        }
        return BntCogwheels.drawnShape(this.getGridShape(state), be);
    }

    private VoxelShape getGridShape(BlockState state) {
        return BntCogwheelShapes.get(this.size, state);
    }

    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = new ArrayList<>(super.getDrops(state, params));
        BlockEntity be = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (state.getValue(PHYSICS)
            && be instanceof KineticBlockEntityPhysicsAccess access
            && access.bnt$getSuspensionSide() != 0
            && !BntSuspension.heldByWidePartner(be)) {
            drops.add(new ItemStack(BitsNTracksItems.SUSPENSION_PIECE.get()));
        }
        if (be instanceof BntFlangedCogwheelBlockEntity cogwheel) {
            drops.addAll(BntTires.contents(cogwheel));
        }
        return drops;
    }

    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!level.isClientSide && !isMoving && !state.is(newState.getBlock()) && !BntCogwheels.isSuppressingChainDestroy()) {
            CogwheelChainBehaviour behaviour = BntChains.behaviour(level, pos);
            if (behaviour != null && behaviour.isController()) {
                BntGrousers.destroyed(behaviour);
                BntTrackPaint.destroyed(behaviour);
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockState result = super.playerWillDestroy(level, pos, state, player);
        if (state.getValue(PHYSICS) && !level.isClientSide() && level.getBlockEntity(pos) instanceof KineticBlockEntity kinetic) {
            BntSuspension.detach(level, pos, kinetic, !player.isCreative());
        }
        return result;
    }

    public Class<BntFlangedCogwheelBlockEntity> getBlockEntityClass() {
        return BntFlangedCogwheelBlockEntity.class;
    }

    public BlockEntityType<? extends BntFlangedCogwheelBlockEntity> getBlockEntityType() {
        return BitsNTracksBlockEntityTypes.SIMPLE_KINETIC.get();
    }

    public boolean isLargeCog() {
        return this.size == CogwheelSize.LARGE || this.size == CogwheelSize.MEDIUM_LARGE || this.size == CogwheelSize.MEDIUM;
    }

    protected ItemInteractionResult useItemOn(
        ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult
    ) {
        if (BntPaint.handles(stack)) {
            ItemInteractionResult tire = BntTrackPaint.applyToTire(stack, level, pos, player, hand, hitResult);
            return tire == null ? BntPaint.apply(stack, level, pos, player, hand) : tire;
        }
        if (!stack.is(BitsNTracksItems.GROUSER.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        BntFlangedCogwheelBlockEntity owner = BntTires.owner(level, pos);
        if (owner == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        int cost = BntTires.grouserCost(owner.getBlockState().getBlock());
        if (!BntTires.accepts(owner.tireType()) || owner.bnt$getGrousers() > 0 || !BntReach.block(level, player, pos)
            || !player.hasInfiniteMaterials() && !ChainConveyorBlockEntity.getChainsFromInventory(player, stack, cost, true)) {
            BntToolSounds.refuse(player);
            return ItemInteractionResult.CONSUME;
        }
        if (!player.hasInfiniteMaterials()) {
            ChainConveyorBlockEntity.getChainsFromInventory(player, stack, cost, false);
        }
        BntTires.fitGrousers(owner, cost);
        level.playSound(null, owner.getBlockPos(), SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
        BitsNTracksAdvancements.GROUSERS.award(player);
        return ItemInteractionResult.CONSUME;
    }
}
