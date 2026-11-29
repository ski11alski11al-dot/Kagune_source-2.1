package dev.kagune.client;

import dev.kagune.common.KaguneType;
import dev.kagune.net.AnimPacket;
import dev.kagune.net.CooldownsPacket;
import dev.kagune.net.StatsPacket;
import dev.kagune.net.SyncPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class ClientData {
    public static class Anim { public int code, dur, limb; public double start; public Vec3 target; }
    public static class Info {
        public int type = -1; public boolean crawl; public int surface; public float blend;
        public final List<Anim> anims = new ArrayList<>();
    }

    /** На сколько блоков тело зависает над землёй в режиме передвижения (кагуне несут его, как ноги паука). */
    public static final double HOVER = 0.45;

    private static final Map<Integer, Info> MAP = new HashMap<>();
    public static int selected = 0;
    public static boolean localCrawl = false;
    public static int localSurface = 0;
    public static final long[] END = new long[6];
    public static final int[] TOTAL = {80, 200, 160, 500, 600, 600};
    // прокачка
    public static int points = 0, kills = 0;
    public static final int[] LEVELS = new int[4];
    // пассивка
    private static boolean passiveWas = false;
    public static long passiveSince = -1000;
    /** Последний тик, когда у локального игрока шла анимация атаки (для показа от 1-го лица). */
    public static long lastAttackTick = -1000;

    public static Info get(int id) { return MAP.get(id); }

    public static KaguneType localType() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        Info i = MAP.get(mc.player.getId());
        return i == null ? null : KaguneType.byIndex(i.type);
    }

    public static boolean hasAnim(Info i, int code, long now) {
        for (Anim a : i.anims) if (a.code == code && now - a.start < a.dur) return true;
        return false;
    }

    /** Атакующая анимация (долгие защитные и «рост» не считаются атакой). */
    public static boolean isAttacking(Info i, long now) {
        for (Anim a : i.anims) {
            if (now - a.start >= a.dur) continue;
            if (a.code != AnimPacket.GROW && a.code != AnimPacket.GUARD && a.code != AnimPacket.ARMOR) return true;
        }
        return false;
    }

    public static boolean passiveActive() {
        Minecraft mc = Minecraft.getInstance();
        KaguneType t = localType();
        return mc.player != null && t != null && mc.player.isAlive() && mc.player.getHealth() < mc.player.getMaxHealth() * t.passiveFrac;
    }

    public static void onSync(SyncPacket p) {
        Info i = MAP.computeIfAbsent(p.entityId, k -> new Info());
        i.type = p.type; i.crawl = p.crawl; i.surface = p.surface;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getId() == p.entityId) {
            localCrawl = p.crawl;
            if (!p.crawl) localSurface = 0;
            if (i.type >= 0 && selected >= KaguneType.byIndex(i.type).active) selected = 0;
            if (i.type >= 0 && !KaguneType.byIndex(i.type).canCrawl()) { localCrawl = false; localSurface = 0; }
        }
    }

    public static void onAnim(AnimPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Info i = MAP.computeIfAbsent(p.entityId, k -> new Info());
        Anim a = new Anim();
        a.code = p.code; a.dur = Math.max(1, p.dur); a.limb = p.limb; a.target = p.target;
        a.start = mc.level.getGameTime();
        i.anims.add(a);
    }

    public static void onCooldowns(CooldownsPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long now = mc.level.getGameTime();
        for (int i = 0; i < 6; i++) { END[i] = now + p.remaining[i]; TOTAL[i] = Math.max(1, p.total[i]); }
    }

    public static void onStats(StatsPacket p) {
        points = p.points; kills = p.kills;
        System.arraycopy(p.levels, 0, LEVELS, 0, 4);
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { MAP.clear(); return; }
        long now = mc.level.getGameTime();
        for (Info i : MAP.values()) {
            float target = i.crawl ? 1f : 0f;
            i.blend += Math.max(-0.12f, Math.min(0.12f, target - i.blend));
            i.anims.removeIf(a -> now - a.start >= a.dur);
        }
        Minecraft m = Minecraft.getInstance();
        if (m.player != null) {
            Info li = MAP.get(m.player.getId());
            if (li != null && isAttacking(li, now)) lastAttackTick = now;
        }
        boolean pa = passiveActive();
        if (pa && !passiveWas) passiveSince = now;
        passiveWas = pa;
    }
}
