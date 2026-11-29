package dev.kagune.server;

import dev.kagune.common.KaguneType;
import dev.kagune.common.PlayerData;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Метка смерти: 3 секунды по 10% максимального здоровья жертвы в секунду (всего 30%). */
public final class DeathMarks {
    private static final class Mark { LivingEntity target; ServerPlayer by; int ticks = 60; }
    private static final List<Mark> MARKS = new ArrayList<>();
    private static final Random R = new Random();
    private static final DustParticleOptions DUST = new DustParticleOptions(new Vector3f(0.25f, 0.0f, 0.08f), 1.4f);
    private DeathMarks() { }

    /** Шанс метки: 60% при пассивке, 30% при перерождении (вместе — вероятности объединяются). */
    public static void tryApply(ServerPlayer p, LivingEntity e) {
        if (PlayerData.getType(p) != KaguneType.CENTIPEDE || !e.isAlive()) return;
        double miss = 1;
        if (Mods.passive(p)) miss *= 0.4;
        if (Mods.rebirth(p)) miss *= 0.7;
        if (miss >= 1 || R.nextDouble() < miss) return;
        for (Mark m : MARKS) if (m.target == e) { m.ticks = 60; m.by = p; return; }
        Mark m = new Mark(); m.target = e; m.by = p;
        MARKS.add(m);
    }

    public static void tick() {
        Iterator<Mark> it = MARKS.iterator();
        while (it.hasNext()) {
            Mark m = it.next();
            if (!m.target.isAlive() || m.target.isRemoved()) { it.remove(); continue; }
            if (m.target.level() instanceof ServerLevel l && m.ticks % 5 == 0) {
                Vec3 c = m.target.getBoundingBox().getCenter();
                l.sendParticles(DUST, c.x, c.y, c.z, 3, 0.3, 0.5, 0.3, 0.01);
            }
            m.ticks--;
            if (m.ticks == 40 || m.ticks == 20 || m.ticks <= 0) {
                m.target.invulnerableTime = 0;
                Util.IN_ABILITY = true;
                try { m.target.hurt(m.by.damageSources().indirectMagic(m.by, m.by), m.target.getMaxHealth() * 0.10f); }
                finally { Util.IN_ABILITY = false; }
            }
            if (m.ticks <= 0) it.remove();
        }
    }
}
