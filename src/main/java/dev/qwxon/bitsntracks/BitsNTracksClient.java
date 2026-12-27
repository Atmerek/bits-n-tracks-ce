package dev.qwxon.bitsntracks;

import com.simibubi.create.foundation.item.render.SimpleCustomRenderer;
import dev.qwxon.bitsntracks.client.BntBeltClick;
import dev.qwxon.bitsntracks.client.BntChainRenderDecisions;
import dev.qwxon.bitsntracks.client.BntControllerSliderHandler;
import dev.qwxon.bitsntracks.client.BntConveyorModels;
import dev.qwxon.bitsntracks.client.BntFrameStats;
import dev.qwxon.bitsntracks.client.BntRenderTypes;
import dev.qwxon.bitsntracks.client.BntShaderHand;
import dev.qwxon.bitsntracks.client.BntSimulatedTab;
import dev.qwxon.bitsntracks.client.BntBrakeSmokeParticle;
import dev.qwxon.bitsntracks.client.BntDevBuild;
import dev.qwxon.bitsntracks.client.BntHousingModel;
import dev.qwxon.bitsntracks.client.BntPaintableModel;
import dev.qwxon.bitsntracks.client.BntSparkParticle;
import dev.qwxon.bitsntracks.client.BntSqueezedModel;
import dev.qwxon.bitsntracks.client.BntSuspensionPlacement;
import dev.qwxon.bitsntracks.client.BntTireMesh;
import dev.qwxon.bitsntracks.client.BntToolHud;
import dev.qwxon.bitsntracks.client.BntToolInput;
import dev.qwxon.bitsntracks.client.BntToolKeys;
import dev.qwxon.bitsntracks.client.BntToolOutlines;
import dev.qwxon.bitsntracks.client.BntToolSpin;
import dev.qwxon.bitsntracks.client.BntTunerGauge;
import dev.qwxon.bitsntracks.client.BntWheelEffects;
import dev.qwxon.bitsntracks.client.BntSuspensionControllerModels;
import dev.qwxon.bitsntracks.client.BntWheelMountModels;
import dev.qwxon.bitsntracks.client.CogAlignmentLeverItemRenderer;
import dev.qwxon.bitsntracks.client.SuspensionToolItemRenderer;
import dev.qwxon.bitsntracks.client.flywheel.BntFlywheel;
import dev.qwxon.bitsntracks.client.ponder.BntPonderPlugin;
import dev.qwxon.bitsntracks.content.CogAlignmentLeverItem;
import dev.qwxon.bitsntracks.content.SuspensionToolItem;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntGrouserModel;
import dev.qwxon.bitsntracks.content.suspension.BntSuspensionMeshes;
import dev.qwxon.bitsntracks.index.BitsNTracksItems;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(
    value = "bits_n_tracks",
    dist = {Dist.CLIENT}
)
public class BitsNTracksClient {
    public BitsNTracksClient(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        BntDevBuild.init(modContainer);
        BntWheelMountModels.init();
        BntSuspensionControllerModels.init();
        BntConveyorModels.init();
        modEventBus.addListener(BitsNTracksClient::onClientSetup);
        modEventBus.addListener(BntRenderTypes::register);
        modEventBus.addListener(BitsNTracksClient::registerClientExtensions);
        modEventBus.addListener(BntToolHud::registerLayers);
        modEventBus.addListener(BntToolKeys::register);
        modEventBus.addListener(BntSparkParticle::register);
        modEventBus.addListener(BntBrakeSmokeParticle::register);
        modEventBus.addListener(BntSimulatedTab::onConfigReloading);
        modEventBus.addListener(BntHousingModel::wrap);
        modEventBus.addListener(BntPaintableModel::register);
        modEventBus.addListener(BntPaintableModel::registerItemColours);
        modEventBus.addListener((RegisterClientReloadListenersEvent event) -> {
            event.registerReloadListener(BntSuspensionMeshes.INSTANCE);
            event.registerReloadListener(BntGrouserModel.INSTANCE);
            event.registerReloadListener((ResourceManagerReloadListener)BntTireMesh::onReload);
        });
        NeoForge.EVENT_BUS.addListener(BntToolOutlines::onHighlight);
        NeoForge.EVENT_BUS.addListener(BntToolInput::onInteraction);
        NeoForge.EVENT_BUS.addListener(BntToolInput::onScroll);
        NeoForge.EVENT_BUS.addListener(BntSuspensionPlacement::onInteraction);
        NeoForge.EVENT_BUS.addListener(BntSuspensionPlacement::onClientTick);
        NeoForge.EVENT_BUS.addListener(BntToolInput::onClientTick);
        NeoForge.EVENT_BUS.addListener(BntTunerGauge::onClientTick);
        NeoForge.EVENT_BUS.addListener(BntTunerGauge::onRenderFrame);
        NeoForge.EVENT_BUS.addListener(BntToolSpin::onRenderFrame);
        NeoForge.EVENT_BUS.addListener(BntWheelEffects::onClientTick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, BntBeltClick::showGrouserCost);
        NeoForge.EVENT_BUS.addListener(BntShaderHand::onRenderFrame);
        NeoForge.EVENT_BUS.addListener(BntFlywheel::onRenderFrame);
        NeoForge.EVENT_BUS.addListener(BntChainRenderDecisions::onRenderFrame);
        NeoForge.EVENT_BUS.addListener(BntFrameStats::onRenderFrame);
        NeoForge.EVENT_BUS.addListener(BntRenderTypes::onRenderStage);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            PonderIndex.addPlugin(new BntPonderPlugin());
            BntSqueezedModel.register();
            BntSimulatedTab.refresh();
            BntControllerSliderHandler.init();
        });
    }


    private static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        CogAlignmentLeverItem lever = BitsNTracksItems.COG_ALIGNMENT_LEVER.get();
        event.registerItem(SimpleCustomRenderer.create(lever, new CogAlignmentLeverItemRenderer()), lever);
        SuspensionToolItem tuner = BitsNTracksItems.SUSPENSION_TOOL.get();
        event.registerItem(SimpleCustomRenderer.create(tuner, new SuspensionToolItemRenderer()), tuner);
    }
}
