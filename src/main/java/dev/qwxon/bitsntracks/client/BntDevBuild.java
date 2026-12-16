package dev.qwxon.bitsntracks.client;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class BntDevBuild {
    private static final String MARKER = "-alpha";
    private static final String CHANGES_URL = "changesUrl";

    private BntDevBuild() {
    }

    public static void init(ModContainer container) {
        String version = container.getModInfo().getVersion().toString();
        if (!version.contains(MARKER)) {
            return;
        }
        Object url = container.getModInfo().getModProperties().get(CHANGES_URL);
        String changes = url instanceof String text && text.startsWith("https://") ? text : null;
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> {
            event.getPlayer().displayClientMessage(Component.translatable("chat.bits_n_tracks.dev_build", version,
                Component.translatable("chat.bits_n_tracks.dev_build.warning").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)), false);
            if (changes != null) {
                event.getPlayer().displayClientMessage(Component.translatable("chat.bits_n_tracks.dev_build.changes").withStyle(style -> style
                    .withUnderlined(true)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, changes))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(changes)))), false);
            }
        });
    }
}
