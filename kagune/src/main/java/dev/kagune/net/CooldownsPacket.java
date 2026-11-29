package dev.kagune.net;

import dev.kagune.client.ClientData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Оставшаяся и полная перезарядка всех 6 слотов (в реальных тиках, с учётом ускорения). */
public class CooldownsPacket {
    public final int[] remaining, total;
    public CooldownsPacket(int[] remaining, int[] total) { this.remaining = remaining; this.total = total; }
    public static void encode(CooldownsPacket m, FriendlyByteBuf b) {
        for (int i = 0; i < 6; i++) { b.writeVarInt(m.remaining[i]); b.writeVarInt(m.total[i]); }
    }
    public static CooldownsPacket decode(FriendlyByteBuf b) {
        int[] r = new int[6], t = new int[6];
        for (int i = 0; i < 6; i++) { r[i] = b.readVarInt(); t[i] = b.readVarInt(); }
        return new CooldownsPacket(r, t);
    }
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientData.onCooldowns(this)));
        ctx.get().setPacketHandled(true);
    }
}
