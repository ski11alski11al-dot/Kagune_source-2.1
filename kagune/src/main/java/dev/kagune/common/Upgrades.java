package dev.kagune.common;

/** Ветки прокачки: 0 дальность, 1 скорость, 2 сила, 3 перезарядка. Бонусы уровней складываются. */
public final class Upgrades {
    public static final String[] NAMES = {"range", "speed", "power", "cd"};
    public static final double[][] INC = {{0.10, 0.10, 0.20}, {0.10, 0.20}, {0.10, 0.15, 0.20}, {0.10, 0.15}};
    public static final int[][] COST = {{1, 1, 2}, {2, 2}, {2, 3, 5}, {3, 5}};
    private Upgrades() { }

    public static int max(int branch) { return INC[branch].length; }

    public static double bonus(int branch, int level) {
        double s = 0;
        for (int i = 0; i < Math.min(level, INC[branch].length); i++) s += INC[branch][i];
        return s;
    }
}
