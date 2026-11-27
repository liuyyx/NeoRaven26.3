package xyz.daikirai.render.furiah.module.targetaura;

import xyz.daikirai.compat.LegacyWorld;

import java.util.Random;
import net.minecraft.world.entity.LivingEntity;
import xyz.daikirai.compat.MovingObjectPosition;
import net.minecraft.world.phys.Vec3;
import xyz.daikirai.compat.MovingObjectPosition.MovingObjectType;
import net.minecraft.world.level.Level;

public final class AuraState {
   public final LivingEntity entity;
   public final long startNanos;
   public final int seed;
   public final Random random;
   public float emitAccumulator;
   boolean aimed;
   long lastAimNanos;
   boolean released;
   boolean visible = true;
   float fade;
   float alpha;
   boolean outroActive;
   double lastX;
   double lastY;
   double lastZ;
   boolean hasLastPosition;
   double groundTarget = Double.NaN;
   double groundSmooth = Double.NaN;
   float lightLevel = Float.NaN;
   float night;
   float headTop = Float.NaN;
   float nameBottom;
   float nameTop;

   AuraState(LivingEntity entity, long now) {
      this.entity = entity;
      this.startNanos = now;
      this.lastAimNanos = now;
      long noise = System.nanoTime();
      this.seed = (int)(noise ^ noise >>> 32) * -1640531535 + (entity == null ? 0 : xyz.daikirai.compat.LegacyPackets.id(entity));
      this.random = new Random(this.seed);
   }

   public double age(long now) {
      return (now - this.startNanos) / 1.0E9;
   }

   public boolean isFadingOut() {
      return !this.visible;
   }

   void updateGround(Level world) {
      if (this.entity != null) {
         Vec3 from = new Vec3(this.entity.getX(), this.entity.getY() + 0.05, this.entity.getZ());
         Vec3 to = new Vec3(this.entity.getX(), this.entity.getY() - 4.0, this.entity.getZ());
         MovingObjectPosition hit = xyz.daikirai.compat.LegacyWorld.rayTraceBlocks(world, from, to, false, true, false);
         this.groundTarget = hit != null && hit.typeOfHit == MovingObjectType.BLOCK && hit.hitVec != null
            ? hit.hitVec.y
            : this.entity.getY() - 4.0;
      }
   }
}
