package dev.qwxon.bitsntracks.content;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.qwxon.bitsntracks.index.BitsNTracksRecipes;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

public final class BntResizingRecipe extends ShapelessRecipe {
    private final List<ItemStack> leftovers;

    private BntResizingRecipe(ShapelessRecipe base, List<ItemStack> leftovers) {
        super(base.getGroup(), base.category(), base.getResultItem(RegistryAccess.EMPTY), base.getIngredients());
        this.leftovers = List.copyOf(leftovers);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return super.matches(input, level) && sameColour(input);
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack result = super.assemble(input, registries);
        DyedItemColor colour = colour(input);
        if (colour != null) {
            result.set(DataComponents.DYED_COLOR, colour);
        }
        return result;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(input);
        int slot = 0;
        for (ItemStack leftover : this.leftovers) {
            while (slot < remaining.size() && (input.getItem(slot).isEmpty() || !remaining.get(slot).isEmpty())) {
                slot++;
            }
            if (slot == remaining.size()) {
                break;
            }
            remaining.set(slot, leftover.copy());
        }
        return remaining;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return BitsNTracksRecipes.COGWHEEL_RESIZING.get();
    }

    private static DyedItemColor colour(CraftingInput input) {
        for (ItemStack stack : input.items()) {
            if (isCogwheel(stack)) {
                return stack.get(DataComponents.DYED_COLOR);
            }
        }
        return null;
    }

    private static boolean sameColour(CraftingInput input) {
        return input.items().stream().filter(BntResizingRecipe::isCogwheel).mapToInt(BntPaint::of).distinct().count() <= 1;
    }

    private static boolean isCogwheel(ItemStack stack) {
        return Block.byItem(stack.getItem()) instanceof BntFlangedCogwheelBlock;
    }

    public static final class Serializer implements RecipeSerializer<BntResizingRecipe> {
        private static final MapCodec<BntResizingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            RecipeSerializer.SHAPELESS_RECIPE.codec().forGetter(recipe -> recipe),
            ItemStack.STRICT_CODEC.listOf().optionalFieldOf("leftovers", List.of()).forGetter(recipe -> recipe.leftovers)
        ).apply(instance, BntResizingRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, BntResizingRecipe> STREAM_CODEC = StreamCodec.composite(
            RecipeSerializer.SHAPELESS_RECIPE.streamCodec(), recipe -> recipe,
            ItemStack.LIST_STREAM_CODEC, recipe -> recipe.leftovers,
            BntResizingRecipe::new);

        @Override
        public MapCodec<BntResizingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, BntResizingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
