package dev.kagune.net;

import dev.kagune.client.ClientData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Запуск анимации кагуне у игрока. limb: -1 = все конечности, иначе номер. */
public class AnimPacket {
    // щупальца
    public static final int REACH = 0, SLAM = 1, CURL = 2;
    // крылья Укаку
    public static final int FLARE = 10, SWEEP = 11, ORBIT = 12;
    // броня Коукаку
    public static final int BLADE = 20, GUARD = 21, QUAKE = 22, ARMOR = 23;
    // многоножки
    public static final int GROW = 30, NIGHTMARE = 31, SWING = 40;

    public final int entityId, code, dur, limb;
    public final Vec3 target;
    public AnimPacket(int entityId, int code, int dur, Vec3 target, int limb) {
        this.entityId = entityId; this.code = code; this.dur = dur; this.target = target; this.limb = limb;
    }
    public static void encode(AnimPacket m, FriendlyByteBuf b) {
        b.writeVarInt(m.entityId); b.writeByte(m.code); b.writeVarInt(m.dur); b.writeByte(m.limb);
        b.writeDouble(m.target.x); b.writeDouble(m.target.y); b.writeDouble(m.target.z);
    }
    public static AnimPacket decode(FriendlyByteBuf b) {
        int id = b.readVarInt(), code = b.readByte(), dur = b.readVarInt(), limb = b.readByte();
        return new AnimPacket(id, code, dur, new Vec3(b.readDouble(), b.readDouble(), b.readDouble()), limb);
    }
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientData.onAnim(this)));
        ctx.get().setPacketHandled(true);
    }
}
