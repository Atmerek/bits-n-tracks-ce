package dev.qwxon.bitsntracks.client;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import dev.qwxon.bitsntracks.BitsNTracks;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlock;
import dev.qwxon.bitsntracks.content.BntPaint;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import org.jetbrains.annotations.Nullable;

@OnlyIn(Dist.CLIENT)
public final class BntPaintableModel extends BakedModelWrapper<BakedModel> {
    public static final ResourceLocation LOADER = BitsNTracks.asResource("paintable");
    public static final int TINT = 0;

    private final BakedModel painted;
    private final ItemOverrides overrides;

    private BntPaintableModel(BakedModel base, BakedModel painted) {
        super(base);
        this.painted = painted;
        this.overrides = new Overrides(base, painted);
    }

    public static void register(ModelEvent.RegisterGeometryLoaders event) {
        event.register(LOADER, new Loader());
    }

    public static void registerItemColours(RegisterColorHandlersEvent.Item event) {
        List<Item> cogwheels = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof BlockItem block && block.getBlock() instanceof BntFlangedCogwheelBlock) {
                cogwheels.add(item);
            }
        }
        event.register((stack, tint) -> {
            int colour = BntPaint.of(stack);
            return tint == TINT && colour != BntPaint.NONE ? FastColor.ARGB32.opaque(colour) : -1;
        }, cogwheels.toArray(Item[]::new));
    }

    public static BakedModel painted(BakedModel model) {
        return model.getOverrides() instanceof Overrides dyeable ? dyeable.painted : model;
    }

    public static BakedModel part(BakedModel model, boolean paint) {
        return new Part(model, paint);
    }

    @Override
    public ItemOverrides getOverrides() {
        return this.overrides;
    }

    private static final class Overrides extends ItemOverrides {
        private final BakedModel base;
        private final BakedModel painted;

        private Overrides(BakedModel base, BakedModel painted) {
            this.base = base;
            this.painted = painted;
        }

        @Override
        public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
            BakedModel chosen = stack.has(DataComponents.DYED_COLOR) ? this.painted : this.base;
            BakedModel resolved = chosen.getOverrides().resolve(chosen, stack, level, entity, seed);
            return resolved == null ? chosen : resolved;
        }
    }

    private static final class Part extends BakedModelWrapper<BakedModel> {
        private final boolean paint;

        private Part(BakedModel model, boolean paint) {
            super(model);
            this.paint = paint;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
            return this.filter(super.getQuads(state, side, rand));
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData data, @Nullable RenderType renderType) {
            return this.filter(super.getQuads(state, side, rand, data, renderType));
        }

        private List<BakedQuad> filter(List<BakedQuad> quads) {
            List<BakedQuad> kept = new ArrayList<>(quads.size());
            for (BakedQuad quad : quads) {
                if (quad.getTintIndex() == TINT == this.paint) {
                    kept.add(quad);
                }
            }
            return kept;
        }
    }

    private record Geometry(BlockModel base, BlockModel painted) implements IUnbakedGeometry<Geometry> {
        @Override
        public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter,
                               ModelState modelState, ItemOverrides overrides) {
            BakedModel baseModel = this.base.bake(baker, this.base, spriteGetter, modelState, context.useBlockLight());
            BakedModel paintedModel = this.painted.bake(baker, this.painted, spriteGetter, modelState, context.useBlockLight());
            return new BntPaintableModel(baseModel, paintedModel);
        }

        @Override
        public void resolveParents(Function<ResourceLocation, UnbakedModel> modelGetter, IGeometryBakingContext context) {
            this.base.resolveParents(modelGetter);
            this.painted.resolveParents(modelGetter);
        }
    }

    private static final class Loader implements IGeometryLoader<Geometry> {
        @Override
        public Geometry read(JsonObject json, JsonDeserializationContext context) throws JsonParseException {
            if (!json.has("base") || !json.has("painted")) {
                throw new JsonParseException("A paintable model needs base and painted models");
            }
            return new Geometry(context.deserialize(json.get("base"), BlockModel.class), context.deserialize(json.get("painted"), BlockModel.class));
        }
    }
}
