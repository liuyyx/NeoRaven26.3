package xyz.daikirai.client;

import xyz.daikirai.compat.gl.LegacyTextures;

import xyz.daikirai.module.SettingsModule;
import net.minecraft.client.player.AbstractClientPlayer;
import xyz.daikirai.compat.gl.LegacyGL;
import xyz.daikirai.compat.RenderPlayer;
import net.minecraft.world.entity.player.PlayerModelPart;
import xyz.daikirai.compat.MathHelper;
import net.minecraft.resources.Identifier;

public final class CapeLayer {

    private CapeLayer() {
    }

    public static void render(RenderPlayer renderPlayer, AbstractClientPlayer player, float partialTicks) {
        if (player.isInvisible()) {
            return;
        }
        Identifier rl = null;
        if (SettingsModule.cape != SettingsModule.Cape.None) {
            rl = SettingsModule.cape.texture;
        }
        if (rl == null && player.getSkin().cape() != null) {
            rl = player.getSkin().cape().texturePath();
        }
        if (rl == null) {
            return;
        }
        draw(rl, renderPlayer, player, partialTicks);
    }

    public static void draw(Identifier rl, RenderPlayer renderPlayer, AbstractClientPlayer p, float f) {
        LegacyGL.color(1.0f, 1.0f, 1.0f, 1.0f);
        xyz.daikirai.compat.gl.LegacyTextures.bind(rl);
        LegacyGL.pushMatrix();
        boolean sneaking = p.isShiftKeyDown();
        if (sneaking) {
            LegacyGL.translate(0.0f, 0.145f, 0.11f);
        } else {
            LegacyGL.translate(0.0f, 0.0f, 0.125f);
        }
        LegacyGL.disableLighting();
        double d = 0.0;
        double d2 = 0.0;
        double d3 = 0.0;
        float yaw = xyz.daikirai.util.RotationManager.rotating ? p.yBodyRot : p.yBodyRotO + (p.yBodyRot - p.yBodyRotO) * f;
        double d4 = MathHelper.sin(yaw *= (float) Math.PI / 180);
        double d5 = -MathHelper.cos(yaw);
        float f3 = MathHelper.clamp_float((float) d2 * 10.0f, -6.0f, 32.0f);
        float f4 = (float) (d * d4 + d3 * d5) * 100.0f;
        float f5 = (float) (d * d5 - d3 * d4) * 100.0f;
        if (f4 < 0.0f) {
            f4 = 0.0f;
        } else if (f4 > 165.0f) {
            f4 = 165.0f;
        }
        float f6 = p.yBodyRotO + (p.yBodyRot - p.yBodyRotO) * f;
        
        if (sneaking) {
            f3 += 25.0f;
        }
        LegacyGL.rotate(6.0f + f4 / 2.0f + f3, 1.0f, 0.0f, 0.0f);
        LegacyGL.rotate(f5 / 2.0f, 0.0f, 0.0f, 1.0f);
        LegacyGL.rotate(-f5 / 2.0f, 0.0f, 1.0f, 0.0f);
        LegacyGL.rotate(180.0f, 0.0f, 1.0f, 0.0f);
        renderPlayer.getMainModel().renderCape(0.0625f);
        LegacyGL.enableLighting();
        LegacyGL.popMatrix();
    }
}
