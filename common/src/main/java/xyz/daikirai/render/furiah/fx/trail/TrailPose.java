package xyz.daikirai.render.furiah.fx.trail;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemUseAnimation;
import xyz.daikirai.compat.MathHelper;

public final class TrailPose {
   public double x;
   public double y;
   public double z;
   public float bodyYaw;
   public boolean sneaking;
   public boolean riding;
   public boolean other;
   public float limbSwing;
   public float limbAmount;
   public float swing;
   public float pitch;
   public float age;
   public int held;

   public TrailPose from(LivingEntity e, float partialTicks, boolean other) {
      this.x = e.xOld + (e.getX() - e.xOld) * partialTicks;
      this.y = e.yOld + (e.getY() - e.yOld) * partialTicks;
      this.z = e.zOld + (e.getZ() - e.zOld) * partialTicks;
      this.bodyYaw = lerpAngle(e.yBodyRotO, e.yBodyRot, partialTicks);
      this.sneaking = e.isShiftKeyDown();
      this.riding = e.isPassenger();
      this.other = other;
      this.limbAmount = xyz.daikirai.compat.LegacyPackets.limbSwingAmount(e, partialTicks);
      this.limbSwing = xyz.daikirai.compat.LegacyPackets.limbSwing(e, partialTicks);
      if (this.limbAmount > 1.0F) {
         this.limbAmount = 1.0F;
      }

      this.swing = e.getSwingAnimation(partialTicks);
      this.pitch = e.xRotO + (e.getXRot() - e.xRotO) * partialTicks;
      this.age = e.tickCount + partialTicks;
      this.held = 0;
      if (e.getMainHandItem() != null) {
         this.held = 1;
         if (e instanceof Player && ((Player)e).getUseItemRemainingTicks() > 0 && e.getMainHandItem().getUseAnimation() == ItemUseAnimation.BLOCK) {
            this.held = 3;
         }
      }

      return this;
   }

   private static float lerpAngle(float from, float to, float t) {
      float d = MathHelper.wrapAngleTo180_float(to - from);
      return from + d * t;
   }

   public float armAngle(boolean right) {
      float a = MathHelper.cos(this.limbSwing * 0.6662F + (right ? (float) Math.PI : 0.0F)) * this.limbAmount;
      if (this.riding) {
         a -= (float) (Math.PI / 5);
      }

      if (right && this.held != 0) {
         a = a * 0.5F - (float) (Math.PI / 10) * this.held;
      }

      if (right && this.swing > 0.0F) {
         float f = 1.0F - this.swing;
         f *= f;
         f *= f;
         f = 1.0F - f;
         float f2 = MathHelper.sin(f * (float) Math.PI);
         float f3 = MathHelper.sin(this.swing * (float) Math.PI) * -((float)Math.toRadians(this.pitch) - 0.7F) * 0.75F;
         a -= f2 * 1.2F + f3;
      }

      if (this.sneaking) {
         a += 0.4F;
      }

      float idle = MathHelper.sin(this.age * 0.067F) * 0.05F;
      return right ? a + idle : a - idle;
   }

   public float legAngle(boolean right) {
      return this.riding
         ? (float) (-Math.PI * 2.0 / 5.0)
         : MathHelper.cos(this.limbSwing * 0.6662F + (right ? 0.0F : (float) Math.PI)) * 1.4F * this.limbAmount;
   }
}
