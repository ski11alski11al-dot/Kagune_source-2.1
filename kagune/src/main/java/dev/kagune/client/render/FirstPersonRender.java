package dev.kagune.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.kagune.KaguneMod;
import dev.kagune.client.ClientData;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * От первого лица ваниль не рисует тело игрока, поэтому кагуне рисуем сами:
 * видны атаки (щупальца тянутся к цели) и чуть-чуть по краям экрана при ходьбе.
 */
@Mod.EventBusSubscriber(modid = KaguneMod.MODID, value = Dist.CLIENT)
public class FirstPersonRender {
    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || !mc.options.getCameraType().isFirstPerson() || p.isSpectator() || p.isInvisible()) return;
        ClientData.Info info = ClientData.get(p.getId());
        if (info == null || info.type < 0) return;

        // если «показ при ходьбе» выключен — рисуем только во время атак (и чуть после них)
        if (!dev.kagune.client.ClientConfig.SHOW_IDLE_FP.get() && mc.level.getGameTime() - ClientData.lastAttackTick > 8) return;

        float pt = e.getPartialTick();
        Camera cam = e.getCamera();
        Vec3 c = cam.getPosition();
        Vec3 pos = p.getPosition(pt);
        float bodyRot = Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot);
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        ps.translate(pos.x - c.x, pos.y - c.y, pos.z - c.z);
        ps.mulPose(Axis.YP.rotationDegrees(180f - bodyRot));
        ps.translate(0, 1.501, 0);
        if (p.isCrouching()) { ps.translate(0, -0.2, -0.05); ps.mulPose(Axis.XP.rotation(-0.4f)); }
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        int light = mc.getEntityRenderDispatcher().getPackedLightCoords(p, pt);
        double dx = p.getX() - p.xo, dz = p.getZ() - p.zo;
        float amt = (float) Math.min(1.0, Math.hypot(dx, dz) * 4.0);
        float swing = (p.tickCount + pt) * 0.6f;
        KaguneRenderer.render(ps, buf, light, p, info, swing, amt, pt, p.tickCount + pt, true);
        buf.endBatch();
        ps.popPose();
    }
}
