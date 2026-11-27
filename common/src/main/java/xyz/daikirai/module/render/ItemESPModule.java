package xyz.daikirai.module.render;

import xyz.daikirai.compat.LegacyRender;
import xyz.daikirai.compat.LegacyText;

import net.minecraft.client.Minecraft;

import xyz.daikirai.client.Chat;
import xyz.daikirai.client.Hypixel;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.util.Render3D;
import xyz.daikirai.util.RenderUtils;
import xyz.daikirai.compat.gl.LegacyGL;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import xyz.daikirai.compat.Items;
import net.minecraft.world.item.Item;
import xyz.daikirai.compat.AxisAlignedBB;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.gl.GL11;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ItemESPModule extends Module {
    private ButtonSetting renderSelf;
    public static ButtonSetting disableDiamond, disableEmerald, disableGold, disableIron;

    public ItemESPModule(int key) {
        super("ItemESP", Category.render, key);
    }

    public void link() {
        renderSelf = (ButtonSetting) ModuleManager.setting(this, "Render self");
        disableDiamond = (ButtonSetting) ModuleManager.setting(this, "Disable diamond");
        disableEmerald = (ButtonSetting) ModuleManager.setting(this, "Disable emerald");
        disableGold = (ButtonSetting) ModuleManager.setting(this, "Disable gold");
        disableIron = (ButtonSetting) ModuleManager.setting(this, "Disable iron");
    }

    public static boolean shouldRender(Item item) {
        return !disableIron.isToggled() && item == Items.iron_ingot || !disableGold.isToggled() && item == Items.gold_ingot
                || !disableDiamond.isToggled() && item == Items.diamond || !disableEmerald.isToggled() && item == Items.emerald;
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        if (!Chat.inWorld()) {
            return;
        }
        if (Render3D.showSelf(renderSelf)) Render3D.entityBox(mc.player, 2, -1, e.partialTicks);
        HashMap<Item, ArrayList<ItemEntity>> byItem = new HashMap<Item, ArrayList<ItemEntity>>();
        HashMap<Double, Integer> counts = new HashMap<Double, Integer>();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof ItemEntity) || entity.tickCount < 3) continue;
            ItemEntity ei = (ItemEntity) entity;
            if (ei.getItem().getCount() == 0) continue;
            Item item = ei.getItem().getItem();
            if (!shouldRender(item)) continue;
            int size = ei.getItem().getCount();
            double key = hash(item, entity.getX(), entity.getY(), entity.getZ());
            Integer count = counts.get(key);
            if (count == null) {
                count = size;
                ArrayList<ItemEntity> list = byItem.get(item);
                if (list == null) {
                    list = new ArrayList<ItemEntity>();
                }
                list.add(ei);
                byItem.put(item, list);
            } else {
                count = count + size;
            }
            counts.put(key, count);
        }
        if (byItem.isEmpty()) {
            return;
        }
        for (Map.Entry<Item, ArrayList<ItemEntity>> entry : byItem.entrySet()) {
            int text;
            int box;
            Item item = entry.getKey();
            if (item == Items.iron_ingot) {
                text = -1;
                box = -1;
            } else if (item == Items.gold_ingot) {
                box = -331703;
                text = -152;
            } else if (item == Items.diamond) {
                box = -10362113;
                text = -7667713;
            } else {
                if (item != Items.emerald) continue;
                box = -15216030;
                text = -14614644;
            }
            for (ItemEntity ei : (List<ItemEntity>) entry.getValue()) {
                float pt = e.partialTicks;
                double key = hash(item, ei.getX(), ei.getY(), ei.getZ());
                double x = ei.xOld + (ei.getX() - ei.xOld) * (double) pt;
                double y = ei.yOld + (ei.getY() - ei.yOld) * (double) pt;
                double z = ei.zOld + (ei.getZ() - ei.zOld) * (double) pt;
                double dx = mc.player.xOld + (mc.player.getX() - mc.player.xOld) * (double) pt - x;
                double dy = mc.player.yOld + (mc.player.getY() - mc.player.yOld) * (double) pt - y;
                double dz = mc.player.zOld + (mc.player.getZ() - mc.player.zOld) * (double) pt - z;
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                render(box, text, counts.get(key), x, y, z, dist);
            }
        }
    }

    public static void render(int n, int n2, int count, double d, double d2, double d3, double dist) {
        EntityRenderDispatcher rm = mc.getEntityRenderDispatcher();
        d -= xyz.daikirai.compat.LegacyRender.viewX(rm);
        d2 -= xyz.daikirai.compat.LegacyRender.viewY(rm);
        d3 -= xyz.daikirai.compat.LegacyRender.viewZ(rm);
        GL11.glPushMatrix();
        GL11.glBlendFunc(770, 771);
        GL11.glEnable(3042);
        GL11.glLineWidth(2.0f);
        GL11.glDisable(3553);
        GL11.glDisable(2929);
        GL11.glDepthMask(false);
        float r = (float) (n >> 16 & 0xFF) / 255.0f;
        float g = (float) (n >> 8 & 0xFF) / 255.0f;
        float b = (float) (n & 0xFF) / 255.0f;
        float f4 = Math.min(Math.max(0.2f, (float) ((double) 0.01f * dist)), 0.4f);
        AxisAlignedBB bb = new AxisAlignedBB(d - (double) f4, d2, d3 - (double) f4, d + (double) f4, d2 + (double) (f4 * 2.0f), d3 + (double) f4);
        Render3D.filledBox(bb, r, g, b, 0.56f);
        GL11.glEnable(3553);
        GL11.glEnable(2929);
        GL11.glDepthMask(true);
        GL11.glDisable(3042);
        GL11.glPopMatrix();
        LegacyGL.pushMatrix();
        LegacyGL.translate((double) ((float) d), (double) ((float) d2) + 0.3, (double) ((float) d3));
        LegacyGL.rotate(-xyz.daikirai.compat.LegacyRender.viewYaw(rm), 0.0f, 1.0f, 0.0f);
        LegacyGL.rotate(xyz.daikirai.compat.LegacyRender.viewPitch(rm), 1.0f, 0.0f, 0.0f);
        float scale = Math.min(Math.max(0.02266667f, (float) ((double) 0.0015f * dist)), 0.07f);
        LegacyGL.scale(-scale, -scale, -scale);
        LegacyGL.depthMask(false);
        LegacyGL.disableDepth();
        String s = String.valueOf(count);
        int half = xyz.daikirai.compat.LegacyText.getStringWidth(Minecraft.getInstance().font, s) / 2;
        float tx = (float) (-half) + scale * 3.5f;
        float ty = -(123.805f * scale - 2.47494f);
        xyz.daikirai.compat.LegacyText.drawString(Minecraft.getInstance().font, s, tx, ty, n2, true);
        LegacyGL.enableDepth();
        LegacyGL.depthMask(true);
        RenderUtils.resetColor();
        LegacyGL.popMatrix();
    }

    public static double hash(Item item, double d, double d2, double d3) {
        double h = Hypixel.positionHash(d, d2, d3);
        if (item == Items.iron_ingot) {
            h += 0.155;
        } else if (item == Items.gold_ingot) {
            h += 0.255;
        } else if (item == Items.diamond) {
            h += 0.355;
        } else if (item == Items.emerald) {
            h += 0.455;
        }
        return h;
    }
}
