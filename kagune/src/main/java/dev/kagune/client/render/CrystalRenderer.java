package dev.kagune.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.kagune.KaguneMod;
import dev.kagune.common.CrystalEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public class CrystalRenderer extends EntityRenderer<CrystalEntity> {
    private static final ResourceLocation TEX = new ResourceLocation(KaguneMod.MODID, "textures/entity/ukaku.png");

    public CrystalRenderer(EntityRendererProvider.Context c) { super(c); }

    @Override public ResourceLocation getTextureLocation(CrystalEntity e) { return TEX; }

    @Override
    public void render(CrystalEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        Vec3 v = e.getDeltaMovement();
        Vec3 d = v.lengthSqr() < 1e-6 ? new Vec3(0, -1, 0) : v.normalize();
        ps.pushPose();
        ps.translate(0, 0.15, 0);
        Geo g = new Geo(buf.getBuffer(RenderType.entityTranslucent(TEX)), ps.last(), 0xF000F0);
        g.color(0.62f, 0.08f, 0.22f, 0.92f);
        double rad = e.aoe > 0 ? 0.2 : 0.1, len = e.aoe > 0 ? 0.6 : 0.4;
        g.segment(d.scale(-len), Vec3.ZERO, 0.0, rad, 4);
        g.color(0.5f, 0.15f, 0.6f, 0.92f);
        g.segment(Vec3.ZERO, d.scale(len), rad, 0.0, 4);
        ps.popPose();
    }
}
