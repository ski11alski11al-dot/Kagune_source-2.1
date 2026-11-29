package dev.kagune.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.kagune.KaguneMod;
import dev.kagune.client.ClientData;
import dev.kagune.common.KaguneType;
import dev.kagune.net.AnimPacket;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Процедурные модели и анимации пяти кагуне.
 * Система координат: x — вправо, y — вверх, z — назад (спина), начало — у шеи игрока.
 * Всё рисуется в увеличенном масштабе (S) вокруг точки PIVOT на спине.
 */
final class KaguneRenderer {
    private static final ResourceLocation[] TEX = new ResourceLocation[5];
    private static final ResourceLocation TEETH = new ResourceLocation(KaguneMod.MODID, "textures/entity/teeth.png");
    private static final ResourceLocation C_LEGS = new ResourceLocation(KaguneMod.MODID, "textures/entity/centipede_legs.png");
    static {
        for (KaguneType t : KaguneType.values()) TEX[t.ordinal()] = new ResourceLocation(KaguneMod.MODID, "textures/entity/" + t.id + ".png");
    }
    private static final Vec3 PIVOT = V(0, -0.4, 0.12);

    private static final Vec3[] ROOT = {V(-0.17, -0.04, 0.15), V(0.17, -0.04, 0.15), V(-0.27, -0.32, 0.15), V(0.27, -0.32, 0.15)};
    private static final Vec3[] REST = {V(-0.45, 1.0, 0.5), V(0.45, 1.0, 0.5), V(-0.95, 0.5, 0.2), V(0.95, 0.5, 0.2)};
    private static final Vec3[] REST_C = {V(-0.6, 1.15, 0.85), V(0.6, 1.15, 0.85), V(-1.1, 0.5, 0.6), V(1.1, 0.5, 0.6)};
    private static final Vec3[] SLAM_END = {V(-1.5, -1.45, -1.2), V(1.5, -1.45, -1.2), V(-1.7, -1.45, 1.0), V(1.7, -1.45, 1.0)};

    private static final class Act { int code, limb; Vec3 target; float prog, env, hold; }
    private static final class Seg { Vec3 a, b; double r0, r1; Seg(Vec3 a, Vec3 b, double r0, double r1) { this.a = a; this.b = b; this.r0 = r0; this.r1 = r1; } }

    private static final class Ctx {
        float t, swing, swingAmt, S, grow; boolean sprint, air, climbing, fp;
        ClientData.Info info; List<Act> acts = new ArrayList<>(); AbstractClientPlayer p; float pt;
        List<Seg> teeth = new ArrayList<>(), legs = new ArrayList<>();
    }

    private KaguneRenderer() { }

    private static Vec3 V(double x, double y, double z) { return new Vec3(x, y, z); }
    private static Vec3 lerp(Vec3 a, Vec3 b, double t) { return a.add(b.subtract(a).scale(t)); }
    private static float smooth(float x) { x = Mth.clamp(x, 0f, 1f); return x * x * (3 - 2 * x); }
    private static float env(float p) { return smooth(p / 0.25f) * (1 - smooth((p - 0.65f) / 0.35f)); }
    private static float hold(float p) { return smooth(p / 0.1f) * (1 - smooth((p - 0.9f) / 0.1f)); }
    /** Точка в «видимых» координатах (после увеличения) -> координаты до увеличения. */
    private static Vec3 W(Ctx c, double x, double y, double z) { return PIVOT.add(V(x, y, z).subtract(PIVOT).scale(1.0 / c.S)); }
    private static Vec3 W(Ctx c, Vec3 v) { return W(c, v.x, v.y, v.z); }

