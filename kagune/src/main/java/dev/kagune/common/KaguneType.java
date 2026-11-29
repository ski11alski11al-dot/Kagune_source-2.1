package dev.kagune.common;

/** Типы кагуне. Перезарядки в тиках (20 = 1 с), ни одна активная не больше 30 с. */
public enum KaguneType {
    //         id          R      G      B    акт. порог   цвет в чате  перезарядки способностей 1..6
    RINKAKU("rinkaku", 0.48f, 0.03f, 0.06f, 5, 0.5f, 0xC0202E, new int[]{80, 200, 160, 500, 600, 0}),
    UKAKU("ukaku", 0.60f, 0.07f, 0.30f, 5, 0.5f, 0xD0307A, new int[]{100, 160, 360, 500, 600, 0}),
    KOUKAKU("koukaku", 0.27f, 0.42f, 0.65f, 5, 0.4f, 0x5B8FD6, new int[]{400, 300, 500, 360, 600, 0}),
    NORO("noro", 0.30f, 0.08f, 0.45f, 5, 0.3f, 0x8A4AD0, new int[]{80, 200, 400, 440, 600, 0}),
    CENTIPEDE("centipede", 0.55f, 0.05f, 0.20f, 6, 0.4f, 0xB01C45, new int[]{100, 200, 80, 600, 240, 600});

    public final String id;
    public final float r, g, b;
    public final int active;          // число активных способностей
    public final float passiveFrac;   // пассивка включается при здоровье ниже этой доли
    public final int chatColor;
    public final int[] cooldown;

    KaguneType(String id, float r, float g, float b, int active, float passiveFrac, int chatColor, int[] cooldown) {
        this.id = id; this.r = r; this.g = g; this.b = b; this.active = active;
        this.passiveFrac = passiveFrac; this.chatColor = chatColor; this.cooldown = cooldown;
    }

    /** Режим передвижения есть только у щупалец и многоножек; у крыльев Укаку и брони Коукаку его нет. */
    public boolean canCrawl() { return this == RINKAKU || this == NORO || this == CENTIPEDE; }

    public static KaguneType byIndex(int i) {
        KaguneType[] v = values();
        return i >= 0 && i < v.length ? v[i] : null;
    }
}
