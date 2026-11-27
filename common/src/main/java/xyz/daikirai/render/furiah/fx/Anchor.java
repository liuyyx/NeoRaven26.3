package xyz.daikirai.render.furiah.fx;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public final class Anchor {
   private Entity entity;
   private final boolean follow;
   public final double offX;
   public final double offY;
   public final double offZ;
   private double feetX;
   private double feetY;
   private double feetZ;
   private double prevX;
   private double prevY;
   private double prevZ;
   private boolean first = true;
   public double x;
   public double y;
   public double z;
   public double dx;
   public double dy;
   public double dz;
   public long frame = -1L;

   private Anchor(Entity entity, boolean follow, double feetX, double feetY, double feetZ, double offX, double offY, double offZ) {
      this.entity = entity;
      this.follow = follow;
      this.feetX = feetX;
      this.feetY = feetY;
      this.feetZ = feetZ;
      this.offX = offX;
      this.offY = offY;
      this.offZ = offZ;
      this.x = feetX + offX;
      this.y = feetY + offY;
      this.z = feetZ + offZ;
   }

   public static Anchor world(double x, double y, double z) {
      return new Anchor(null, false, x, y, z, 0.0, 0.0, 0.0);
   }

   public static Anchor fixed(double feetX, double feetY, double feetZ, double offX, double offY, double offZ) {
      return new Anchor(null, false, feetX, feetY, feetZ, offX, offY, offZ);
   }

   public static Anchor entity(Entity e, double offX, double offY, double offZ, boolean follow, float partialTicks) {
      double fx = e.xOld + (e.getX() - e.xOld) * partialTicks;
      double fy = e.yOld + (e.getY() - e.yOld) * partialTicks;
      double fz = e.zOld + (e.getZ() - e.zOld) * partialTicks;
      return new Anchor(e, follow, fx, fy, fz, offX, offY, offZ);
   }

   public void update(float partialTicks, Level world) {
      if (this.entity != null) {
         boolean gone = xyz.daikirai.compat.LegacyEntity.isDeadOrDying(this.entity)
            || world == null
            || this.entity.level() != world
            || world.getEntity(this.entity.getId()) != this.entity;
         if (gone) {
            this.entity = null;
         } else if (this.follow) {
            this.feetX = this.entity.xOld + (this.entity.getX() - this.entity.xOld) * partialTicks;
            this.feetY = this.entity.yOld + (this.entity.getY() - this.entity.yOld) * partialTicks;
            this.feetZ = this.entity.zOld + (this.entity.getZ() - this.entity.zOld) * partialTicks;
         }
      }

      this.x = this.feetX + this.offX;
      this.y = this.feetY + this.offY;
      this.z = this.feetZ + this.offZ;
      if (this.first) {
         this.prevX = this.x;
         this.prevY = this.y;
         this.prevZ = this.z;
         this.first = false;
      }

      this.dx = this.x - this.prevX;
      this.dy = this.y - this.prevY;
      this.dz = this.z - this.prevZ;
      this.prevX = this.x;
      this.prevY = this.y;
      this.prevZ = this.z;
      this.frame = FxFrame.currentFrame();
   }

   public Entity entity() {
      return this.entity;
   }

   public double feetX() {
      return this.feetX;
   }

   public double feetY() {
      return this.feetY;
   }

   public double feetZ() {
      return this.feetZ;
   }
}
