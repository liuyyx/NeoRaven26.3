package xyz.daikirai.module.render;

import xyz.daikirai.compat.LegacyText;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;

import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.client.BotCheck;
import xyz.daikirai.client.Chat;
import xyz.daikirai.client.Friends;
import xyz.daikirai.client.Hypixel;
import xyz.daikirai.client.Overlay;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.util.Render3D;
import xyz.daikirai.util.RenderUtils;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.LiquidBlock;
import xyz.daikirai.compat.ScaledResolution;
import xyz.daikirai.compat.gl.LegacyGL;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import xyz.daikirai.compat.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.core.BlockPos;
import xyz.daikirai.compat.MathHelper;
import net.minecraft.world.phys.Vec3;
import xyz.daikirai.compat.EntityJoinWorldEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.TickEvent;
import xyz.daikirai.compat.ReflectionHelper;
import xyz.daikirai.compat.gl.GL11;

import java.awt.Color;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

public class IndicatorsModule extends Module {
    public enum Arrow {
        Caret, Greater_than, Triangle
    }

    public enum Kind {
        Arrow(Items.arrow, null),
        Fireball(Items.fire_charge, new Color(255, 150, 0, 255)),
        Ender_pearl(Items.ender_pearl, new Color(210, 0, 255, 255)),
        Player(null, null);

        public final ItemStack item;
        public final Color color;

        Kind(Item item, Color color) {
            this.item = item == null ? null : new ItemStack(item);
            this.color = color;
        }
    }

    public static ButtonSetting renderArrows, renderEnderPearls, renderFireballs, itemColors, renderItem, renderOnlyThreats;
    public static SliderSetting arrowSetting, circleRadius;
    public static Arrow arrow = Arrow.Caret;

    private final List<Entity> tracked = new ArrayList<Entity>();
    private final long throwGrace = 400L;
    private final double threatDistSq = Math.pow(7.0, 2.0);
    private final long ownDistSq = 8L;

    public IndicatorsModule(int key) {
        super("Indicators", Category.render, key);
    }

    public void link() {
        renderArrows = (ButtonSetting) ModuleManager.setting(this, "Render arrows");
        renderEnderPearls = (ButtonSetting) ModuleManager.setting(this, "Render ender pearls");
        renderFireballs = (ButtonSetting) ModuleManager.setting(this, "Render fireballs");
        arrowSetting = (SliderSetting) ModuleManager.setting(this, "Arrow");
        circleRadius = (SliderSetting) ModuleManager.setting(this, "Circle radius");
        itemColors = (ButtonSetting) ModuleManager.setting(this, "Item colors");
        renderItem = (ButtonSetting) ModuleManager.setting(this, "Render item");
        renderOnlyThreats = (ButtonSetting) ModuleManager.setting(this, "Render only threats");
    }

    @Override
    public void guiUpdate() {
        arrow = Arrow.values()[(int) arrowSetting.getInput()];
    }

