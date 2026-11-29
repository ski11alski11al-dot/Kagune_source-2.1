package dev.kagune.client;

import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Пассивка: лёгкое покраснение экрана и чёрные «нервы» по краям, как вокруг глаза гуля. */
public final class PassiveOverlay {
    private static final List<float[]> VEINS = new ArrayList<>();   // x0,y0,x1,y1,width (нормированные координаты)
    static {
        Random r = new Random(77);
        for (int i = 0; i < 30; i++) {
            int edge = r.nextInt(4);
            double s = r.nextDouble();
            double x = edge == 0 ? s : edge == 1 ? s : edge == 2 ? 0 : 1;
            double y = edge == 0 ? 0 : edge == 1 ? 1 : s;
            double ix = edge == 2 ? 1 : edge == 3 ? -1 : 0, iy = edge == 0 ? 1 : edge == 1 ? -1 : 0;
            double len = 0.05 + r.nextDouble() * 0.11;
            addVein(r, x, y, ix, iy, len, 2, 0);
        }
    }
    private PassiveOverlay() { }

    private static void addVein(Random r, double x, double y, double ix, double iy, double len, int w, int depth) {
        int segs = 6;
        for (int s = 0; s < segs; s++) {
            double step = len / segs;
            double nx = x + ix * step + (r.nextDouble() - 0.5) * step * 1.6 * Math.abs(iy);
            double ny = y + iy * step + (r.nextDouble() - 0.5) * step * 1.6 * Math.abs(ix);
            VEINS.add(new float[]{(float) x, (float) y, (float) nx, (float) ny, s < 3 ? w : 1});
            if (depth < 1 && s == 2 && r.nextBoolean())
                addVein(r, nx, ny, ix + (r.nextDouble() - 0.5) * 1.4, iy + (r.nextDouble() - 0.5) * 1.4, len * 0.5, 1, depth + 1);
            x = nx; y = ny;
        }
    }

    public static void render(GuiGraphics g, int w, int h, long gameTime, float pt) {
        float since = gameTime + pt - ClientData.passiveSince;
        double pulse = 0.8 + 0.2 * Math.sin((gameTime + pt) * 0.15);
        int a = (int) (70 * pulse);
        // краснота по краям
        int band = Math.max(20, h / 8);
        g.fillGradient(0, 0, w, band, (a << 24) | 0x8B0000, 0x008B0000);
        g.fillGradient(0, h - band, w, h, 0x008B0000, (a << 24) | 0x8B0000);
        int side = Math.max(24, w / 14);
        for (int i = 0; i < side; i += 2) {
            int c = ((int) (a * (1 - i / (double) side)) << 24) | 0x8B0000;
            g.fill(i, 0, i + 2, h, c);
            g.fill(w - i - 2, 0, w - i, h, c);
        }
        // вспышка при включении пассивки
        if (since >= 0 && since < 24) g.fill(0, 0, w, h, ((int) (70 * (1 - since / 24f)) << 24) | 0xA00000);
        // чёрные нервы
        int va = (int) (0xDD * Math.min(1f, 0.6f + 0.4f * (float) pulse));
        for (float[] v : VEINS) {
            int x0 = (int) (v[0] * w), y0 = (int) (v[1] * h), x1 = (int) (v[2] * w), y1 = (int) (v[3] * h);
            int steps = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)) / 2);
            int t = (int) v[4];
            for (int i = 0; i <= steps; i++) {
                int x = x0 + (x1 - x0) * i / steps, y = y0 + (y1 - y0) * i / steps;
                g.fill(x, y, x + t + 1, y + t + 1, va << 24);
            }
        }
    }
}
