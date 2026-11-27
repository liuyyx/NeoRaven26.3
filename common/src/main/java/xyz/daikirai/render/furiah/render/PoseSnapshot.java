package xyz.daikirai.render.furiah.render;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.ItemStack;

public final class PoseSnapshot {
   public static final PoseSnapshot PREVIEW_MANNEQUIN = new PoseSnapshot().mannequin(0.0F, false, 0.0);
   public double x;
   public double y;
   public double z;
   public float bodyYaw;
   public float netHeadYaw;
   public float headPitch;
   public float limbSwing;
   public float limbSwingAmount;
   public float swingProgress;
   public float ageInTicks;
   public float deathAngle;
   public boolean sneaking;
   public boolean slim;
   public boolean aimedBow;
   public int heldItemRight;
   public float scale = 0.9375F;
   public boolean valid;

   public PoseSnapshot capture(LivingEntity e, float pt) {
      this.x = e.xOld + (e.getX() - e.xOld) * pt;
      this.y = e.yOld + (e.getY() - e.yOld) * pt;
      this.z = e.zOld + (e.getZ() - e.zOld) * pt;
      this.bodyYaw = interpolateRotation(e.yBodyRotO, e.yBodyRot, pt);
      float headYaw = interpolateRotation(e.yHeadRotO, e.getYHeadRot(), pt);
      this.netHeadYaw = headYaw - this.bodyYaw;
      this.headPitch = e.xRotO + (e.getXRot() - e.xRotO) * pt;
      this.ageInTicks = e.tickCount + pt;
      this.limbSwingAmount = Math.min(1.0F, xyz.daikirai.compat.LegacyPackets.limbSwingAmount(e, pt));
      this.limbSwing = xyz.daikirai.compat.LegacyPackets.limbSwing(e, pt);
      this.swingProgress = e.getSwingAnimation(pt);
      this.sneaking = e.isShiftKeyDown();
      if (e.deathTime > 0) {
         float f = (float)Math.sqrt((e.deathTime + pt - 1.0F) / 20.0F * 1.6F);
         this.deathAngle = Math.min(1.0F, f) * 90.0F;
      } else {
         this.deathAngle = 0.0F;
      }

      this.slim = e instanceof AbstractClientPlayer && "slim".equals(((AbstractClientPlayer)e).getSkin().model().getSerializedName());
      this.heldItemRight = 0;
      this.aimedBow = false;
      if (e instanceof Player) {
         Player p = (Player)e;
         ItemStack held = p.getInventory().getSelectedItem();
         int n = this.heldItemRight = held == null ? 0 : 1;
         if (held != null && p.getUseItemRemainingTicks() > 0) {
            ItemUseAnimation action = held.getUseAnimation();
            if (action == ItemUseAnimation.BLOCK) {
               this.heldItemRight = 3;
            } else if (action == ItemUseAnimation.BOW) {
               this.aimedBow = true;
            }
         }

         if (this.sneaking && !(e instanceof LocalPlayer)) {
            this.y -= 0.125;
         }
      } else {
         ItemStack heldx = e.getMainHandItem();
         this.heldItemRight = heldx == null ? 0 : 1;
      }

      this.scale = 0.9375F;
      this.valid = true;
      return this;
   }

   public PoseSnapshot mannequin(float ageInTicks, boolean slim, double feetY) {
      this.x = 0.0;
      this.y = feetY;
      this.z = 0.0;
      this.bodyYaw = 0.0F;
      this.netHeadYaw = 0.0F;
      this.headPitch = 0.0F;
      this.ageInTicks = ageInTicks;
      this.limbSwing = 0.0F;
      this.limbSwingAmount = 0.0F;
      this.swingProgress = 0.0F;
      this.sneaking = false;
      this.deathAngle = 0.0F;
      this.slim = slim;
      this.heldItemRight = 0;
      this.aimedBow = false;
      this.scale = 0.9375F;
      this.valid = true;
      return this;
   }

   public PoseSnapshot copy(PoseSnapshot o) {
      this.x = o.x;
      this.y = o.y;
      this.z = o.z;
      this.bodyYaw = o.bodyYaw;
      this.netHeadYaw = o.netHeadYaw;
      this.headPitch = o.headPitch;
      this.limbSwing = o.limbSwing;
      this.limbSwingAmount = o.limbSwingAmount;
      this.swingProgress = o.swingProgress;
      this.ageInTicks = o.ageInTicks;
      this.deathAngle = o.deathAngle;
      this.sneaking = o.sneaking;
      this.slim = o.slim;
      this.aimedBow = o.aimedBow;
      this.heldItemRight = o.heldItemRight;
      this.scale = o.scale;
      this.valid = o.valid;
      return this;
   }

   private static float interpolateRotation(float prev, float next, float pt) {
      float f = next - prev;

      while (f < -180.0F) {
         f += 360.0F;
      }

      while (f >= 180.0F) {
         f -= 360.0F;
      }

      return prev + pt * f;
   }
}
