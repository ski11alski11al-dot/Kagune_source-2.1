package dev.kagune.client;

import dev.kagune.KaguneMod;
import dev.kagune.common.KaguneType;
import dev.kagune.common.Upgrades;
import dev.kagune.net.Net;
import dev.kagune.net.UpgradePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Random;

/** Прокачка (K / Л). У каждого кагуне свой стиль: кровь, кристаллы, сталь, плоть, хитин. */
public class UpgradeScreen extends Screen {
    private record Theme(int bgTop, int bgBot, int border, int borderDim, int vein, int text, int title, int pipOn, int pipOff, int style) { }

    private static final Theme[] THEMES = {
            new Theme(0xF0140206, 0xF0400612, 0xFFD02838, 0xFF6A1018, 0xB01020, 0xFFFF6070, 0xFFD02838, 0xFFD01428, 0xFF2A0A10, 0), // Ринкаку: кровь
            new Theme(0xF0120410, 0xF03A0A2A, 0xFFC040A0, 0xFF601850, 0x9A2068, 0xFFE070C0, 0xFFD050B0, 0xFFD84AA0, 0xFF2A0C26, 1), // Укаку: кристаллы
            new Theme(0xF0060A12, 0xF0122338, 0xFF6FA0E0, 0xFF2C4468, 0x4A78B0, 0xFF9CC8FF, 0xFF78AEEA, 0xFF78AEEA, 0xFF14202E, 2), // Коукаку: сталь
            new Theme(0xF0080414, 0xF0261040, 0xFF9A5AE0, 0xFF442870, 0x7A44C0, 0xFFC090FF, 0xFFA66CF0, 0xFFA05AE8, 0xFF1E1030, 3), // Норо: плоть
            new Theme(0xF0080204, 0xF02E0814, 0xFFC02050, 0xFF601028, 0xA01838, 0xFFFF5878, 0xFFC02858, 0xFFD82A58, 0xFF260A12, 4)  // Многоножка: хитин
    };
    private static final int PURPLE = 0xFF8A46C8;

    private final KaguneType type;
    private final Theme th;
    private int hovered = -1;

    public UpgradeScreen(KaguneType type) { super(Component.literal("upgrade")); this.type = type; this.th = THEMES[type.ordinal()]; }

    @Override public boolean isPauseScreen() { return false; }

    private static ResourceLocation tex(String p) { return new ResourceLocation(KaguneMod.MODID, "textures/gui/" + p + ".png"); }

