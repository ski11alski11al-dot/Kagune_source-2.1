package dev.kagune.server;

import dev.kagune.net.AnimPacket;
import dev.kagune.net.Net;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import dev.kagune.common.KaguneType;

public final class Util {
    /** Включено на время удара способности: событие урона не накладывает вторую Метку смерти. */
    public static boolean IN_ABILITY = false;
    private Util() { }

    public static boolean valid(LivingEntity e, Player owner) {
        if (e == owner || !e.isAlive() || e instanceof ArmorStand) return false;
        if (e instanceof TamableAnimal t && t.isOwnedBy(owner)) return false;
        if (e instanceof Player o && !owner.canHarmPlayer(o)) return false;
        return !e.isAlliedTo(owner);
    }

    /** Удар способности кагуне: учитывает прокачку силы, пассивки и шанс Метки смерти. */
    public static void hurt(ServerPlayer p, LivingEntity e, float dmg) {
        e.invulnerableTime = 0;
        IN_ABILITY = true;
        try { e.hurt(p.damageSources().playerAttack(p), (float) (dmg * Mods.power(p))); }
        finally { IN_ABILITY = false; }
        DeathMarks.tryApply(p, e);
    }

    public static void push(LivingEntity e, Vec3 from, double strength, double up) {
        Vec3 d = e.position().subtract(from);
        d = new Vec3(d.x, 0, d.z);
        d = d.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : d.normalize();
        e.setDeltaMovement(d.x * strength, up, d.z * strength);
        e.hurtMarked = true;
    }

    public static Vec3 center(LivingEntity e) { return e.getBoundingBox().getCenter(); }

    public static List<LivingEntity> near(ServerPlayer p, double radius) {
        List<LivingEntity> l = new ArrayList<>(p.level().getEntitiesOfClass(LivingEntity.class,
                p.getBoundingBox().inflate(radius), e -> valid(e, p) && e.distanceToSqr(p) <= radius * radius));
        l.sort(Comparator.comparingDouble(e -> e.distanceToSqr(p)));
        return l;
    }

    public static LivingEntity aimed(ServerPlayer p, double range, double maxAngleDeg) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity best = null; double bestA = Math.cos(Math.toRadians(maxAngleDeg));
        for (LivingEntity e : near(p, range)) {
            double c = center(e).subtract(eye).normalize().dot(look);
            if (c > bestA) { bestA = c; best = e; }
        }
        return best;
    }

    public static List<LivingEntity> cone(ServerPlayer p, double range, double halfAngleDeg) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        double min = Math.cos(Math.toRadians(halfAngleDeg));
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : near(p, range)) if (center(e).subtract(eye).normalize().dot(look) >= min) out.add(e);
        return out;
    }

    public static void anim(ServerPlayer p, int code, int dur, Vec3 target, int limb) {
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new AnimPacket(p.getId(), code, dur, target, limb));
    }

    public static ParticleOptions dust(KaguneType t, float scale) { return new DustParticleOptions(new Vector3f(t.r, t.g, t.b), scale); }

    public static void burst(ServerLevel l, ParticleOptions o, Vec3 p, int n, double spread, double speed) {
        l.sendParticles(o, p.x, p.y, p.z, n, spread, spread, spread, speed);
    }

    public static void sound(ServerLevel l, Vec3 p, SoundEvent s, float vol, float pitch) {
        l.playSound(null, p.x, p.y, p.z, s, SoundSource.PLAYERS, vol, pitch);
    }
}
