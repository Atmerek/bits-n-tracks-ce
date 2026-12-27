package dev.qwxon.bitsntracks;

import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;
import com.simibubi.create.foundation.item.ItemDescription.Modifier;
import dev.qwxon.bitsntracks.client.BntClientConfig;
import dev.qwxon.bitsntracks.compat.computercraft.BntPeripherals;
import dev.qwxon.bitsntracks.content.BntCogwheelTooltip;
import dev.qwxon.bitsntracks.content.conveyor.BntConveyors;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.types.BntCogwheelChainTypes;
import dev.qwxon.bitsntracks.index.BitsNTracksAdvancements;
import dev.qwxon.bitsntracks.index.BitsNTracksBlockEntityTypes;
import dev.qwxon.bitsntracks.index.BitsNTracksBlocks;
import dev.qwxon.bitsntracks.index.BitsNTracksCreativeTabs;
import dev.qwxon.bitsntracks.index.BitsNTracksDataComponents;
import dev.qwxon.bitsntracks.index.BitsNTracksItems;
import dev.qwxon.bitsntracks.index.BitsNTracksParticles;
import dev.qwxon.bitsntracks.index.BitsNTracksRecipes;
import dev.qwxon.bitsntracks.index.BntTeamHeadsCondition;
import dev.qwxon.bitsntracks.interaction.BntNetwork;
import dev.qwxon.bitsntracks.physics.BntDrivingDistance;
import dev.qwxon.bitsntracks.physics.BntGround;
import dev.qwxon.bitsntracks.physics.BntPhysicsEvents;
import dev.qwxon.bitsntracks.physics.BntPhysicsTuning;
import dev.qwxon.bitsntracks.physics.BntStressValues;
import net.createmod.catnip.lang.FontHelper.Palette;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig.Type;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod("bits_n_tracks")
public class BitsNTracks {
    public static final String MOD_ID = "bits_n_tracks";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final CreateRegistrate REGISTRATE = CreateRegistrate.create(MOD_ID).defaultCreativeTab((ResourceKey<CreativeModeTab>)null);

    public BitsNTracks(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(Type.CLIENT, BntClientConfig.SPEC);
        modContainer.registerConfig(Type.SERVER, BntPhysicsTuning.SPEC);
        modContainer.registerConfig(Type.COMMON, BntCommonConfig.SPEC);
        REGISTRATE.setTooltipModifierFactory(item -> (BntCogwheelTooltip.covers(item)
            ? new BntCogwheelTooltip(item, Palette.STANDARD_CREATE)
            : new Modifier(item, Palette.STANDARD_CREATE)).andThen(TooltipModifier.mapNull(KineticStats.create(item))));
        BitsNTracksDataComponents.register(modEventBus);
        BitsNTracksParticles.register(modEventBus);
        BitsNTracksRecipes.register(modEventBus);
        BitsNTracksCreativeTabs.register(modEventBus);
        BitsNTracksAdvancements.register(modEventBus);
        BntTeamHeadsCondition.register(modEventBus);
        BntDrivingDistance.register(modEventBus);
        BitsNTracksItems.init();
        BitsNTracksBlocks.init();
        BntStressValues.register();
        BitsNTracksBlockEntityTypes.init();
        BntCogwheelChainTypes.init(modEventBus);
        modEventBus.addListener(BntNetwork::register);
        modEventBus.addListener(BntGround::register);
        modEventBus.addListener(BitsNTracksBlocks::addAliases);
        modEventBus.addListener(BntConveyors::registerCapabilities);
        if (ModList.get().isLoaded("computercraft")) {
            modEventBus.addListener(BntPeripherals::register);
        }
        REGISTRATE.registerEventListeners(modEventBus);
        BntPhysicsEvents.register();
    }

    public static ResourceLocation asResource(String path) {
        return ResourceLocation.fromNamespaceAndPath("bits_n_tracks", path);
    }
}
