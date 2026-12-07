package dev.qwxon.bitsntracks.index;

import com.mojang.serialization.MapCodec;
import dev.qwxon.bitsntracks.BitsNTracks;
import dev.qwxon.bitsntracks.BntCommonConfig;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class BntTeamHeadsCondition implements ICondition {
    public static final BntTeamHeadsCondition INSTANCE = new BntTeamHeadsCondition();
    public static final MapCodec<BntTeamHeadsCondition> CODEC = MapCodec.unit(INSTANCE);
    private static final DeferredRegister<MapCodec<? extends ICondition>> REGISTER =
        DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, BitsNTracks.MOD_ID);

    static {
        REGISTER.register("team_heads", () -> CODEC);
    }

    private BntTeamHeadsCondition() {
    }

    public static void register(IEventBus modEventBus) {
        REGISTER.register(modEventBus);
    }

    @Override
    public boolean test(IContext context) {
        return BntCommonConfig.teamHeads();
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
