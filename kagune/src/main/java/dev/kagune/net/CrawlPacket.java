package dev.kagune.net;

import dev.kagune.common.PlayerData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Клиент включил/выключил режим передвижения и сообщает, на какой поверхности он (0 земля, 1 стена, 2 потолок). */
public class CrawlPacket {
    public final boolean on;
    public final int surface;
    public CrawlPacket(boolean on, int surface) { this.on = on; this.surface = surface; }
    public static void encode(CrawlPacket m, FriendlyByteBuf b) { b.writeBoolean(m.on); b.writeByte(m.surface); }
    public static CrawlPacket decode(FriendlyByteBuf b) { return new CrawlPacket(b.readBoolean(), b.readByte()); }
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p == null || PlayerData.getType(p) == null || !PlayerData.getType(p).canCrawl()) return;
            PlayerData.setCrawl(p, on);
            Sync.SURFACE.put(p.getUUID(), on ? Math.max(0, Math.min(2, surface)) : 0);
            Sync.broadcast(p);
        });
        ctx.get().setPacketHandled(true);
    }
}