    static void render(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer p, ClientData.Info info,
                       float swing, float swingAmt, float pt, float age, boolean fp) {
        KaguneType type = KaguneType.byIndex(info.type);
        if (type == null) return;
        Ctx c = new Ctx();
        c.t = age; c.swing = swing; c.swingAmt = swingAmt; c.info = info; c.p = p; c.pt = pt; c.fp = fp;
        c.sprint = p.isSprinting(); c.air = !p.onGround() && info.surface == 0 && !info.crawl;
        c.climbing = info.surface == 1 && Math.abs(p.getY() - p.yo) > 0.02;
        double now = p.level().getGameTime() + pt;
        for (ClientData.Anim a : info.anims) {
            float prog = (float) ((now - a.start) / a.dur);
            if (prog < 0 || prog >= 1) continue;
            Act x = new Act();
            x.code = a.code; x.limb = a.limb; x.target = a.target; x.prog = prog; x.env = env(prog); x.hold = hold(prog);
            c.acts.add(x);
            if (a.code == AnimPacket.GROW) c.grow = Math.max(c.grow, x.hold);
        }
        // кагуне крупнее прежних; «Кровавое перерождение» увеличивает многоножек ещё на 35%
        float S = switch (type) { case RINKAKU -> 1.5f; case NORO -> 1.55f; case UKAKU -> 1.45f; case KOUKAKU -> 1.45f; case CENTIPEDE -> 1.55f; };
        c.S = S * (1f + 0.35f * c.grow);

        ps.pushPose();
        ps.translate(PIVOT.x, PIVOT.y, PIVOT.z);
        ps.scale(c.S, c.S, c.S);
        ps.translate(-PIVOT.x, -PIVOT.y, -PIVOT.z);
        switch (type) {
            case RINKAKU, NORO, CENTIPEDE -> {
                Geo g = new Geo(buf.getBuffer(RenderType.entityCutoutNoCull(TEX[type.ordinal()])), ps.last(), light);
                limbs(c, g, type);
                if (!c.teeth.isEmpty()) {
                    Geo tg = new Geo(buf.getBuffer(RenderType.entityCutoutNoCull(TEETH)), ps.last(), light);
                    for (Seg s : c.teeth) tg.segment(s.a, s.b, s.r0, s.r1, 3);
                }
                if (!c.legs.isEmpty()) {
                    Geo lg = new Geo(buf.getBuffer(RenderType.entityCutoutNoCull(C_LEGS)), ps.last(), light);
                    for (Seg s : c.legs) lg.segment(s.a, s.b, s.r0, s.r1, 3);
                }
            }
            case UKAKU -> wings(c, new Geo(buf.getBuffer(RenderType.entityTranslucent(TEX[type.ordinal()])), ps.last(), light));
            case KOUKAKU -> armor(c, new Geo(buf.getBuffer(RenderType.entityCutoutNoCull(TEX[type.ordinal()])), ps.last(), light));
        }
        ps.popPose();
    }

    private static Vec3 toLocal(Ctx c, Vec3 world) {
        Vec3 pos = c.p.getPosition(c.pt).add(0, 1.501, 0);
        Vec3 d = world.subtract(pos);
        float by = Mth.rotLerp(c.pt, c.p.yBodyRotO, c.p.yBodyRot) * Mth.DEG_TO_RAD;
        Vec3 fwd = V(-Math.sin(by), 0, Math.cos(by)), right = V(-Math.cos(by), 0, -Math.sin(by));
        return W(c, d.dot(right), d.y, -d.dot(fwd));
    }

    // ------------------------------------------------------------------ положения в покое / ходьбе / беге / прыжке
    private static Vec3 rest(Ctx c, int i, boolean centi) {
        double amp = c.sprint ? 2.0 : 1.0;
        double sx = Math.sin(c.t * 0.05 * amp + i * 1.7) * 0.08 * amp;
        double sy = Math.sin(c.t * 0.07 * amp + i) * 0.07 * amp;
        double sz = Math.cos(c.t * 0.045 * amp + i * 2.3) * 0.06 * amp;
        double sw = Math.sin(c.swing * 0.6662 + i * 1.2) * c.swingAmt;
        Vec3 b = centi ? REST_C[i] : REST[i];
        return V(b.x * (c.air ? 1.25 : 1) + sx, b.y + sy + (c.air ? 0.35 : 0) + (c.sprint ? 0.1 : 0),
                b.z + sz + sw * 0.28 + (c.sprint ? 0.35 * c.swingAmt : 0));
    }

