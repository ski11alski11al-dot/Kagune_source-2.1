package dev.kagune.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.kagune.client.ClientData;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/** Слой на игроке (вид от 3-го лица и чужие игроки). От 1-го лица рисует FirstPersonRender. */
public class KaguneLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public KaguneLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) { super(parent); }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer p,
                       float limbSwing, float limbSwingAmount, float pt, float age, float headYaw, float headPitch) {
        ClientData.Info info = ClientData.get(p.getId());
        if (info == null || info.type < 0 || p.isInvisible() || p.isSpectator()) return;
        ps.pushPose();
        // Возвращаем «нормальную» систему: x вправо, y вверх, z назад, начало — у шеи.
        ps.scale(-1f, -1f, 1f);
        if (p.isCrouching()) { ps.translate(0, -0.2, -0.05); ps.mulPose(Axis.XP.rotation(-0.4f)); }
        KaguneRenderer.render(ps, buf, light, p, info, limbSwing, limbSwingAmount, pt, age, false);
        ps.popPose();
    }
}
