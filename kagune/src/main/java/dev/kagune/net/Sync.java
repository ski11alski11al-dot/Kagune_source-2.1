package dev.kagune.net;

import dev.kagune.common.KaguneType;
import dev.kagune.common.PlayerData;
import net.minecraft.server.level.ServerPlayer;
import dev.kagune.common.Upgrades;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Sync {
    public static final Map<UUID, Integer> SURFACE = new HashMap<>();
    private Sync() { }

    private static SyncPacket make(ServerPlayer p) {
        KaguneType t = PlayerData.getType(p);
        return new SyncPacket(p.getId(), t == null ? -1 : t.ordinal(), t != null && PlayerData.isCrawl(p), SURFACE.getOrDefault(p.getUUID(), 0));
    }

    /** Себе и всем, кто видит игрока. */
    public static void broadcast(ServerPlayer p) {
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), make(p));
    }

    /** Одному наблюдателю (когда он начал видеть игрока). */
    public static void sendTo(ServerPlayer viewer, ServerPlayer target) {
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), make(target));
    }

    /** Очки, счётчик убийств и уровни улучшений — только самому игроку. */
    public static void stats(ServerPlayer p) {
        int[] lv = new int[4];
        for (int i = 0; i < 4; i++) lv[i] = PlayerData.getLevel(p, i);
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new StatsPacket(PlayerData.getPoints(p), PlayerData.getKills(p), lv));
    }
}