    /**
     * Режим передвижения: «лапы» стоят на земле вокруг зависшего тела (как у паука),
     * на стене — цепляются за неё, на потолке — за потолок. Координаты в видимой системе.
     */
    private static Vec3 crawlTip(Ctx c, int i) {
        double sx = (i % 2 == 0) ? -1 : 1;
        boolean front = i < 2;
        boolean moving = c.swingAmt > 0.05 || c.climbing;
        double phase = c.climbing ? c.t * 0.35 : c.swing * 0.9;
        double step = moving ? Math.sin(phase + ((i == 0 || i == 3) ? 0 : Math.PI)) : 0;
        double ground = -(1.5 + ClientData.HOVER);
        switch (c.info.surface) {
            case 1: return W(c, sx * 0.62, (front ? 0.6 : -0.2) + step * 0.25, -0.5);
            case 2: return W(c, sx * (front ? 0.65 : 0.9), 0.7, (front ? -0.3 : 0.35) + step * 0.1);
            default: return W(c, sx * (front ? 0.95 : 1.15), ground + Math.max(0, step) * 0.35, front ? -0.65 : 0.85);
        }
    }

    /** От первого лица кончики чуть выглядывают по краям экрана. */
    private static Vec3 peek(Ctx c, int i) {
        double sx = (i % 2 == 0) ? -1 : 1;
        return i < 2 ? W(c, sx * 0.7, 0.5, -0.62) : W(c, sx * 0.85, 0.1, -0.45);
    }

    // ------------------------------------------------------------------ Ринкаку, Норо, Многоножка: гибкие конечности
    private static void limbs(Ctx c, Geo g, KaguneType type) {
        boolean noro = type == KaguneType.NORO, centi = type == KaguneType.CENTIPEDE;
        for (int i = 0; i < 4; i++) {
            Vec3 root = ROOT[i];
            Vec3 tip = rest(c, i, centi);
            if (c.fp && c.info.blend < 0.3f) tip = lerp(tip, peek(c, i), 0.5 + 0.35 * c.swingAmt);
            if (c.info.blend > 0.001f) tip = lerp(tip, crawlTip(c, i), c.info.blend);
            double reach = 0, mouth = noro ? 0.18 + 0.12 * Math.sin(c.t * 0.1 + i) : 0;
            for (Act a : c.acts) {
                if (a.code == AnimPacket.REACH && (a.limb < 0 || a.limb == i)) {
                    Vec3 tg = toLocal(c, a.target);
                    Vec3 d = tg.subtract(root);
                    double L = d.length(), max = 4.6;
                    if (L > max) tg = root.add(d.scale(max / L));
                    tip = lerp(tip, tg, a.env);
                    reach = Math.max(reach, a.env);
                    mouth = Math.max(mouth, a.env);
                } else if (a.code == AnimPacket.SLAM) {
                    Vec3 raised = V(REST[i].x * 1.3, 1.8, REST[i].z * 0.5);
                    Vec3 end = W(c, SLAM_END[i]);
                    Vec3 pos = a.prog < 0.35f ? lerp(tip, raised, smooth(a.prog / 0.35f)) : lerp(raised, end, smooth((a.prog - 0.35f) / 0.12f));
                    double k = 1 - smooth((a.prog - 0.75f) / 0.25f);
                    tip = lerp(tip, pos, k);
                    reach = Math.max(reach, 0.5 * k);
                } else if (a.code == AnimPacket.CURL) {
                    tip = lerp(tip, V(Math.signum(root.x) * 0.32, -0.5 + 0.1 * i, -0.28), a.env);
                } else if (a.code == AnimPacket.NIGHTMARE) {
                    tip = lerp(tip, V(Math.signum(root.x) * (0.9 + 0.3 * (i / 2)), 1.7, 0.1), a.hold);
                } else if (a.code == AnimPacket.SWING && i == Math.max(0, a.limb)) {
                    double ang = Math.toRadians(-75 + 150 * smooth(a.prog));
                    Vec3 tg = W(c, Math.sin(ang) * 3.4, 0.1, -Math.cos(ang) * 3.4);
                    double k = smooth(a.prog / 0.15f) * (1 - smooth((a.prog - 0.85f) / 0.15f));
                    tip = lerp(tip, tg, k);
                    reach = Math.max(reach, k);
                }
            }
            drawLimb(c, g, type, i, root, tip, reach, mouth);
        }
    }

