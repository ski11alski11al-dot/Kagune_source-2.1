package dev.kagune.client;

import dev.kagune.KaguneMod;
import dev.kagune.client.render.CrystalRenderer;
import dev.kagune.client.render.KaguneLayer;
import dev.kagune.common.KaguneType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = KaguneMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) {
        e.register(Keys.WHEEL);
        e.register(Keys.USE);
        e.register(Keys.UPGRADE);
        e.register(Keys.TOGGLE_FP);
        for (var k : Keys.SKILL) e.register(k);
        e.register(Keys.CRAWL);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(KaguneMod.CRYSTAL.get(), CrystalRenderer::new);
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.AddLayers e) {
        for (String skin : e.getSkins()) {
            var r = e.getSkin(skin);
            if (r instanceof PlayerRenderer pr) pr.addLayer(new KaguneLayer(pr));
        }
    }

    /** Индикатор выбранной способности у панели быстрого доступа (не занимает слот инвентаря). */
    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("selected_ability", (gui, g, pt, w, h) -> {
            Minecraft mc = Minecraft.getInstance();
            KaguneType t = ClientData.localType();
            if (mc.player == null || mc.level == null || mc.options.hideGui || t == null) return;
            int x = w / 2 - 91 - 29 - 24, y = h - 22;
            int s = Math.min(ClientData.selected, t.active - 1);
            g.fill(x, y, x + 20, y + 20, 0xCC0C0508);
            g.blit(new ResourceLocation(KaguneMod.MODID, "textures/gui/" + t.id + "_" + s + ".png"), x + 2, y + 2, 16, 16, 0, 0, 32, 32, 32, 32);
            long rem = ClientData.END[s] - mc.level.getGameTime();
            int color = 0xFFAAAAAA;
            if (rem > 0) {
                int hh = Math.min(20, (int) (20 * rem / (float) Math.max(1, ClientData.TOTAL[s])));
                g.fill(x, y, x + 20, y + hh, 0xBB000000);
                g.drawCenteredString(mc.font, String.valueOf((int) Math.ceil(rem / 20.0)), x + 10, y + 6, 0xFFFFFF);
            } else color = 0xFFFFFFFF;
            g.renderOutline(x, y, 20, 20, color);
        });

        // пассивка: покраснение и «нервы» по краям экрана
        e.registerAboveAll("passive_fx", (gui, g, pt, w, h) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.options.hideGui || !ClientData.passiveActive()) return;
            PassiveOverlay.render(g, w, h, mc.level.getGameTime(), pt);
        });
    }
}
