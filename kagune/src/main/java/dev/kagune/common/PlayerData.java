package dev.kagune.common;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/** Все данные кагуне игрока лежат в его persistent-NBT: переживают смерть и перезаход. */
public final class PlayerData {
    private static final String TYPE = "kagune_type", CRAWL = "kagune_crawl", POINTS = "kagune_points",
            KILLS = "kagune_kills", PK = "kagune_pk";
    private static final String[] LVL = {"kagune_l0", "kagune_l1", "kagune_l2", "kagune_l3"};
    private PlayerData() { }

    public static KaguneType getType(Player p) {
        CompoundTag t = p.getPersistentData();
        return t.contains(TYPE) ? KaguneType.byIndex(t.getInt(TYPE)) : null;
    }
    public static void setType(Player p, KaguneType type) { p.getPersistentData().putInt(TYPE, type.ordinal()); }
    public static void clearType(Player p) { p.getPersistentData().remove(TYPE); p.getPersistentData().putBoolean(CRAWL, false); }
    public static boolean isCrawl(Player p) { return p.getPersistentData().getBoolean(CRAWL); }
    public static void setCrawl(Player p, boolean v) { p.getPersistentData().putBoolean(CRAWL, v); }

    public static int getPoints(Player p) { return p.getPersistentData().getInt(POINTS); }
    public static void setPoints(Player p, int v) { p.getPersistentData().putInt(POINTS, Math.max(0, v)); }
    public static int getKills(Player p) { return p.getPersistentData().getInt(KILLS); }
    public static void setKills(Player p, int v) { p.getPersistentData().putInt(KILLS, v); }
    public static int getLevel(Player p, int branch) { return p.getPersistentData().getInt(LVL[branch]); }
    public static void setLevel(Player p, int branch, int v) { p.getPersistentData().putInt(LVL[branch], v); }

    /** Время последнего убийства каждого игрока (мс): с одного игрока очко не чаще раза в 20 минут. */
    public static CompoundTag pk(Player p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(PK)) root.put(PK, new CompoundTag());
        return root.getCompound(PK);
    }

    /** При смерти сохраняем тип, очки и улучшения; режим передвижения выключается. */
    public static void copyOnDeath(Player from, Player to) {
        KaguneType t = getType(from);
        if (t != null) setType(to, t);
        setCrawl(to, false);
        setPoints(to, getPoints(from));
        setKills(to, getKills(from));
        for (int i = 0; i < 4; i++) setLevel(to, i, getLevel(from, i));
        to.getPersistentData().put(PK, pk(from).copy());
    }
}