    private static void drawLimb(Ctx c, Geo g, KaguneType type, int i, Vec3 root, Vec3 tip, double reach, double mouth) {
        boolean noro = type == KaguneType.NORO, centi = type == KaguneType.CENTIPEDE;
        double len = tip.subtract(root).length();
        Vec3 bd = V(Math.signum(root.x) * 0.35, 0.5, 0.2).normalize();
        boolean legMode = c.info.blend > 0.5f && c.info.surface == 0;
        if (legMode) bd = V(Math.signum(root.x) * 0.3, 1.0, 0.1).normalize();
        double bulge = centi ? (0.9 + 0.6 * c.grow) : 0.45;
        Vec3 ctrl = root.add(tip).scale(0.5).add(bd.scale(len * bulge * (1 - 0.85 * reach)));
        int N = centi ? 18 + (int) (8 * c.grow) : 10;
        Vec3 prev = null, beforeTip = null;
        g.color(1, 1, 1, 1);
        for (int s = 0; s <= N; s++) {
            double u = s / (double) N, w = 1 - u;
            Vec3 p = root.scale(w * w).add(ctrl.scale(2 * w * u)).add(tip.scale(u * u));
            double wv = Math.sin(u * (centi ? 7 : 5) + c.t * (centi ? 0.12 : 0.15) + i * 1.3) * (centi ? 0.06 : 0.035) * (1 - reach * 0.8) * Math.sin(Math.PI * u);
            p = p.add(wv * Math.cos(i), wv * 0.6, wv * Math.sin(i));
            if (prev != null) {
                double u0 = (s - 1) / (double) N;
                if (centi) {
                    double r = 0.10 * (1 - 0.55 * u0) + 0.03;
                    g.segment(prev, p, r * 1.12, r * 0.88, 6);         // рёбра сегментов хитина
                    centipedeLegs(c, prev, p, r);
                } else {
                    double r0 = noro ? 0.13 * (1 - 0.45 * u0) : 0.075 * (1 - 0.82 * u0) + 0.006;
                    double r1 = noro ? 0.13 * (1 - 0.45 * u) : 0.075 * (1 - 0.82 * u) + 0.006;
                    g.segment(prev, p, r0, r1, 6);
                }
            }
            if (s == N - 1) beforeTip = p;
            prev = p;
        }
        Vec3 d = prev.subtract(beforeTip).normalize();
        Vec3 side = d.cross(V(0, 1, 0));
        side = side.lengthSqr() < 1e-4 ? V(1, 0, 0) : side.normalize();
        if (centi) {                                    // голова многоножки: две жвалы
            double open = 0.07 + 0.12 * mouth;
            for (int sg = -1; sg <= 1; sg += 2)
                c.legs.add(new Seg(prev.add(side.scale(sg * 0.05)), prev.add(d.scale(0.3)).add(side.scale(sg * open)), 0.04, 0.0));
            return;
        }
        if (!noro) { g.segment(prev, prev.add(d.scale(0.14)), 0.012, 0.0, 6); return; }
        // Норо: пасть с зубами на конце щупальца
        double th = 0.12 + mouth * 0.85;
        Vec3 mouthCenter = prev.add(d.scale(0.1));
        for (int sg = -1; sg <= 1; sg += 2) {
            double a = sg * th, ca = Math.cos(a), sa = Math.sin(a);
            Vec3 jd = d.scale(ca).add(side.cross(d).scale(sa)).add(side.scale(side.dot(d) * (1 - ca)));
            g.segment(prev, prev.add(jd.scale(0.27)), 0.075, 0.02, 4);
            for (int k = 1; k <= 3; k++) {
                Vec3 pb = prev.add(jd.scale(0.27 * k / 4.0));
                c.teeth.add(new Seg(pb, pb.add(mouthCenter.subtract(pb).normalize().scale(0.075)), 0.03, 0.0));
            }
        }
    }

    /** Пара фиолетовых острых ножек на каждом сегменте многоножки. */
    private static void centipedeLegs(Ctx c, Vec3 a, Vec3 b, double r) {
        Vec3 d = b.subtract(a).normalize();
        Vec3 s = d.cross(V(0, 1, 0));
        s = s.lengthSqr() < 1e-4 ? V(1, 0, 0) : s.normalize();
        Vec3 down = V(0, -1, 0);
        for (int sg = -1; sg <= 1; sg += 2) {
            Vec3 base = a.add(s.scale(sg * r * 0.9));
            Vec3 knee = base.add(s.scale(sg * 0.17)).add(down.scale(0.08)).subtract(d.scale(0.05));
            Vec3 foot = knee.add(s.scale(sg * 0.05)).add(down.scale(0.2)).subtract(d.scale(0.1));
            c.legs.add(new Seg(base, knee, 0.034, 0.026));
            c.legs.add(new Seg(knee, foot, 0.026, 0.0));
        }
    }

