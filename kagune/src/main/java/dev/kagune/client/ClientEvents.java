package dev.kagune.client;

import dev.kagune.KaguneMod;
import dev.kagune.common.KaguneType;
import dev.kagune.net.CrawlPacket;
import dev.kagune.net.Net;
import dev.kagune.net.UsePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.Random;

@Mod.EventBusSubscriber(modid = KaguneMod.MODID, value = Dist.CLIENT)
public class ClientEvents {
    private static boolean noGrav = false;
    private static int hop = 0;
    private static final Random R = new Random();
    private static final DustParticleOptions BLOOD = new DustParticleOptions(new Vector3f(0.55f, 0.0f, 0.05f), 1.0f);

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        ClientData.tick();
        boolean ok = mc.player != null && mc.screen == null;
        KaguneType type = ClientData.localType();

        while (Keys.WHEEL.consumeClick()) if (ok && type != null) mc.setScreen(new WheelScreen(type));
        while (Keys.UPGRADE.consumeClick()) if (ok && type != null) mc.setScreen(new UpgradeScreen(type));
        while (Keys.TOGGLE_FP.consumeClick()) {
            if (mc.player == null) continue;
            boolean v = !ClientConfig.SHOW_IDLE_FP.get();
            ClientConfig.SHOW_IDLE_FP.set(v);
            ClientConfig.SHOW_IDLE_FP.save();
            mc.player.displayClientMessage(Component.translatable(v ? "message.kagune.fp.on" : "message.kagune.fp.off"), true);
        }
        while (Keys.USE.consumeClick()) if (ok && type != null) Net.CHANNEL.sendToServer(new UsePacket(ClientData.selected));
        for (int i = 0; i < 6; i++)
            while (Keys.SKILL[i].consumeClick()) if (ok && type != null && i < type.active) Net.CHANNEL.sendToServer(new UsePacket(i));
        while (Keys.CRAWL.consumeClick()) {
            if (!ok || type == null) continue;
            if (!type.canCrawl()) {
                ClientData.localCrawl = false;
                mc.player.displayClientMessage(Component.translatable("message.kagune.nocrawl"), true);
                continue;
            }
            ClientData.localCrawl = !ClientData.localCrawl;
            ClientData.localSurface = 0;
            Net.CHANNEL.sendToServer(new CrawlPacket(ClientData.localCrawl, 0));
            mc.player.displayClientMessage(Component.translatable(ClientData.localCrawl ? "message.kagune.crawl.on" : "message.kagune.crawl.off"), true);
        }

        // кровоточащие многоножки при «Кровавом перерождении» (видят все)
        if (mc.level != null && mc.level.getGameTime() % 3 == 0) {
            long now = mc.level.getGameTime();
            for (AbstractClientPlayer p : mc.level.players()) {
                ClientData.Info info = ClientData.get(p.getId());
                if (info == null || !ClientData.hasAnim(info, dev.kagune.net.AnimPacket.GROW, now)) continue;
                float by = p.yBodyRot * Mth.DEG_TO_RAD;
                Vec3 back = new Vec3(Math.sin(by), 0, -Math.cos(by));
                Vec3 side = new Vec3(Math.cos(by), 0, Math.sin(by));
                for (int k = 0; k < 2; k++) {
                    Vec3 pos = p.position().add(0, 0.9 + R.nextDouble() * 1.8, 0).add(back.scale(0.4 + R.nextDouble() * 0.9)).add(side.scale((R.nextDouble() - 0.5) * 2.2));
                    mc.level.addParticle(BLOOD, pos.x, pos.y, pos.z, 0, -0.04, 0);
                }
            }
        }
    }

    /** Режим передвижения: стены, потолки и «паучье» зависание над землёй на кагуне. Быстрее обычной ходьбы. */
    @SubscribeEvent
    public static void move(TickEvent.PlayerTickEvent e) {
        if (e.side != LogicalSide.CLIENT || e.phase != TickEvent.Phase.START || !(e.player instanceof LocalPlayer p)) return;
        Minecraft mc = Minecraft.getInstance();
        KaguneType kt = ClientData.localType();
        boolean active = ClientData.localCrawl && kt != null && kt.canCrawl() && !p.isSpectator()
                && !p.getAbilities().flying && !p.isFallFlying() && !p.isInWater() && !p.isInLava() && p.getVehicle() == null;
        int surface = 0;
        boolean setGrav = false;
        if (active) {
            boolean up = mc.options.keyUp.isDown(), jump = mc.options.keyJump.isDown(), sneak = mc.options.keyShift.isDown();
            AABB bb = p.getBoundingBox();
            boolean wall = !p.level().noCollision(p, bb.inflate(0.12, 0, 0.12).deflate(0, 0.05, 0));
            boolean ceiling = !p.level().noCollision(p, new AABB(bb.minX + 0.05, bb.maxY, bb.minZ + 0.05, bb.maxX - 0.05, bb.maxY + 0.12, bb.maxZ - 0.05));
            Vec3 mv = p.getDeltaMovement();
            // желаемая горизонтальная скорость из клавиш: в воздухе ваниль почти не даёт управления, поэтому задаём сами
            double fast = p.getSpeed() * 3.4;                 // примерно в 1,5 раза быстрее обычного бега
            float f = p.input.forwardImpulse, s = p.input.leftImpulse;
            double yaw = Math.toRadians(p.getYRot());
            double ix = -Math.sin(yaw) * f + Math.cos(yaw) * s, iz = Math.cos(yaw) * f + Math.sin(yaw) * s;
            double il = Math.hypot(ix, iz);
            if (il > 1) { ix /= il; iz /= il; }
            double tx = ix * fast, tz = iz * fast;
            double mx = mv.x + (tx - mv.x) * 0.65, mz = mv.z + (tz - mv.z) * 0.65;
            if (hop > 0) {
                hop--;
            } else if (ceiling && jump && !sneak) {
                surface = 2;
                p.setNoGravity(true); setGrav = true;
                p.setDeltaMovement(mx * 0.95, 0.02, mz * 0.95);
                p.fallDistance = 0;
            } else if (wall && (up || jump || !p.onGround())) {
                surface = 1;
                p.setNoGravity(true); setGrav = true;
                p.setDeltaMovement(mx * 0.7, sneak ? -0.3 : (up || jump) ? 0.34 : 0, mz * 0.7);
                p.fallDistance = 0;
            } else {
                // обычная ходьба: тело висит невысоко над землёй, кагуне стоят на земле как ноги паука
                Vec3 pos = p.position();
                var hit = p.level().clip(new ClipContext(pos.add(0, 0.3, 0), pos.add(0, -2.5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                if (hit.getType() != HitResult.Type.MISS) {
                    double dy = hit.getLocation().y + ClientData.HOVER - p.getY();
                    if (jump && Math.abs(dy) < 0.3) {
                        p.setNoGravity(false);
                        p.setDeltaMovement(mv.x, 0.5, mv.z);
                        hop = 14;
                    } else {
                        p.setNoGravity(true); setGrav = true;
                        p.setDeltaMovement(mx, Mth.clamp(dy * 0.35, -0.3, 0.3), mz);
                        p.fallDistance = 0;
                    }
                }
            }
        } else hop = 0;
        if (!setGrav && noGrav) p.setNoGravity(false);
        noGrav = setGrav;

        if (surface != ClientData.localSurface) {
            ClientData.localSurface = surface;
            Net.CHANNEL.sendToServer(new CrawlPacket(ClientData.localCrawl, surface));
        }
    }
}
