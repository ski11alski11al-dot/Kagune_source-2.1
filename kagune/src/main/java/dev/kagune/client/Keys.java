package dev.kagune.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

/** Категория в настройках: «Tokyo Ghoul — Kagune Controls». Все клавиши переназначаются. */
public class Keys {
    public static final String CAT = "key.categories.kagune";
    public static final KeyMapping WHEEL = k("key.kagune.wheel", GLFW.GLFW_KEY_R);
    public static final KeyMapping USE = k("key.kagune.use", GLFW.GLFW_KEY_Z);
    /** K (в русской раскладке — Л, это одна и та же клавиша). */
    public static final KeyMapping UPGRADE = k("key.kagune.upgrade", GLFW.GLFW_KEY_K);
    public static final KeyMapping[] SKILL = {
            k("key.kagune.skill1", GLFW.GLFW_KEY_X), k("key.kagune.skill2", GLFW.GLFW_KEY_C),
            k("key.kagune.skill3", GLFW.GLFW_KEY_V), k("key.kagune.skill4", GLFW.GLFW_KEY_B),
            k("key.kagune.skill5", GLFW.GLFW_KEY_G), k("key.kagune.skill6", GLFW.GLFW_KEY_H)};
    /** Вкл/выкл показ кагуне от первого лица при обычной ходьбе (во время атак видны всегда). */
    public static final KeyMapping TOGGLE_FP = k("key.kagune.fp", GLFW.GLFW_KEY_J);
    /** Клавиша «Ё» (физически — левее единицы, GLFW «grave accent»). */
    public static final KeyMapping CRAWL = k("key.kagune.crawl", GLFW.GLFW_KEY_GRAVE_ACCENT);

    private static KeyMapping k(String name, int key) { return new KeyMapping(name, InputConstants.Type.KEYSYM, key, CAT); }
}
