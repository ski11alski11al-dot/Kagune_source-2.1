package dev.kagune.net;

import dev.kagune.server.Abilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Клиент нажал клавишу способности (0..4). */
public class UsePacket {
    public final int slot;
    public UsePacket(int slot) { this.slot = slot; }
    public static void encode(UsePacket m, FriendlyByteBuf b) { b.writeByte(m.slot); }
    public static UsePacket decode(FriendlyByteBuf b) { return new UsePacket(b.readByte()); }
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null && slot >= 0 && slot < 6) Abilities.use(p, slot);
        });
        ctx.get().setPacketHandled(true);
    }
}