    private void render(Entity entity, Kind kind, float pt) {
        if (!this.shouldRender(entity, kind)) {
            return;
        }
        int n = itemColors.isToggled() && kind.color != null ? kind.color.getRGB() : -1;
        double x = entity.xOld + (entity.getX() - entity.xOld) * (double) pt;
        double y = (double) (entity.getBbHeight() / 2.0f) + entity.yOld + (entity.getY() - entity.yOld) * (double) pt;
        double z = entity.zOld + (entity.getZ() - entity.zOld) * (double) pt;
        ScaledResolution sr = new ScaledResolution(mc);
        Vec3 vec3 = Render3D.project(x, y, z, sr.getScaleFactor(), pt);
        if (vec3 == null) {
            return;
        }
        double dx = vec3.x - (double) sr.getScaledWidth() / 2.0;
        double dy = vec3.y - (double) sr.getScaledHeight() / 2.0;
        boolean inFront = vec3.z < 1.0003684;
        if (!inFront) {
            dx *= -1.0;
            dy *= -1.0;
        }
        double angle = Math.atan2(dx, dy);
        double rot = Math.atan2(dy, dx) * (double) 57.29578f + 90.0;
        double dist = Math.hypot(dx, dy);
        double r = circleRadius.getInput();
        if (renderItem.isToggled()) {
            r += 20.0;
        }
        if (inFront && dist < r + 15.0) {
            return;
        }
        double cx = (double) sr.getScaledWidth() / 2.0;
        double cy = (double) sr.getScaledHeight() / 2.0;
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        double px = cx + r * sin;
        double py = cy + r * cos;
        LegacyGL.pushMatrix();
        LegacyGL.translate(px, py, 0.0);
        LegacyGL.rotate((float) rot, 0.0f, 0.0f, 1.0f);
        LegacyGL.scale(1.0f, 1.0f, 1.0f);
        if (arrow == Arrow.Caret) {
            if (n == -1) {
                LegacyGL.color(1.0f, 1.0f, 1.0f, 1.0f);
            } else {
                LegacyGL.color(kind.color.getRed() / 255.0f, kind.color.getGreen() / 255.0f, kind.color.getBlue() / 255.0f);
            }
            GL11.glEnable(3042);
            GL11.glDisable(3553);
            GL11.glBlendFunc(770, 771);
            GL11.glEnable(2848);
            double a = 35.0f * ((float) Math.PI / 180);
            double len = 9.0;
            double off = 5.0;
            GL11.glLineWidth(3.0f);
            GL11.glBegin(3);
            GL11.glVertex2d(Math.sin(-a) * len, Math.cos(-a) * len - off);
            GL11.glVertex2d(0.0, -off);
            GL11.glVertex2d(Math.sin(a) * len, Math.cos(a) * len - off);
            GL11.glEnd();
            GL11.glEnable(3553);
            GL11.glDisable(3042);
            GL11.glDisable(2848);
            if (n != -1) {
                RenderUtils.resetColor();
            }
        } else if (arrow == Arrow.Greater_than) {
            LegacyGL.rotate(-90.0f, 0.0f, 0.0f, 1.0f);
            LegacyGL.scale(1.5, 1.5, 1.5);
            xyz.daikirai.compat.LegacyText.drawString(Minecraft.getInstance().font, ">", -2.0f, -4.0f, n, false);
            if (n != -1) {
                RenderUtils.resetColor();
            }
        } else if (arrow == Arrow.Triangle) {
            Render3D.circle(0.0, 0.0, 5.0, 3, n);
        }
        LegacyGL.popMatrix();
        px = cx + (r - 13.0) * sin;
        py = cy + (r - 13.0) * cos;
        LegacyGL.pushMatrix();
        LegacyGL.translate(px, py, 0.0);
        LegacyGL.scale(0.8, 0.8, 0.8);
        String s = (int) mc.player.distanceTo(entity) + "m";
        xyz.daikirai.compat.LegacyText.drawString(Minecraft.getInstance().font, s, (float) (-mc.font.width(s)) / 2.0f, -4.0f, -1, true);
        LegacyGL.popMatrix();
        if (renderItem.isToggled()) {
            LegacyGL.pushMatrix();
            if (kind == Kind.Arrow) {
                px = cx + (r - 26.0) * sin;
                py = cy + (r - 26.0) * cos;
                LegacyGL.translate(px, py, 0.0);
                LegacyGL.scale(1.0f, 1.0f, 1.0f);
                LegacyGL.rotate((float) rot - 45.0f, 0.0f, 0.0f, 1.0f);
                xyz.daikirai.compat.RenderItem.INSTANCE.renderItemIntoGUI(kind.item, -12, -4);
            } else {
                px = cx + (r - 29.0) * sin;
                py = cy + (r - 29.0) * cos;
                LegacyGL.translate(px, py, 0.0);
                LegacyGL.scale(1.0f, 1.0f, 1.0f);
                xyz.daikirai.compat.RenderItem.INSTANCE.renderItemIntoGUI(kind.item, -8, -9);
            }
            LegacyGL.popMatrix();
        }
    }

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent e) {
        if (!e.world.isClientSide()) {
            return;
        }
        if (e.entity == mc.player) {
            this.tracked.clear();
        } else if (Chat.inWorld()) {
            if (e.entity instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow) {
                if (renderArrows.isToggled() && mc.player.distanceToSqr(e.entity) > this.threatDistSq && !this.tracked.contains(e.entity)) {
                    this.tracked.add(e.entity);
                }
            } else if (e.entity instanceof ThrownEnderpearl) {
                if (renderEnderPearls.isToggled() && (since(PlayerUtils.lastPearl) > this.throwGrace || mc.player.distanceToSqr(e.entity) > (double) this.ownDistSq)
                        && !this.tracked.contains(e.entity)) {
                    this.tracked.add(e.entity);
                }
            } else if (e.entity instanceof LargeFireball && renderFireballs.isToggled()
                    && (since(PlayerUtils.lastFireball) > this.throwGrace || mc.player.distanceToSqr(e.entity) > (double) this.ownDistSq)
                    && !this.tracked.contains(e.entity)) {
                this.tracked.add(e.entity);
            }
        }
    }

    private static long since(long t) {
        return Math.abs(System.currentTimeMillis() - t);
    }

    private boolean shouldRender(Entity entity, Kind kind) {
        if (renderOnlyThreats.isToggled() && kind == Kind.Fireball) {
            double range = 200.0;
            double step = 0.5;
            double x = entity.getX();
            double y = entity.getY();
            double z = entity.getZ();
            double mx = x - entity.xOld;
            double my = y - entity.yOld;
            double mz = z - entity.zOld;
            if (mx != 0.0 || my != 0.0 || mz != 0.0) {
                BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
                int i = 0;
                while ((double) i < range / step) {
                    double d = mc.player.distanceToSqr(x, y, z);
                    if (d <= this.threatDistSq) {
                        return true;
                    }
                    pos.set(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z));
                    Block block = mc.level.getBlockState(pos).getBlock();
                    if (!(block instanceof AirBlock) && !(block instanceof LiquidBlock) && !(block instanceof FireBlock)) break;
                    x += mx * step;
                    y += my * step;
                    z += mz * step;
                    ++i;
                }
            }
            return false;
        }
        if (kind == Kind.Player) {
            Player p = (Player) entity;
            if (Friends.isFriend(p.getName().getString())) {
                return false;
            }
            if (BotCheck.aboveSpawn(entity) || BotCheck.isBot(entity, false)) {
                return false;
            }
            if (Hypixel.sameTeam(p)) {
                return false;
            }
        }
        return true;
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !Chat.inWorld()
                || Overlay.screenOpen() && !WatermarkModule.replacesChestScreen()) {
            return;
        }
        for (Entity entity : this.tracked) {
            Kind kind = null;
            if (entity instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow) {
                if (!entity.onGround()) {
                    kind = Kind.Arrow;
                }
            } else if (entity instanceof ThrownEnderpearl) {
                kind = Kind.Ender_pearl;
            } else if (entity instanceof LargeFireball) {
                kind = Kind.Fireball;
            }
            if (kind == null) continue;
            this.render(entity, kind, e.renderTickTime);
        }
    }

    @Override
    public void onDisable() {
        this.tracked.clear();
    }

    @Override
    public void onUpdate() {
        if (!this.tracked.isEmpty()) {
            this.tracked.removeIf(en -> en == null || mc.level.getEntity(en.getId()) == null);
        }
    }
}
