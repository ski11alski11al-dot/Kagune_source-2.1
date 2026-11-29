package dev.kagune.server;

import dev.kagune.common.KaguneType;
import dev.kagune.common.PlayerData;
import dev.kagune.common.Upgrades;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.UUID;

/** Пассивные способности (без перезарядки) и постоянные бонусы прокачки. */
public final class Passives {
    private static final UUID SPEED = UUID.fromString("a1d7c1f0-6a52-4b1f-9a0e-1e6c4a9b7d01");
    private static final UUID DAMAGE = UUID.fromString("a1d7c1f0-6a52-4b1f-9a0e-1e6c4a9b7d02");
    private static final UUID KNOCK = UUID.fromString("a1d7c1f0-6a52-4b1f-9a0e-1e6c4a9b7d03");
    private Passives() { }

    private static void mod(ServerPlayer p, Attribute a, UUID id, String name, double v, AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(a);
        if (inst == null) return;
        AttributeModifier cur = inst.getModifier(id);
        if (v <= 0) { if (cur != null) inst.removeModifier(id); return; }
        if (cur == null || Math.abs(cur.getAmount() - v) > 1e-6) {
            if (cur != null) inst.removeModifier(id);
            inst.addTransientModifier(new AttributeModifier(id, name, v, op));
        }
    }

    private static void hidden(ServerPlayer p, MobEffect e, int amp) {
        MobEffectInstance cur = p.getEffect(e);
        if (cur == null || cur.getDuration() < 20 || cur.getAmplifier() < amp)
            p.addEffect(new MobEffectInstance(e, 40, amp, true, false, false));
    }

    public static void tick(ServerPlayer p) {
        KaguneType t = PlayerData.getType(p);
        boolean low = Mods.passive(p);
        boolean cent = t == KaguneType.CENTIPEDE;
        boolean night = cent && Mods.nightmare(p), reb = cent && Mods.rebirth(p);

        // скорость: пассивки + прокачка + Кошмар
        double speed = Upgrades.bonus(1, PlayerData.getLevel(p, 1));
        if (low && (t == KaguneType.RINKAKU || t == KaguneType.UKAKU)) speed += 0.3;
        if (low && cent) speed += 0.4;
        if (night) speed += 0.10;
        if (t == null) speed = 0;
        mod(p, Attributes.MOVEMENT_SPEED, SPEED, "kagune_speed", speed, AttributeModifier.Operation.MULTIPLY_TOTAL);

        // урон оружия: пассивки Ринкаку/Многоножки, Кошмар, Перерождение
        double dmg = 0;
        if (low && t == KaguneType.RINKAKU) dmg += 0.5;
        if (low && cent) dmg += 0.5;
        if (night) dmg += 0.15;
        if (reb) dmg += 0.10;
        mod(p, Attributes.ATTACK_DAMAGE, DAMAGE, "kagune_damage", dmg, AttributeModifier.Operation.MULTIPLY_TOTAL);

        mod(p, Attributes.KNOCKBACK_RESISTANCE, KNOCK, "kagune_knock", (low && t == KaguneType.KOUKAKU) ? 0.6 : 0,
                AttributeModifier.Operation.ADDITION);

        if (p.tickCount % 10 != 0) return;
        if (low && t == KaguneType.UKAKU) hidden(p, MobEffects.JUMP, 1);
        if (low && t == KaguneType.KOUKAKU) hidden(p, MobEffects.DAMAGE_RESISTANCE, 0);
        if (low && t == KaguneType.NORO) { hidden(p, MobEffects.REGENERATION, 1); hidden(p, MobEffects.DAMAGE_RESISTANCE, 0); }
        if (night) {   // владелец Кошмара невосприимчив к его эффектам
            p.removeEffect(MobEffects.BLINDNESS);
            p.removeEffect(MobEffects.WEAKNESS);
        }
    }
}
