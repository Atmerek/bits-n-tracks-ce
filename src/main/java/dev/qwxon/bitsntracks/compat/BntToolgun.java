package dev.qwxon.bitsntracks.compat;

import dev.qwxon.bitsntracks.interaction.BntPassablePayload;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber
public final class BntToolgun {
    private static final boolean LOADED = ModList.get().isLoaded("create_aeronautics_toolgun");
    private static final String NO_COLLISION = "AstDisableStructureCollision";
    private static final int SYNC_TICKS = 10;
    private static final Map<ServerPlayer, Set<UUID>> SENT = new WeakHashMap<>();

    private static volatile Set<UUID> received = Set.of();

    private BntToolgun() {
    }

    public static boolean passable(@Nullable SubLevel subLevel) {
        if (!LOADED || subLevel == null) {
            return false;
        }
        if (subLevel instanceof ServerSubLevel server) {
            CompoundTag data = server.getUserDataTag();
            return data != null && data.getBoolean(NO_COLLISION);
        }
        return received.contains(subLevel.getUniqueId());
    }

    public static void receive(Set<UUID> passable) {
        received = Set.copyOf(passable);
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!LOADED || !(event.getLevel() instanceof ServerLevel level) || level.players().isEmpty() || level.getGameTime() % SYNC_TICKS != 0) {
            return;
        }
        ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            return;
        }
        Set<UUID> passable = new HashSet<>();
        for (SubLevel subLevel : container.getAllSubLevels()) {
            if (passable(subLevel)) {
                passable.add(subLevel.getUniqueId());
            }
        }
        for (ServerPlayer player : level.players()) {
            if (!passable.equals(SENT.get(player)) && player.connection.hasChannel(BntPassablePayload.TYPE)) {
                SENT.put(player, passable);
                PacketDistributor.sendToPlayer(player, new BntPassablePayload(passable));
            }
        }
    }
}
