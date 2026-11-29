package dev.kagune.net;

import dev.kagune.client.ClientData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class StatsPacket {
    public final int points, kills;
    public final int[] levels;
    public StatsPacket(int points, int kills, int[] levels) { this.points = points; this.kills = kills; this.levels = levels; }
    public static void encode(StatsPacket m, FriendlyByteBuf b) {
        b.writeVarInt(m.points); b.writeVarInt(m.kills);
        for (int i = 0; i < 4; i++) b.writeByte(m.levels[i]);
    }
    public static StatsPacket decode(FriendlyByteBuf b) {
        int p = b.readVarInt(), k = b.readVarInt();
        int[] l = new int[4];
        for (int i = 0; i < 4; i++) l[i] = b.readByte();
        return new StatsPacket(p, k, l);
    }
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientData.onStats(this)));
        ctx.get().setPacketHandled(true);
    }
}
