package dev.kagune.server;

import dev.kagune.KaguneMod;
import dev.kagune.common.KaguneType;
import dev.kagune.common.PlayerData;
import dev.kagune.net.Sync;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = KaguneMod.MODID)
public class ServerEvents {
    private static final long PK_COOLDOWN_MS = 20L * 60 * 1000;

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone e) { PlayerData.copyOnDeath(e.getOriginal(), e.getEntity()); }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            PlayerData.setCrawl(p, false);
            Sync.SURFACE.remove(p.getUUID());
            Sync.broadcast(p);
            Sync.stats(p);
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        Abilities.forget(e.getEntity().getUUID());
        Sync.SURFACE.remove(e.getEntity().getUUID());
        Mods.NIGHTMARE.remove(e.getEntity().getUUID());
        Mods.REBIRTH.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Sync.SURFACE.remove(p.getUUID());
            Mods.NIGHTMARE.remove(p.getUUID());
            Mods.REBIRTH.remove(p.getUUID());
            Sync.broadcast(p);
            Sync.stats(p);
        }
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Sync.broadcast(p);
    }

    @SubscribeEvent
    public static void track(PlayerEvent.StartTracking e) {
        if (e.getEntity() instanceof ServerPlayer viewer && e.getTarget() instanceof ServerPlayer target) Sync.sendTo(viewer, target);
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Abilities.tickTasks();
        DeathMarks.tick();
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.level().isClientSide || !(e.player instanceof ServerPlayer p)) return;
        Abilities.tickCooldowns(p);
        Passives.tick(p);
    }

    /** Многоножка: шанс Метки смерти при ударе мечом (удары способностей обрабатываются отдельно). */
    @SubscribeEvent
    public static void hurt(LivingHurtEvent e) {
        if (Util.IN_ABILITY) return;
        if (e.getSource().getEntity() instanceof ServerPlayer p && e.getSource().getDirectEntity() == p
                && PlayerData.getType(p) == KaguneType.CENTIPEDE && p.getMainHandItem().getItem() instanceof SwordItem) {
            DeathMarks.tryApply(p, e.getEntity());
        }
    }

    /** Очки прокачки: +1 за каждые 30 убитых мобов и +1 за игрока (с одного игрока — раз в 20 минут). */
    @SubscribeEvent
    public static void death(LivingDeathEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || PlayerData.getType(p) == null) return;
        LivingEntity v = e.getEntity();
        if (v == p) return;
        boolean gained = false;
        if (v instanceof Player vp) {
            long now = System.currentTimeMillis();
            CompoundTag pk = PlayerData.pk(p);
            String key = vp.getUUID().toString();
            if (pk.contains(key) && now - pk.getLong(key) < PK_COOLDOWN_MS) {
                p.displayClientMessage(Component.translatable("message.kagune.pkcool"), true);
                return;
            }
            pk.putLong(key, now);
            gained = true;
        } else if (v instanceof Mob) {
            int k = PlayerData.getKills(p) + 1;
            PlayerData.setKills(p, k);
            if (k % 30 == 0) gained = true;
            else Sync.stats(p);
        }
        if (gained) {
            PlayerData.setPoints(p, PlayerData.getPoints(p) + 1);
            Sync.stats(p);
            p.displayClientMessage(Component.translatable("message.kagune.point"), true);
        }
    }
}
