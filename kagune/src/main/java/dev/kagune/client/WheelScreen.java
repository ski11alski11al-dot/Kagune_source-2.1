package dev.kagune.client;

import dev.kagune.KaguneMod;
import dev.kagune.common.KaguneType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** Колесо способностей (R): круглые слоты вокруг символа кагуне; последний — пассивная способность. */
public class WheelScreen extends Screen {
    private static final int[] ACCENT = {0xFF8A0F1A, 0xFF9A2266, 0xFF5577AA, 0xFF5A2290, 0xFFA01840};
    private final KaguneType type;
    private int hovered = -1;

    public WheelScreen(KaguneType type) { super(Component.literal("wheel")); this.type = type; }

    @Override public boolean isPauseScreen() { return false; }

    private static ResourceLocation tex(String path) { return new ResourceLocation(KaguneMod.MODID, "textures/gui/" + path + ".png"); }

    static void circle(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int w = (int) Math.sqrt((double) r * r - (double) dy * dy);
            g.fill(cx - w, cy + dy, cx + w, cy + dy + 1, color);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        int n = type.active + 1;                       // активные + пассивная
        int cx = width / 2, cy = height / 2 - 14;
        int accent = ACCENT[type.ordinal()];
        int ring = n > 6 ? 92 : 86, rs = n > 6 ? 23 : 25;
        g.fill(0, 0, width, height, 0x88000000);

        double dx = mx - cx, dy = my - cy;
        hovered = -1;
        double dist = Math.hypot(dx, dy);
        if (dist > 36 && dist < 150) {
            double ang = Math.atan2(dx, -dy);
            if (ang < 0) ang += Math.PI * 2;
            hovered = (int) Math.round(ang / (Math.PI * 2 / n)) % n;
        }

        circle(g, cx, cy, 44, accent);
        circle(g, cx, cy, 41, 0xF0080406);
        g.blit(tex("symbol_" + type.id), cx - 24, cy - 24, 48, 48, 0, 0, 64, 64, 64, 64);

        long now = Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime();
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            int ix = cx + (int) Math.round(Math.sin(a) * ring), iy = cy - (int) Math.round(Math.cos(a) * ring);
            boolean hov = i == hovered, sel = i == ClientData.selected;
            circle(g, ix, iy, hov ? rs + 2 : rs, hov ? 0xFFE8E8EE : sel ? 0xFFFFFFFF : accent);
            circle(g, ix, iy, hov ? rs - 1 : rs - 3, 0xF0080406);
            ResourceLocation icon = i < type.active ? tex(type.id + "_" + i) : tex("passive");
            g.blit(icon, ix - 16, iy - 16, 32, 32, 0, 0, 32, 32, 32, 32);
            if (i < type.active) {
                long rem = ClientData.END[i] - now;
                if (rem > 0) {
                    circle(g, ix, iy, rs - 3, 0xAA000000);
                    g.drawCenteredString(font, String.valueOf((int) Math.ceil(rem / 20.0)), ix, iy - 4, 0xFFFFFF);
                }
            }
        }

        if (hovered >= 0) {
            boolean passive = hovered == type.active;
            String key = "kagune." + type.id + "." + hovered;
            int ty = cy + 118;
            g.drawCenteredString(font, Component.translatable(key + ".name"), cx, ty, 0xFFFFFF);
            List<FormattedCharSequence> lines = font.split(Component.translatable(key + ".desc"), 260);
            int yy = ty + 12;
            for (FormattedCharSequence l : lines) { g.drawCenteredString(font, l, cx, yy, 0xBBBBBB); yy += 10; }
            Component info;
            if (passive) info = Component.translatable("kagune.wheel.passive");
            else {
                long rem = ClientData.END[hovered] - now;
                info = Component.translatable("kagune.wheel.cooldown",
                        rem > 0 ? String.format("%.1f", rem / 20f) : String.valueOf(type.cooldown[hovered] / 20));
            }
            g.drawCenteredString(font, info, cx, yy + 2, passive ? 0xCCCCCC : 0xFFD070);
            if (!passive) g.drawCenteredString(font, Component.translatable("kagune.wheel.select"), cx, yy + 14, 0x888888);
        }
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 && hovered >= 0 && hovered < type.active) {
            ClientData.selected = hovered;
            onClose();
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (Keys.WHEEL.matches(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }
}
