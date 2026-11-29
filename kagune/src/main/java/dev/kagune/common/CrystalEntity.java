package dev.kagune.common;

import dev.kagune.KaguneMod;
import dev.kagune.server.Util;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

/** Красный кристалл Укаку: летит, бьёт врага; метеорные кристаллы взрываются по области. */
public class CrystalEntity extends Projectile {
    public float damage = 4f;
    public double gravity = 0;
    public float aoe = 0;
    public int life = 60;
    private static final DustParticleOptions DUST = new DustParticleOptions(new Vector3f(0.65f, 0.1f, 0.35f), 1.0f);

    public CrystalEntity(EntityType<? extends CrystalEntity> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData() { }

    @Override
    protected boolean canHitEntity(Entity e) {
        if (!super.canHitEntity(e)) return false;
        return !(getOwner() instanceof Player o) || (e instanceof LivingEntity le && Util.valid(le, o));
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement();
        if (!level().isClientSide) {
            HitResult hr = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hr.getType() != HitResult.Type.MISS) onHit(hr);
            if (tickCount > life || getY() < level().getMinBuildHeight() - 8) discard();
        } else {
            level().addParticle(DUST, getX(), getY(), getZ(), 0, 0, 0);
        }
        setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
        setDeltaMovement(v.x, v.y - gravity, v.z);
        updateRotation();
    }

    @Override
    protected void onHitEntity(EntityHitResult r) {
        if (level().isClientSide) return;
        if (aoe > 0) { explode(r.getLocation()); return; }
        if (r.getEntity() instanceof LivingEntity le) {
            le.invulnerableTime = 0;
            le.hurt(damageSources().thrown(this, getOwner()), damage);
        }
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult r) {
        if (level().isClientSide) return;
        if (aoe > 0) explode(r.getLocation()); else discard();
    }

    private void explode(Vec3 pos) {
        if (level() instanceof ServerLevel sl && getOwner() instanceof Player o) {
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(aoe + 0.5).move(pos.subtract(position())), x -> Util.valid(x, o))) {
                if (e.position().distanceTo(pos) <= aoe + 1) { e.invulnerableTime = 0; e.hurt(damageSources().thrown(this, o), damage); }
            }
            sl.sendParticles(DUST, pos.x, pos.y + 0.2, pos.z, 25, aoe * 0.4, 0.3, aoe * 0.4, 0.15);
            sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.0f, 0.6f);
        }
        discard();
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }

    public static CrystalEntity create(Level level) { return new CrystalEntity(KaguneMod.CRYSTAL.get(), level); }
}
