package dev.kagune.net;

import dev.kagune.common.PlayerData;
import dev.kagune.common.Upgrades;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Клиент хочет купить следующий уровень ветки. Сервер сам проверяет цену и очки. */
public class UpgradePacket {
    public final int branch;
    public UpgradePacket(int branch) { this.branch = branch; }
    public static void encode(UpgradePacket m, FriendlyByteBuf b) { b.writeByte(m.branch); }
    public static UpgradePacket decode(FriendlyByteBuf b) { return new UpgradePacket(b.readByte()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p == null || PlayerData.getType(p) == null || branch < 0 || branch > 3) return;
            int lvl = PlayerData.getLevel(p, branch);
            if (lvl >= Upgrades.max(branch)) return;
            int cost = Upgrades.COST[branch][lvl];
            if (PlayerData.getPoints(p) < cost) {
                p.displayClientMessage(Component.translatable("message.kagune.nopoints"), true);
                return;
            }
            PlayerData.setPoints(p, PlayerData.getPoints(p) - cost);
            PlayerData.setLevel(p, branch, lvl + 1);
            Sync.stats(p);
            p.displayClientMessage(Component.translatable("message.kagune.upgraded",
                    Component.translatable("kagune.up." + Upgrades.NAMES[branch] + ".name")), true);
        });
        ctx.get().setPacketHandled(true);
    }
}
