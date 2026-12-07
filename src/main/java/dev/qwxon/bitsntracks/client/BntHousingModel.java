package dev.qwxon.bitsntracks.client;

import dev.qwxon.bitsntracks.content.BntWheelMounts;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

@OnlyIn(Dist.CLIENT)
public final class BntHousingModel extends BakedModelWrapper<BakedModel> {
    private static final ResourceLocation WHEEL_MOUNT = ResourceLocation.fromNamespaceAndPath("offroad", "wheel_mount");

    private BntHousingModel(BakedModel model) {
        super(model);
    }

    public static void wrap(ModelEvent.ModifyBakingResult event) {
        for (Map.Entry<ModelResourceLocation, BakedModel> entry : event.getModels().entrySet()) {
            ModelResourceLocation key = entry.getKey();
            if (key.id().equals(WHEEL_MOUNT) && !key.variant().equals("inventory") && !(entry.getValue() instanceof BntHousingModel)) {
                entry.setValue(new BntHousingModel(entry.getValue()));
            }
        }
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData data,
                                    @Nullable RenderType renderType) {
        return Boolean.TRUE.equals(data.get(BntWheelMounts.HOUSING_HIDDEN)) ? List.of() : super.getQuads(state, side, rand, data, renderType);
    }
}