    // ------------------------------------------------------------------ Укаку: два больших крыла из множества кристаллов
    private static void wings(Ctx c, Geo g) {
        double spread = 0.05 * Math.sin(c.t * 0.08) + (c.air ? 0.25 : 0), sweep = 0, orbit = 0;
        for (Act a : c.acts) {
            if (a.code == AnimPacket.FLARE) spread = Math.max(spread, 0.5 + 0.5 * a.env);
            else if (a.code == AnimPacket.SWEEP) { sweep = Math.max(sweep, a.env); spread = Math.max(spread, 0.3 * a.env); }
            else if (a.code == AnimPacket.ORBIT) orbit = Math.max(orbit, a.hold);
        }
        spread += 0.3 * c.info.blend - 0.5 * orbit;
        double tilt = c.fp ? 0.5 : 0;                      // от первого лица верхушки крыльев чуть выглядывают вперёд
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            for (int layer = 0; layer < 3; layer++) {
                int n = 11 - layer * 2;
                for (int k = 0; k < n; k++) {
                    double u = k / (double) (n - 1);
                    double phi = Math.toRadians(14 + u * 92) + spread * 0.55 + Math.sin(c.t * 0.07 + k * 0.5 + sgn) * 0.03
                            + c.swingAmt * Math.sin(c.swing * 0.7 + k) * 0.04;
                    double zlean = 0.30 - 0.25 * u + sweep * 1.3 - tilt * u;
                    Vec3 dir = V(sgn * Math.cos(phi) * (1 - 0.5 * sweep), Math.sin(phi) * (1 - 0.85 * sweep), zlean).normalize();
                    double len = (0.85 + 1.35 * Math.sin(Math.PI * (0.12 + 0.8 * u))) * (1 - 0.17 * layer) * (1 + 0.3 * spread)
                            + Math.sin(c.t * 0.09 + k * 0.7 + sgn) * 0.05;
                    Vec3 base = V(sgn * (0.16 + 0.03 * layer), -0.1 + 0.05 * layer, 0.14 + 0.05 * layer);
                    shade(g, layer, u, k);
                    g.shard(base, dir, len, 0.115 * (1 - 0.1 * layer), 0.03, V(0, 0, 1));
                }
            }
            for (int k = 0; k < 5; k++) {                  // нижние короткие кристаллы
                double phi = Math.toRadians(-35 + k * 9) + spread * 0.3;
                Vec3 dir = V(sgn * Math.cos(phi), Math.sin(phi), 0.35 + sweep).normalize();
                shade(g, 3, k / 4.0, k);
                g.shard(V(sgn * 0.18, -0.22, 0.17), dir, 0.75 + 0.06 * k, 0.09, 0.025, V(0, 0, 1));
            }
        }
        if (orbit > 0.01) {
            for (int k = 0; k < 6; k++) {
                double ang = c.t * 0.22 + k * Math.PI / 3;
                Vec3 pos = V(Math.cos(ang) * 1.5 * orbit, -0.55 + Math.sin(c.t * 0.1 + k) * 0.15, Math.sin(ang) * 1.5 * orbit);
                shade(g, 1, 0.5, k);
                g.shard(pos.add(0, -0.4, 0), V(0, 1, 0), 0.8, 0.1, 0.05, V(1, 0, 0));
            }
        }
    }

    /** Тёмно-красные кристаллы, ближе к вершине — ярче; отдельные грани с фиолетовым отливом. */
    private static void shade(Geo g, int layer, double u, int k) {
        float br = (float) (0.78 + 0.3 * u - 0.07 * layer);
        if (k % 4 == 3) g.color(0.62f * br, 0.2f * br, 0.72f * br, 0.92f);
        else g.color(0.9f * br, 0.12f * br, 0.18f * br, 0.92f);
    }

    /** Опорные «лапы» Укаку/Коукаку в режиме передвижения. */
    private static void legs(Ctx c, Geo g, boolean crystal) {
        double cb = c.info.blend;
        if (cb < 0.02) return;
        for (int i = 0; i < 4; i++) {
            double sx = (i % 2 == 0) ? -1 : 1;
            Vec3 root = V(sx * 0.2, -0.3, 0.12);
            Vec3 tip = lerp(root.add(0, -0.2, 0.1), crawlTip(c, i), cb);
            Vec3 knee = lerp(root, tip, 0.5).add(V(sx * 0.25, 0.4, 0.2));
            if (crystal) { g.color(0.8f, 0.1f, 0.16f, 0.94f); g.segment(root, knee, 0.07, 0.06, 4); g.color(0.6f, 0.18f, 0.7f, 0.94f); g.segment(knee, tip, 0.06, 0.0, 4); }
            else {
                g.color(1, 1, 1, 1);
                g.segment(root, knee, 0.085, 0.07, 4);
                g.plate(knee, tip.subtract(root), V(1, 0, 0), 0.07, 0.1, 0.06);
                g.segment(knee, tip, 0.07, 0.03, 4);
                g.plate(tip, V(0, 1, 0), V(1, 0, 0), 0.04, 0.1, 0.1);
            }
        }
    }

    // ------------------------------------------------------------------ Коукаку: многослойная броня
    private static void armor(Ctx c, Geo g) {
        double guard = 0, slam = 0, armorK = 0, bladeProg = -1;
        boolean big = false;
        for (Act a : c.acts) {
            switch (a.code) {
                case AnimPacket.GUARD -> guard = Math.max(guard, a.hold);
                case AnimPacket.QUAKE -> slam = Math.max(slam, a.env);
                case AnimPacket.ARMOR -> armorK = Math.max(armorK, a.hold);
                case AnimPacket.BLADE -> { bladeProg = a.prog; big = a.limb == 1; }
                default -> { }
            }
        }
        double sway = Math.sin(c.t * 0.05) * 0.05 + (c.air ? 0.2 : 0);
        double tilt = c.fp ? 0.45 : 0;
        Vec3 up = V(0, 1, 0), sd = V(1, 0, 0);
        // позвоночный столб из пластин с шипами
        for (int i = 0; i < 7; i++) {
            double y = 0.3 - i * 0.17;
            g.color(1.0f - 0.08f * (i % 2), 1.0f - 0.08f * (i % 2), 1.0f, 1);
            g.plate(V(0, y, 0.22), up, sd, 0.085, 0.17 - 0.012 * i, 0.07);
            g.segment(V(0, y, 0.27), V(0, y, 0.27 + 0.18 * (1 - i * 0.08)), 0.045, 0.0, 4);
        }
        // основной щит на спине с внутренней накладкой и заклёпками
        g.color(1, 1, 1, 1);
        g.plate(V(0, -0.4, 0.3), up, sd, 0.46, 0.36, 0.05);
        g.color(1.2f, 1.2f, 1.3f, 1);
        g.plate(V(0, -0.4, 0.345), up, sd, 0.36, 0.27, 0.025);
        for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2)
            g.plate(V(sx * 0.3, -0.4 + sy * 0.38, 0.37), up, sd, 0.03, 0.03, 0.03);
        // хвостовой клинок из сужающихся пластин
        g.color(1, 1, 1, 1);
        Vec3 prev = V(0, -0.9, 0.27);
        for (int s = 0; s < 4; s++) {
            Vec3 dir = V(Math.sin(c.t * 0.05 + s * 0.5) * 0.15 + Math.sin(c.swing * 0.6) * c.swingAmt * 0.3, -0.3 - s * 0.12, 0.9).normalize();
            double len = 0.45 - s * 0.07;
            g.plate(prev.add(dir.scale(len / 2)), dir, sd, len / 2, 0.13 - 0.025 * s, 0.045);
            prev = prev.add(dir.scale(len));
            if (s == 3) g.shard(prev, dir, 0.55, 0.07, 0.035, sd);
        }
        // плечевые крылья: четыре слоя лезвий с накладками и шипами
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            if (sgn == 1 && bladeProg >= 0) continue;
            Vec3 root = V(sgn * 0.24, 0.02, 0.2);
            for (int j = 0; j < 4; j++) {
                double a = 0.28 + j * 0.27 + sway * sgn;
                Vec3 idle = V(sgn * Math.sin(a), Math.cos(a), 0.25 - j * 0.02 - tilt);
                Vec3 gd = V(sgn * (0.3 - 0.05 * j), 0.05 - 0.12 * j, -1);
                Vec3 sl = V(sgn * 0.3, -1, 0.15);
                Vec3 dir = lerp(lerp(idle, gd, guard), sl, slam).normalize();
                Vec3 hint0 = V(Math.cos(a), -sgn * Math.sin(a), 0);
                Vec3 hint = guard >= slam ? lerp(hint0, V(0, 1, 0), guard) : lerp(hint0, V(0, 0, 1), slam);
                double len = 0.9 + j * 0.2 + 0.25 * guard + 0.3 * slam;
                double hw = 0.15 + j * 0.025;
                Vec3 base = root.add(0, 0, 0.035 * j);
                g.color(1, 1, 1, 1);
                g.plate(base.add(dir.scale(len / 2)), dir, hint, len / 2, hw, 0.04);
                g.color(1.22f, 1.22f, 1.32f, 1);                                   // светлая накладка
                Vec3 n = dir.cross(hint).normalize();
                g.plate(base.add(dir.scale(len * 0.45)).add(n.scale(0.05)), dir, hint, len * 0.38, hw * 0.55, 0.015);
                g.color(1, 1, 1, 1);
                g.shard(base.add(dir.scale(len)), dir, 0.3 + 0.08 * j, hw * 0.9, 0.04, hint);
            }
        }
        if (bladeProg >= 0) blade(g, (float) bladeProg, big);
        if (armorK > 0.01) {
            g.color(1.25f, 1.25f, 1.4f, 1);
            double k = armorK;
            g.plate(V(0, -0.25, -0.17), up, sd, 0.36 * k, 0.32 * k, 0.04);
            for (int sgn = -1; sgn <= 1; sgn += 2) {
                g.plate(V(sgn * 0.4, 0.05, -0.02), V(sgn * 0.3, 1, 0), V(1, -sgn * 0.3, 0), 0.14 * k, 0.17 * k, 0.12 * k);
                g.plate(V(sgn * 0.12, -0.8, -0.14), up, sd, 0.22 * k, 0.1 * k, 0.03);
            }
            g.color(1, 1, 1, 1);
        }
    }

    /** Правое крыло перестраивается в огромный зазубренный клинок и бьёт сверху вниз. */
    private static void blade(Geo g, float prog, boolean big) {
        double psi;
        if (prog < 0.45f) psi = Mth.lerp(smooth(prog / 0.45f), -0.4, -1.1);
        else if (prog < 0.65f) psi = Mth.lerp(smooth((prog - 0.45f) / 0.2f), -1.1, 1.9);
        else psi = Mth.lerp(smooth((prog - 0.8f) / 0.2f), 1.9, -0.4);
        Vec3 dir = V(0.1, Math.cos(psi), -Math.sin(psi)).normalize();
        double grow = smooth(prog / 0.2f) * (1 - smooth((prog - 0.85f) / 0.15f));
        double len = (big ? 3.4 : 2.3) * grow, hw = big ? 0.3 : 0.17;
        if (len < 0.05) return;
        Vec3 origin = V(0.45, 0.1, 0.15), sd = V(1, 0, 0);
        g.color(1.1f, 1.1f, 1.25f, 1);
        g.plate(origin.add(dir.scale(len / 2)), dir, sd, len / 2, hw, 0.045);
        g.color(1.3f, 1.3f, 1.45f, 1);
        g.plate(origin.add(dir.scale(len / 2)), dir, sd, len / 2.1, hw * 0.4, 0.06);
        g.color(1.1f, 1.1f, 1.25f, 1);
        for (int k = 0; k < 6; k++)                                                  // зубцы вдоль лезвия
            g.shard(origin.add(dir.scale(len * (0.25 + 0.12 * k))).add(sd.scale(hw)), sd.add(dir.scale(0.5)), 0.18 * grow + 0.05, 0.05, 0.03, V(0, 0, 1));
        g.shard(origin.add(dir.scale(len)), dir, 0.5 * (big ? 1.5 : 1), hw, 0.045, sd);
        g.color(1, 1, 1, 1);
    }
}
