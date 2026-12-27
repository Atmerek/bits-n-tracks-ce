package dev.qwxon.bitsntracks.index;

import dev.qwxon.bitsntracks.BitsNTracks;
import dev.qwxon.bitsntracks.content.BntResizingRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class BitsNTracksRecipes {
    private static final DeferredRegister<RecipeSerializer<?>> REGISTER = DeferredRegister.create(Registries.RECIPE_SERIALIZER, BitsNTracks.MOD_ID);
    public static final DeferredHolder<RecipeSerializer<?>, BntResizingRecipe.Serializer> COGWHEEL_RESIZING =
        REGISTER.register("cogwheel_resizing", BntResizingRecipe.Serializer::new);

    private BitsNTracksRecipes() {
    }

    public static void register(IEventBus modEventBus) {
        REGISTER.register(modEventBus);
    }
}