    private static void line(GuiGraphics g, int x0, int y0, int x1, int y1, int c, int t) {
        int steps = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)) / 2);
        for (int i = 0; i <= steps; i++) {
            int x = x0 + (x1 - x0) * i / steps, y = y0 + (y1 - y0) * i / steps;
            g.fill(x - t, y - t, x + t + 1, y + t + 1, c);
        }
    }

    private static void diamond(GuiGraphics g, int x, int y, int r, int c) {
        for (int dy = -r; dy <= r; dy++) { int w = r - Math.abs(dy); g.fill(x - w, y + dy, x + w + 1, y + dy + 1, c); }
    }

    private int alpha(int a) { return (a << 24) | (th.vein & 0xFFFFFF); }

    // ---------------------------------------------------------------- фон и украшения под стиль
    private void decor(GuiGraphics g, long ms) {
        g.fillGradient(0, 0, width, height, th.bgTop, th.bgBot);
        Random r = new Random(11);
        switch (th.style) {
            case 0, 4 -> {                                       // капающая кровь / чёрно-красная слизь
                for (int i = 0; i < 46; i++) {
                    int x = r.nextInt(width), base = 10 + r.nextInt(70);
                    int len = base + (int) (8 * Math.sin(ms * 0.0015 + i));
                    g.fill(x, 0, x + 3, len, th.borderDim);
                    g.fill(x - 1, len, x + 4, len + 4, th.border);
                }
                if (th.style == 4) {                             // цепочки хитина по краям
                    for (int y = 6; y < height; y += 14) {
                        WheelScreen.circle(g, 8, y, 3, th.borderDim); WheelScreen.circle(g, width - 8, y, 3, th.borderDim);
                        g.fill(12, y, 16, y + 1, PURPLE); g.fill(width - 16, y, width - 12, y + 1, PURPLE);
                    }
                }
            }
            case 1 -> {                                          // падающие кристаллы
                for (int i = 0; i < 42; i++) {
                    int x = r.nextInt(width), rr = 3 + r.nextInt(4);
                    double sp = 0.02 + r.nextDouble() * 0.04;
                    int y = (int) ((ms * sp + r.nextInt(height + 40)) % (height + 40)) - 20;
                    diamond(g, x, y, rr, (0x99 << 24) | (th.border & 0xFFFFFF));
                    diamond(g, x, y, Math.max(1, rr - 2), 0xCCFFFFFF);
                }
            }
            case 2 -> {                                          // стальные планки, заклёпки, линии развёртки
                g.fill(0, 0, width, 14, th.borderDim); g.fill(0, height - 14, width, height, th.borderDim);
                g.fill(0, 14, width, 16, th.border); g.fill(0, height - 16, width, height - 14, th.border);
                for (int x = 10; x < width; x += 28) { g.fill(x, 5, x + 4, 9, th.border); g.fill(x, height - 9, x + 4, height - 5, th.border); }
                for (int y = 16; y < height - 16; y += 4) g.fill(0, y, width, y + 1, 0x0C9CC8FF);
            }
            default -> {                                         // плоть: поднимающиеся споры
                for (int i = 0; i < 36; i++) {
                    int rr = 2 + r.nextInt(3);
                    double sp = 0.015 + r.nextDouble() * 0.03;
                    int y = height - (int) ((ms * sp + r.nextInt(height + 40)) % (height + 40)) + 10;
                    int x = r.nextInt(width) + (int) (12 * Math.sin(ms * 0.001 + i));
                    WheelScreen.circle(g, x, y, rr, alpha(0x66));
                }
            }
        }
    }

    private void veins(GuiGraphics g, int cx, int cy, int[][] pos, long ms) {
        for (int b = 0; b < 4; b++) {
            Random vr = new Random(b * 7 + 3);
            int tx = pos[b][0], ty = pos[b][1];
            int pulse = 0x66 + (int) (0x30 * Math.sin(ms * 0.004 + b));
            switch (th.style) {
                case 0 -> {                                      // кровеносные сосуды
                    int px = cx, py = cy;
                    for (int s = 1; s <= 8; s++) {
                        int nx = cx + (tx - cx) * s / 8 + vr.nextInt(15) - 7, ny = cy + (ty - cy) * s / 8 + vr.nextInt(15) - 7;
                        line(g, px, py, nx, ny, alpha(pulse), 1);
                        if (s % 3 == 0) line(g, nx, ny, nx + vr.nextInt(41) - 20, ny + vr.nextInt(41) - 20, alpha(0x44), 1);
                        px = nx; py = ny;
                    }
                }
                case 1 -> {                                      // острые изломы кристаллических жил
                    int px = cx, py = cy;
                    for (int s = 1; s <= 4; s++) {
                        int nx = cx + (tx - cx) * s / 4 + (s == 4 ? 0 : vr.nextInt(37) - 18), ny = cy + (ty - cy) * s / 4 + (s == 4 ? 0 : vr.nextInt(37) - 18);
                        line(g, px, py, nx, ny, alpha(pulse), 1);
                        diamond(g, nx, ny, 3, th.border);
                        px = nx; py = ny;
                    }
                }
                case 2 -> {                                      // прямые «швы» брони под прямым углом
                    line(g, cx, cy, tx, cy, alpha(pulse), 1);
                    line(g, tx, cy, tx, ty, alpha(pulse), 1);
                    g.fill(tx - 3, cy - 3, tx + 4, cy + 4, th.border);
                    for (int s = 1; s < 5; s++) g.fill(cx + (tx - cx) * s / 5 - 1, cy - 3, cx + (tx - cx) * s / 5 + 2, cy + 4, th.borderDim);
                }
                case 3 -> {                                      // извивающиеся щупальца
                    double len = Math.hypot(tx - cx, ty - cy), nx0 = -(ty - cy) / len, ny0 = (tx - cx) / len;
                    int px = cx, py = cy;
                    for (int s = 1; s <= 16; s++) {
                        double u = s / 16.0, w = 9 * Math.sin(u * 7 + ms * 0.003 + b) * Math.sin(Math.PI * u);
                        int nx = (int) (cx + (tx - cx) * u + nx0 * w), ny = (int) (cy + (ty - cy) * u + ny0 * w);
                        line(g, px, py, nx, ny, alpha(pulse), 1 + (s < 6 ? 1 : 0));
                        if (s % 4 == 0) WheelScreen.circle(g, nx, ny, 3, alpha(0x99));
                        px = nx; py = ny;
                    }
                }
                default -> {                                     // сегменты многоножки с ножками
                    double len = Math.hypot(tx - cx, ty - cy), ux = (tx - cx) / len, uy = (ty - cy) / len;
                    for (double d = 22; d < len - 20; d += 11) {
                        int x = (int) (cx + ux * d), y = (int) (cy + uy * d);
                        WheelScreen.circle(g, x, y, 4, alpha(pulse + 0x30));
                        line(g, x, y, (int) (x - uy * 8 - ux * 3), (int) (y + ux * 8 - uy * 3), PURPLE, 0);
                        line(g, x, y, (int) (x + uy * 8 - ux * 3), (int) (y - ux * 8 - uy * 3), PURPLE, 0);
                    }
                }
            }
        }
    }

    private void corners(GuiGraphics g, int x, int y, boolean hov) {
        int c = hov ? 0xFFFFFFFF : th.border;
        switch (th.style) {
            case 1 -> { for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2) diamond(g, x + sx * 90, y + sy * 38, 4, c); }
            case 2 -> {
                for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2) {
                    int cx = x + sx * 90, cy = y + sy * 38;
                    g.fill(Math.min(cx, cx - sx * 12), cy - (sy > 0 ? 1 : 0), Math.max(cx, cx - sx * 12), cy + (sy > 0 ? 0 : 2), c);
                    g.fill(cx - (sx > 0 ? 1 : 0), Math.min(cy, cy - sy * 12), cx + (sx > 0 ? 0 : 2), Math.max(cy, cy - sy * 12), c);
                    g.fill(cx - sx * 4 - 1, cy - sy * 4 - 1, cx - sx * 4 + 2, cy - sy * 4 + 2, c);
                }
            }
            case 3 -> g.renderOutline(x - 88, y - 36, 176, 72, th.borderDim);
            case 4 -> { for (int k = 0; k < 15; k++) g.fill(x - 88 + k * 12, y - 42, x - 86 + k * 12, y - 38, PURPLE); }
            default -> { }
        }
    }

    private void pip(GuiGraphics g, int x, int y, boolean on) {
        int c = on ? th.pipOn : th.pipOff;
        switch (th.style) {
            case 0 -> { WheelScreen.circle(g, x + 4, y - 3, 4, c); if (on) g.fill(x + 3, y - 10, x + 5, y - 6, c); }
            case 1 -> diamond(g, x + 4, y - 3, 5, c);
            case 2 -> { g.fill(x, y - 7, x + 9, y + 2, c); if (on) g.fill(x + 3, y - 4, x + 6, y - 1, 0xFFFFFFFF); }
            case 3 -> { WheelScreen.circle(g, x + 4, y - 3, 5, th.borderDim); WheelScreen.circle(g, x + 4, y - 3, 3, c); }
            default -> { g.fill(x, y - 6, x + 9, y, c); g.fill(x - 2, y - 5, x, y - 3, PURPLE); g.fill(x + 9, y - 5, x + 11, y - 3, PURPLE); }
        }
    }

    // ---------------------------------------------------------------- экран
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        long ms = System.currentTimeMillis();
        decor(g, ms);
        int cx = width / 2, cy = height / 2 + 6;
        g.drawCenteredString(font, Component.translatable("kagune.up.title." + type.id), cx, 20, th.title);
        g.drawCenteredString(font, Component.translatable("kagune.up.points", ClientData.points), cx, 33, 0xFFFFFFFF);
        g.drawCenteredString(font, Component.translatable("kagune.up.kills", ClientData.kills), cx, 45, 0xFFAA8888);

        int[][] pos = {{cx - 200, cy - 75}, {cx + 200, cy - 75}, {cx - 200, cy + 75}, {cx + 200, cy + 75}};
        hovered = -1;
        for (int b = 0; b < 4; b++) if (Math.abs(mx - pos[b][0]) < 90 && Math.abs(my - pos[b][1]) < 38) hovered = b;
        veins(g, cx, cy, pos, ms);

        WheelScreen.circle(g, cx, cy, 40, th.border);
        WheelScreen.circle(g, cx, cy, 37, 0xFF0A0305);
        g.blit(tex("symbol_" + type.id), cx - 22, cy - 22, 44, 44, 0, 0, 64, 64, 64, 64);

        for (int b = 0; b < 4; b++) {
            int x = pos[b][0], y = pos[b][1];
            int lvl = ClientData.LEVELS[b], max = Upgrades.max(b);
            boolean can = lvl < max && ClientData.points >= Upgrades.COST[b][lvl];
            boolean hov = b == hovered;
            g.fill(x - 90, y - 38, x + 90, y + 38, th.bgTop);
            g.renderOutline(x - 90, y - 38, 180, 76, hov ? 0xFFFFFFFF : can ? th.border : th.borderDim);
            corners(g, x, y, hov);
            g.blit(tex("up_" + Upgrades.NAMES[b] + "_" + type.id), x - 84, y - 30, 32, 32, 0, 0, 32, 32, 32, 32);
            g.drawString(font, Component.translatable("kagune.up." + Upgrades.NAMES[b] + ".name"), x - 48, y - 32, 0xFFFFFF, false);
            g.drawString(font, Component.translatable("kagune.up." + Upgrades.NAMES[b] + ".desc"), x - 48, y - 21, 0xFF998888, false);
            for (int k = 0; k < max; k++) pip(g, x - 48 + k * 14, y - 3, k < lvl);
            int shown = (int) Math.round(Upgrades.bonus(b, lvl) * 100);
            g.drawString(font, "+" + shown + "%", x + 52, y - 8, th.text, false);
            if (lvl < max) {
                int inc = (int) Math.round(Upgrades.INC[b][lvl] * 100);
                g.drawString(font, Component.translatable("kagune.up.cost", Upgrades.COST[b][lvl]).append(" (+" + inc + "%)"), x - 84, y + 10, can ? 0xFFFFD070 : 0xFF887777, false);
                if (hov) g.drawString(font, Component.translatable("kagune.up.click"), x - 84, y + 24, 0xFFAAAAAA, false);
            } else {
                g.drawString(font, Component.translatable("kagune.up.max"), x - 84, y + 10, th.text, false);
            }
        }
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 && hovered >= 0) { Net.CHANNEL.sendToServer(new UpgradePacket(hovered)); return true; }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (Keys.UPGRADE.matches(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }
}
