package xyz.daikirai.render.furiah.render;

import xyz.daikirai.compat.gl.LegacyGL;
import xyz.daikirai.compat.gl.OpenGlHelper;
import xyz.daikirai.compat.gl.GL11;

public final class RenderState {
   private static int depth;
   private static boolean throughWalls;

   private RenderState() {
   }

   public static void begin(boolean throughWalls) {
      if (depth++ <= 0) {
         RenderState.throughWalls = throughWalls;
         apply();
      }
   }

   public static void suspend() {
      if (depth > 0) {
         Vfx.flush();
         restore();
      }
   }

   public static void resume() {
      if (depth > 0) {
         apply();
      }
   }

   private static void apply() {
      LegacyGL.setActiveTexture(OpenGlHelper.lightmapTexUnit);
      LegacyGL.disableTexture2D();
      LegacyGL.setActiveTexture(OpenGlHelper.defaultTexUnit);
      LegacyGL.disableLighting();
      LegacyGL.disableFog();
      LegacyGL.disableAlpha();
      LegacyGL.enableBlend();
      LegacyGL.enableTexture2D();
      LegacyGL.enableDepth();
      LegacyGL.depthFunc(throughWalls ? GL11.GL_ALWAYS : GL11.GL_LEQUAL);
      LegacyGL.disableCull();
      LegacyGL.shadeModel(7425);
      additive();
      Vfx.resetTextureBinding();
   }

   public static void end() {
      if (depth != 0 && --depth <= 0) {
         Vfx.flush();
         restore();
      }
   }

   private static void restore() {
      LegacyGL.disablePolygonOffset();
      LegacyGL.doPolygonOffset(0.0F, 0.0F);
      LegacyGL.depthMask(true);
      LegacyGL.depthFunc(515);
      LegacyGL.enableDepth();
      LegacyGL.enableCull();
      LegacyGL.tryBlendFuncSeparate(770, 771, 1, 0);
      LegacyGL.disableBlend();
      LegacyGL.enableAlpha();
      LegacyGL.alphaFunc(516, 0.1F);
      LegacyGL.shadeModel(7424);
      LegacyGL.enableTexture2D();
      LegacyGL.resetColor();
      LegacyGL.color(1.0F, 1.0F, 1.0F, 1.0F);
   }

   public static void additive() {
      Vfx.flush();
      LegacyGL.tryBlendFuncSeparate(770, 1, 1, 771);
      LegacyGL.depthMask(false);
   }

   public static void translucent(boolean writeDepth) {
      Vfx.flush();
      LegacyGL.tryBlendFuncSeparate(770, 771, 1, 771);
      LegacyGL.depthMask(writeDepth && !throughWalls);
   }

   public static void decal(boolean on) {
      Vfx.flush();
      if (on) {
         LegacyGL.enablePolygonOffset();
         LegacyGL.doPolygonOffset(-2.0F, -8.0F);
      } else {
         LegacyGL.disablePolygonOffset();
         LegacyGL.doPolygonOffset(0.0F, 0.0F);
      }
   }
}
