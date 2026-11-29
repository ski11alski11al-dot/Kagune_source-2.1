package dev.kagune.server;

import dev.kagune.common.KaguneType;
import dev.kagune.common.PlayerData;
import dev.kagune.common.Upgrades;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Все множители: прокачка, пассивки и временные состояния (Кошмар, Кровавое перерождение). */
public final class Mods {
    public static final Map<UUID, Long> NIGHTMARE = new HashMap<>();
    public static final Map<UUID, Long> REBIRTH = new HashMap<>();
    private Mods() { }

    public static boolean passive(ServerPlayer p) {
        KaguneType t = PlayerData.getType(p);
        return t != null && p.getHealth() < p.getMaxHealth() * t.passiveFrac;
    }
    private static boolean active(Map<UUID, Long> m, ServerPlayer p) {
        Long e = m.get(p.getUUID());
        return e != null && p.level().getGameTime() < e;
    }
    public static boolean nightmare(ServerPlayer p) { return active(NIGHTMARE, p); }
    public static boolean rebirth(ServerPlayer p) { return active(REBIRTH, p); }

    /** Множитель урона способностей кагуне. */
    public static double power(ServerPlayer p) {
        double m = 1 + Upgrades.bonus(2, PlayerData.getLevel(p, 2));
        KaguneType t = PlayerData.getType(p);
        if (passive(p) && (t == KaguneType.RINKAKU || t == KaguneType.CENTIPEDE)) m *= 1.5;
        if (t == KaguneType.CENTIPEDE) {
            if (nightmare(p)) m *= 1.15;
            if (rebirth(p)) m *= 1.10;
        }
        return m;
    }

    /** Множитель дальности способностей. */
    public static double range(ServerPlayer p) { return 1 + Upgrades.bonus(0, PlayerData.getLevel(p, 0)); }

    /** Во сколько раз быстрее идёт перезарядка (1 = обычно). */
    public static double cdRate(ServerPlayer p) {
        double r = 1.0 / (1.0 - Upgrades.bonus(3, PlayerData.getLevel(p, 3)));
        KaguneType t = PlayerData.getType(p);
        if (passive(p)) {
            if (t == KaguneType.RINKAKU) r *= 3.0;
            if (t == KaguneType.CENTIPEDE) r *= 3.5;
        }
        if (t == KaguneType.CENTIPEDE) {
            if (nightmare(p)) r *= 1.5;
            if (rebirth(p)) r *= 2.0;
        }
        return r;
    }
}
