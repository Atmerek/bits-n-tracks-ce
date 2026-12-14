package dev.qwxon.bitsntracks.content.suspension;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import dev.qwxon.bitsntracks.client.BntControllerSliderHandler;
import dev.qwxon.bitsntracks.content.suspension.BntSuspensionControllerBlockEntity.Channel;
import dev.qwxon.bitsntracks.index.BitsNTracksBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class BntSuspensionControllerBlock extends KineticBlock implements IBE<BntSuspensionControllerBlockEntity> {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public BntSuspensionControllerBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public Axis getRotationAxis(BlockState state) {
        return Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == Axis.Y;
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
        return direction != null && BntSuspensionControllerBlockEntity.Channel.at(state.getValue(FACING), direction.getOpposite()) != null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (AllItems.WRENCH.isIn(player.getMainHandItem())
            || !(level.getBlockEntity(pos) instanceof BntSuspensionControllerBlockEntity be)) {
            return InteractionResult.PASS;
        }
        Channel channel = be.slotAt(hitResult.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ()));
        if (channel == null || be.wired(channel)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide && player.isLocalPlayer()) {
            if (BntControllerSliderHandler.INSTANCE.isActive()) {
                return InteractionResult.FAIL;
            }
            BntControllerSliderHandler.INSTANCE.startHold(level, player, pos, channel);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public Class<BntSuspensionControllerBlockEntity> getBlockEntityClass() {
        return BntSuspensionControllerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends BntSuspensionControllerBlockEntity> getBlockEntityType() {
        return BitsNTracksBlockEntityTypes.SUSPENSION_CONTROLLER.get();
    }
}
