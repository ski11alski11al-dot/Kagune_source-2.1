package dev.kagune.net;

import dev.kagune.client.ClientData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncPacket {
    public final int entityId, type, surface;
    public final boolean crawl;
    public SyncPacket(int entityId, int type, boolean crawl, int surface) { this.entityId = entityId; this.type = type; this.crawl = crawl; this.surface = surface; }
    public static void encode(SyncPacket m, FriendlyByteBuf b) { b.writeVarInt(m.entityId); b.writeByte(m.type); b.writeBoolean(m.crawl); b.writeByte(m.surface); }
    public static SyncPacket decode(FriendlyByteBuf b) { return new SyncPacket(b.readVarInt(), b.readByte(), b.readBoolean(), b.readByte()); }
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientData.onSync(this)));
        ctx.get().setPacketHandled(true);
    }
}
