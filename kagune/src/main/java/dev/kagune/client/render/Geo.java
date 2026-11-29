package dev.kagune.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Процедурная геометрия: конусные сегменты и повёрнутые параллелепипеды. */
final class Geo {
    private final VertexConsumer vc;
    private final Matrix4f m;
    private final Matrix3f n;
    private final int light;
    float r = 1, g = 1, b = 1, a = 1;

    Geo(VertexConsumer vc, PoseStack.Pose pose, int light) {
        this.vc = vc; this.m = pose.pose(); this.n = pose.normal(); this.light = light;
    }

    void color(float r, float g, float b, float a) { this.r = r; this.g = g; this.b = b; this.a = a; }

    private void v(Vec3 p, float u, float w, Vec3 nn) {
        vc.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(r, g, b, a).uv(u, w)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, (float) nn.x, (float) nn.y, (float) nn.z).endVertex();
    }

    private void quad(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, Vec3 nn) {
        v(p0, 0, 0, nn); v(p1, 1, 0, nn); v(p2, 1, 1, nn); v(p3, 0, 1, nn);
    }

    /** Усечённый конус между двумя точками (r1 = 0 даёт острие). */
    void segment(Vec3 p0, Vec3 p1, double r0, double r1, int sides) {
        Vec3 d = p1.subtract(p0);
        double len = d.length();
        if (len < 1e-5) return;
        d = d.scale(1 / len);
        Vec3 h = Math.abs(d.y) < 0.95 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 u = d.cross(h).normalize();
        Vec3 w = d.cross(u);
        for (int k = 0; k < sides; k++) {
            double a0 = Math.PI * 2 * k / sides, a1 = Math.PI * 2 * (k + 1) / sides;
            Vec3 o0 = u.scale(Math.cos(a0)).add(w.scale(Math.sin(a0)));
            Vec3 o1 = u.scale(Math.cos(a1)).add(w.scale(Math.sin(a1)));
            quad(p0.add(o0.scale(r0)), p0.add(o1.scale(r0)), p1.add(o1.scale(r1)), p1.add(o0.scale(r1)), o0.add(o1).normalize());
        }
    }

    private void face(Vec3 c, Vec3 e1, Vec3 e2, Vec3 nn) {
        quad(c.subtract(e1).subtract(e2), c.add(e1).subtract(e2), c.add(e1).add(e2), c.subtract(e1).add(e2), nn);
    }

    /** Параллелепипед с центром c и полуосями ax, ay, az (векторы). */
    void box(Vec3 c, Vec3 ax, Vec3 ay, Vec3 az) {
        face(c.add(ax), ay, az, ax.normalize()); face(c.subtract(ax), ay, az, ax.normalize().scale(-1));
        face(c.add(ay), ax, az, ay.normalize()); face(c.subtract(ay), ax, az, ay.normalize().scale(-1));
        face(c.add(az), ax, ay, az.normalize()); face(c.subtract(az), ax, ay, az.normalize().scale(-1));
    }

    /** Пластина: up — направление длины, side — направление ширины. */
    void plate(Vec3 c, Vec3 up, Vec3 side, double hl, double hw, double ht) {
        Vec3 u = up.normalize();
        Vec3 s = side.subtract(u.scale(side.dot(u))).normalize();
        Vec3 t = u.cross(s).normalize();
        box(c, s.scale(hw), u.scale(hl), t.scale(ht));
    }

    private void tri(Vec3 a, Vec3 b, Vec3 c, Vec3 ctr) {
        Vec3 nn = b.subtract(a).cross(c.subtract(a));
        if (nn.lengthSqr() < 1e-12) return;
        nn = nn.normalize();
        if (nn.dot(a.add(b).add(c).scale(1.0 / 3).subtract(ctr)) < 0) nn = nn.scale(-1);
        quad(a, b, c, c, nn);
    }

    /** Кристальный осколок: ромбовидное лезвие от точки b вдоль dir длиной len; side — подсказка направления ширины. */
    void shard(Vec3 b, Vec3 dir, double len, double w, double t, Vec3 side) {
        Vec3 d = dir.normalize();
        Vec3 s = side.subtract(d.scale(side.dot(d)));
        if (s.lengthSqr() < 1e-6) s = d.cross(new Vec3(0, 1, 0));
        if (s.lengthSqr() < 1e-6) s = d.cross(new Vec3(1, 0, 0));
        s = s.normalize();
        Vec3 n = d.cross(s).normalize();
        Vec3 m = b.add(d.scale(len * 0.38)), tip = b.add(d.scale(len)), ctr = b.add(d.scale(len * 0.4));
        Vec3 m1 = m.add(s.scale(w)), m2 = m.subtract(s.scale(w)), n1 = m.add(n.scale(t)), n2 = m.subtract(n.scale(t));
        tri(b, m1, n1, ctr); tri(b, n1, m2, ctr); tri(b, m2, n2, ctr); tri(b, n2, m1, ctr);
        tri(tip, n1, m1, ctr); tri(tip, m2, n1, ctr); tri(tip, n2, m2, ctr); tri(tip, m1, n2, ctr);
    }
}
