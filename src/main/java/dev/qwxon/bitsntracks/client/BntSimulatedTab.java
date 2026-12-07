package dev.qwxon.bitsntracks.client;

import dev.qwxon.bitsntracks.BitsNTracks;
import dev.qwxon.bitsntracks.BntCommonConfig;
import dev.qwxon.bitsntracks.mixin.accessor.CreativeModeTabsAccessor;
import dev.simulated_team.simulated.registrate.SimulatedRegistrate;
import dev.simulated_team.simulated.registrate.simulated_tab.SimulatedCreativeTab;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.fml.event.config.ModConfigEvent;

public final class BntSimulatedTab {
    private static final ResourceLocation TRACKS_SECTION = BitsNTracks.asResource("tracks");
    private static final int HIDDEN_ROW = -1000;
    private static final List<Supplier<Item>> CONTRIBUTED = new ArrayList<>();
    private static final List<ResourceLocation> CONTRIBUTED_IDS = new ArrayList<>();

    private BntSimulatedTab() {
    }

    public static void onConfigReloading(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == BntCommonConfig.SPEC) {
            Minecraft.getInstance().execute(() -> {
                refresh();
                rebuildTabs();
            });
        }
    }

    public static void hideUnusedSections() {
        if (!SimulatedCreativeTab.SECTION_Y_VALUES.containsKey(TRACKS_SECTION)) {
            SimulatedCreativeTab.SECTION_Y_VALUES.put(TRACKS_SECTION, HIDDEN_ROW);
        }
    }

    public static void refresh() {
        SimulatedRegistrate.TAB_ITEMS.removeAll(CONTRIBUTED);
        CONTRIBUTED_IDS.forEach(SimulatedRegistrate.ITEM_TO_SECTION::remove);
        CONTRIBUTED.clear();
        CONTRIBUTED_IDS.clear();
        if (!BntCommonConfig.aeronauticsCreativeTab()) {
            return;
        }
        for (Supplier<? extends ItemLike> entry : BntCreativeTabHelper.tracks()) {
            add(entry.get().asItem(), TRACKS_SECTION);
        }
    }

    private static void add(Item item, ResourceLocation section) {
        Supplier<Item> entry = () -> item;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        SimulatedRegistrate.TAB_ITEMS.add(entry);
        SimulatedRegistrate.ITEM_TO_SECTION.put(id, section);
        CONTRIBUTED.add(entry);
        CONTRIBUTED_IDS.add(id);
    }

    private static void rebuildTabs() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ClientPacketListener connection = minecraft.getConnection();
        if (player == null || connection == null) {
            return;
        }
        CreativeModeTabsAccessor.bnt$setCachedParameters(null);
        CreativeModeTabs.tryRebuildTabContents(connection.enabledFeatures(), player.canUseGameMasterBlocks(), player.level().registryAccess());
        List<ItemStack> searchItems = List.copyOf(CreativeModeTabs.searchTab().getDisplayItems());
        connection.searchTrees().updateCreativeTooltips(player.level().registryAccess(), searchItems);
        connection.searchTrees().updateCreativeTags(searchItems);
    }
}
