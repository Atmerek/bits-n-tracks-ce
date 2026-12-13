package dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain;

import com.kipti.bnb.content.kinetics.cogwheel_chain.types.CogwheelChainType;
import com.kipti.bnb.content.kinetics.cogwheel_chain.types.CogwheelChainType.ChainRenderInfo;
import dev.qwxon.bitsntracks.content.BntCogwheelPairing;
import dev.qwxon.bitsntracks.content.BntCogwheels;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlock;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlockEntity;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.types.BntCogwheelChainTypes;
import dev.qwxon.bitsntracks.index.BitsNTracksItems;
import dev.qwxon.bitsntracks.physics.CogwheelSizeHelper;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class BntTires {
    private BntTires() {
    }

    public static boolean accepts(@Nullable CogwheelChainType type) {
        return type != null && type.getRenderType() == ChainRenderInfo.BELT && type != BntCogwheelChainTypes.TANK_TREAD_CHAIN.get();
    }

    @Nullable
    public static BntFlangedCogwheelBlockEntity owner(@Nullable BlockGetter level, BlockPos pos) {
        if (level == null) {
            return null;
        }
        if (level.getBlockEntity(pos) instanceof BntFlangedCogwheelBlockEntity self && self.tire() != null) {
            return self;
        }
        BlockPos partnerPos = BntCogwheelPairing.partnerPos(level, pos);
        return partnerPos != null && level.getBlockEntity(partnerPos) instanceof BntFlangedCogwheelBlockEntity partner && partner.tire() != null
            ? partner
            : null;
    }

    public static boolean wrapped(@Nullable BlockGetter level, BlockPos pos) {
        return owner(level, pos) != null;
    }

    @Nullable
    public static CogwheelChainType type(@Nullable BlockGetter level, BlockPos pos) {
        BntFlangedCogwheelBlockEntity owner = owner(level, pos);
        return owner == null ? null : owner.tireType();
    }

    public static double radius(Block block) {
        return CogwheelSizeHelper.getTrackRestRadius(block);
    }

    public static double length(Block block) {
        return 2.0 * Math.PI * CogwheelSizeHelper.getTrackRadius(block);
    }

    public static int grouserCost(Block block) {
        return BntGrousers.cost(length(block));
    }

    @Nullable
    public static String refusal(Level level, BlockPos pos, @Nullable CogwheelChainType type) {
        BlockState state = level.getBlockState(pos);
        if (!accepts(type)) {
            return "tire_needs_belt";
        }
        if (!BntFlangedCogwheelBlock.physics(state)) {
            return "tire_needs_physics";
        }
        if (wrapped(level, pos)) {
            return "chain_on_tire";
        }
        BlockPos partnerPos = BntCogwheelPairing.partnerPos(level, pos);
        if (BntChainEngagement.partOfChain(level.getBlockEntity(pos))
            || partnerPos != null && BntChainEngagement.partOfChain(level.getBlockEntity(partnerPos))) {
            return "tire_on_track";
        }
        return null;
    }

    public static boolean wrap(Level level, BlockPos pos, Item item) {
        if (!BntCogwheels.isOwnCogwheel(level, pos) || refusal(level, pos, CogwheelChainType.COGWHEEL_TYPE_BY_ITEM.get(item)) != null
            || !(level.getBlockEntity(pos) instanceof BntFlangedCogwheelBlockEntity cogwheel)) {
            return false;
        }
        write(cogwheel, item);
        CogwheelChainType type = cogwheel.tireType();
        SoundType sound = sound(type, level, pos);
        level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, sound.getVolume(), sound.getPitch());
        return true;
    }

    public static boolean strip(Level level, BlockPos pos, Player player) {
        BntFlangedCogwheelBlockEntity owner = owner(level, pos);
        if (owner == null) {
            return false;
        }
        int grousers = owner.bnt$getGrousers();
        if (grousers > 0) {
            owner.bnt$setGrousers(0);
            owner.setChanged();
            owner.sendData();
            give(player, new ItemStack(BitsNTracksItems.GROUSER.get(), grousers));
            level.playSound(null, owner.getBlockPos(), SoundEvents.NETHERITE_BLOCK_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
            return true;
        }
        SoundType sound = sound(owner.tireType(), level, owner.getBlockPos());
        List<ItemStack> contents = contents(owner);
        write(owner, null);
        contents.forEach(stack -> give(player, stack));
        level.playSound(null, owner.getBlockPos(), sound.getBreakSound(), SoundSource.BLOCKS, sound.getVolume(), sound.getPitch());
        return true;
    }

    public static void drop(Level level, BlockPos pos, BntFlangedCogwheelBlockEntity cogwheel) {
        if (level.isClientSide || cogwheel.tire() == null) {
            return;
        }
        List<ItemStack> contents = contents(cogwheel);
        write(cogwheel, null);
        contents.forEach(stack -> Block.popResource(level, pos, stack));
    }

    public static List<ItemStack> contents(BntFlangedCogwheelBlockEntity cogwheel) {
        List<ItemStack> contents = new ArrayList<>();
        Item tire = cogwheel.tire();
        if (tire == null) {
            return contents;
        }
        contents.add(new ItemStack(tire));
        if (cogwheel.bnt$getGrousers() > 0) {
            contents.add(new ItemStack(BitsNTracksItems.GROUSER.get(), cogwheel.bnt$getGrousers()));
        }
        return contents;
    }

    public static void fitGrousers(BntFlangedCogwheelBlockEntity owner, int grousers) {
        owner.bnt$setGrousers(grousers);
        owner.setChanged();
        owner.sendData();
    }

    private static void write(BntFlangedCogwheelBlockEntity cogwheel, @Nullable Item item) {
        cogwheel.setTire(item);
        cogwheel.setChanged();
        cogwheel.sendData();
    }

    private static void give(Player player, ItemStack stack) {
        if (!player.hasInfiniteMaterials()) {
            player.getInventory().placeItemBackInInventory(stack);
        }
    }

    private static SoundType sound(@Nullable CogwheelChainType type, Level level, BlockPos pos) {
        Block block = type == null ? null : type.getBreakEffectsBlock();
        return block == null ? SoundType.WOOL : block.defaultBlockState().getSoundType(level, pos, null);
    }
}
