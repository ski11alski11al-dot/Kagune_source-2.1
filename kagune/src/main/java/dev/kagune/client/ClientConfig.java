package dev.kagune.client;

import net.minecraftforge.common.ForgeConfigSpec;

/** Клиентская настройка (сохраняется в файле конфигурации). */
public final class ClientConfig {
    public static final ForgeConfigSpec SPEC;
    /** true: от первого лица кагуне чуть видны по краям при ходьбе; false: видны только во время атак. */
    public static final ForgeConfigSpec.BooleanValue SHOW_IDLE_FP;
    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        SHOW_IDLE_FP = b.comment("Show kagune at the screen edges in first person while just walking (they are always shown during attacks)")
                .define("showIdleKaguneInFirstPerson", true);
        SPEC = b.build();
    }
    private ClientConfig() { }
}
