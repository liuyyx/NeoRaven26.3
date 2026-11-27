package xyz.daikirai.module.render;

import xyz.daikirai.compat.LegacyWorld;
import xyz.daikirai.compat.LegacyPlayer;
import xyz.daikirai.compat.LegacyRender;
import xyz.daikirai.compat.LegacyPos;
import xyz.daikirai.compat.LegacyText;

import net.minecraft.client.Minecraft;

import xyz.daikirai.client.BotCheck;
import xyz.daikirai.client.Chat;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.util.Render3D;
import xyz.daikirai.util.RenderUtils;
import xyz.daikirai.util.Strings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.LiquidBlock;
import xyz.daikirai.compat.gl.LegacyGL;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import xyz.daikirai.compat.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import xyz.daikirai.compat.AxisAlignedBB;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import xyz.daikirai.compat.MathHelper;
import xyz.daikirai.compat.MovingObjectPosition;
import net.minecraft.world.phys.Vec3;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.EntityJoinWorldEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.gl.GL11;

import java.util.ArrayList;
import java.util.List;

public class TrajectoriesModule extends Module {
    public static ButtonSetting autoScaleTarget, disableUnchargedBow, highlightOnEntity, drawBlockOutline, shortenLine, bow, egg, enderPearl,
            enderPearlThrown, fireballEnemy, fireballThrown, snowball;
    private static int held;
    private final int reach = 75;
    private BlockPos hitBlock;
    private final List<Entity> thrown = new ArrayList<Entity>();
    private final List<LivingEntity> aiming = new ArrayList<LivingEntity>();

    public TrajectoriesModule(int key) {
        super("Trajectories", Category.render, key);
    }

    public void link() {
        autoScaleTarget = (ButtonSetting) ModuleManager.setting(this, "Auto-scale target");
        disableUnchargedBow = (ButtonSetting) ModuleManager.setting(this, "Disable uncharged bow");
        highlightOnEntity = (ButtonSetting) ModuleManager.setting(this, "Highlight on entity");
        drawBlockOutline = (ButtonSetting) ModuleManager.setting(this, "Draw block outline");
        shortenLine = (ButtonSetting) ModuleManager.setting(this, "Shorten line");
        bow = (ButtonSetting) ModuleManager.setting(this, "Bow");
        egg = (ButtonSetting) ModuleManager.setting(this, "Egg");
        enderPearl = (ButtonSetting) ModuleManager.setting(this, "Ender pearl");
        enderPearlThrown = (ButtonSetting) ModuleManager.setting(this, "Ender pearl (thrown)");
        fireballEnemy = (ButtonSetting) ModuleManager.setting(this, "Fireball (enemy)");
        fireballThrown = (ButtonSetting) ModuleManager.setting(this, "Fireball (thrown)");
        snowball = (ButtonSetting) ModuleManager.setting(this, "Snowball");
    }

    @Override
    public void onUpdate() {
        held = heldType();
        if (!this.thrown.isEmpty()) {
            this.thrown.removeIf(e -> e == null || mc.level.getEntity(e.getId()) == null);
        }
        if (fireballEnemy.isToggled()) {
            this.aiming.clear();
            for (Player p : mc.level.players()) {
                if (p != mc.player && p.deathTime == 0) {
                    ItemStack s = p.getMainHandItem();
                    if (s != null && s.getItem() == Items.fire_charge && !BotCheck.isBot(p, false)) {
                        this.aiming.add(p);
                    }
                }
            }
        }
    }

    public static int heldType() {
        ItemStack s = mc.player.getMainHandItem();
        if (s != null) {
            Item item = s.getItem();
            if (item != Items.bow) {
                if (item == Items.egg) {
                    return !egg.isToggled() ? 0 : 1;
                }
                if (item == Items.ender_pearl) {
                    return !enderPearl.isToggled() ? 0 : 1;
                }
                if (item == Items.snowball) {
                    return !snowball.isToggled() ? 0 : 1;
                }
            } else if (bow.isToggled()) {
                return disableUnchargedBow.isToggled() && !mc.player.isUsingItem() ? 0 : 2;
            }
        }
        return 0;
    }

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent e) {
        if (!e.world.isClientSide()) {
            return;
        }
        if (e.entity == mc.player) {
            this.thrown.clear();
            return;
        }
        if (!Chat.inWorld()) {
            return;
        }
        if (e.entity instanceof ThrownEnderpearl) {
            if (enderPearlThrown.isToggled() && !this.thrown.contains(e.entity)) {
                this.thrown.add(e.entity);
            }
        } else if (e.entity instanceof LargeFireball && fireballThrown.isToggled() && !this.thrown.contains(e.entity)) {
            this.thrown.add(e.entity);
        }
    }

    private void timeLabel(BlockPos pos, double seconds, float pitch, float yaw, double cx, double cy, double cz) {
        String s = Strings.round(seconds, 1) + "s";
        double x = (double) pos.getX() + 0.5 - cx;
        double y = (double) pos.getY() + 0.5 - cy;
        double z = (double) pos.getZ() + 0.5 - cz;
        LegacyGL.pushMatrix();
        LegacyGL.translate(x, y, z);
        LegacyGL.rotate(-yaw, 0.0f, 1.0f, 0.0f);
        LegacyGL.rotate(pitch, 1.0f, 0.0f, 0.0f);
        double d = mc.player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos));
        float sc = (float) Math.min(0.025 * (1.0 + d / 500.0), 0.1);
        LegacyGL.scale(-sc, -sc, sc);
        LegacyGL.enableTexture2D();
        LegacyGL.enableBlend();
        LegacyGL.blendFunc(770, 771);
        int w = xyz.daikirai.compat.LegacyText.getStringWidth(Minecraft.getInstance().font, s);
        xyz.daikirai.compat.LegacyText.drawString(Minecraft.getInstance().font, s, (float) (-w / 2), -4.0f, -1, true);
        LegacyGL.disableBlend();
        LegacyGL.disableTexture2D();
        LegacyGL.popMatrix();
    }

    private void pearlPath(Entity e, double cx, double cy, double cz, float pitch, float yaw) {
        double mx = e.getDeltaMovement().x;
        if (Double.isNaN(mx)) {
            return;
        }
        float r = 0.45f;
        float g = 0.15f;
        float b = 1.0f;
        LegacyGL.color(r, g, b, 0.8f);
        GL11.glLineWidth(2.0f);
        double my = e.getDeltaMovement().y;
        double mz = e.getDeltaMovement().z;
        Vec3 pos = new Vec3(e.getX(), e.getY(), e.getZ());
        Vec3 hit = null;
        BlockPos block = null;
        GL11.glBegin(3);
        GL11.glVertex3d(pos.x - cx, pos.y - cy, pos.z - cz);
        int ticks = 0;
        for (int i = 0; i < 100; ++i) {
            ++ticks;
            Vec3 next = new Vec3(pos.x + mx, pos.y + my, pos.z + mz);
            MovingObjectPosition mop = xyz.daikirai.compat.LegacyWorld.rayTraceBlocks(mc.level, pos, next, false, true, false);
            if (mop != null && mop.hitVec != null) {
                next = hit = mop.hitVec;
                if (mop.getBlockPos() != null) {
                    block = mop.getBlockPos();
                }
                GL11.glVertex3d(next.x - cx, next.y - cy, next.z - cz);
                break;
            }
            GL11.glVertex3d(next.x - cx, next.y - cy, next.z - cz);
            pos = next;
            mx *= 0.99;
            my *= 0.99;
            mz *= 0.99;
            my -= 0.03;
            if (pos.y < 0.0) break;
        }
        GL11.glEnd();
        if (hit != null) {
            GL11.glDisable(2929);
            GL11.glDepthMask(false);
            if (block != null) {
                this.outline(block, cx, cy, cz, r, g, b, true);
                this.timeLabel(block, (double) ticks / 20.0, pitch, yaw, cx, cy, cz);
            }
            GL11.glEnable(2929);
            GL11.glDepthMask(true);
        }
    }

    private void outline(BlockPos pos, double cx, double cy, double cz, float r, float g, float b, boolean fill) {
        AxisAlignedBB bb = new AxisAlignedBB((double) pos.getX() - cx, (double) pos.getY() - cy, (double) pos.getZ() - cz,
                (double) (pos.getX() + 1) - cx, (double) (pos.getY() + 1) - cy, (double) (pos.getZ() + 1) - cz);
        if (fill) {
            LegacyGL.color(r, g, b, 0.5f);
            GL11.glLineWidth(2.0f);
            GL11.glBegin(7);
            GL11.glVertex3d(bb.minX, bb.minY, bb.minZ);
            GL11.glVertex3d(bb.maxX, bb.minY, bb.minZ);
            GL11.glVertex3d(bb.maxX, bb.maxY, bb.minZ);
            GL11.glVertex3d(bb.minX, bb.maxY, bb.minZ);
            GL11.glVertex3d(bb.minX, bb.minY, bb.maxZ);
            GL11.glVertex3d(bb.minX, bb.maxY, bb.maxZ);
            GL11.glVertex3d(bb.maxX, bb.maxY, bb.maxZ);
            GL11.glVertex3d(bb.maxX, bb.minY, bb.maxZ);
            GL11.glVertex3d(bb.minX, bb.minY, bb.minZ);
            GL11.glVertex3d(bb.minX, bb.minY, bb.maxZ);
            GL11.glVertex3d(bb.maxX, bb.minY, bb.maxZ);
            GL11.glVertex3d(bb.maxX, bb.minY, bb.minZ);
            GL11.glVertex3d(bb.minX, bb.maxY, bb.minZ);
            GL11.glVertex3d(bb.maxX, bb.maxY, bb.minZ);
            GL11.glVertex3d(bb.maxX, bb.maxY, bb.maxZ);
            GL11.glVertex3d(bb.minX, bb.maxY, bb.maxZ);
            GL11.glVertex3d(bb.minX, bb.minY, bb.minZ);
            GL11.glVertex3d(bb.minX, bb.maxY, bb.minZ);
            GL11.glVertex3d(bb.minX, bb.maxY, bb.maxZ);
            GL11.glVertex3d(bb.minX, bb.minY, bb.maxZ);
            GL11.glVertex3d(bb.maxX, bb.minY, bb.minZ);
            GL11.glVertex3d(bb.maxX, bb.minY, bb.maxZ);
            GL11.glVertex3d(bb.maxX, bb.maxY, bb.maxZ);
            GL11.glVertex3d(bb.maxX, bb.maxY, bb.minZ);
            GL11.glEnd();
            LegacyGL.color(r, g, b, 0.8f);
        }
        xyz.daikirai.compat.LegacyRender.drawSelectionBox(bb);
    }

    private void aimLine(LivingEntity e, double cx, double cy, double cz, float pt) {
        double x = e.xOld + (e.getX() - e.xOld) * (double) pt;
        double y = e.yOld + (e.getY() - e.yOld) * (double) pt + (double) xyz.daikirai.compat.LegacyEntity.eyeHeight(e);
        double z = e.zOld + (e.getZ() - e.zOld) * (double) pt;
        float yaw = e.yRotO + (e.getYRot() - e.yRotO) * pt;
        float pitch = e.xRotO + (e.getXRot() - e.xRotO) * pt;
        double ry = Math.toRadians(yaw);
        double rp = Math.toRadians(pitch);
        double dx = -Math.sin(ry) * Math.cos(rp);
        double dy = -Math.sin(rp);
        double dz = Math.cos(ry) * Math.cos(rp);
        Vec3 from = new Vec3(x, y, z);
        Vec3 to = new Vec3(x + dx * (double) this.reach, y + dy * (double) this.reach, z + dz * (double) this.reach);
        this.hitBlock = null;
        Vec3 end = this.trace(e, from, to);
        float r = 1.0f;
        float g = 0.45f;
        float b = 0.0f;
        LegacyGL.color(r, g, b, 0.8f);
        GL11.glLineWidth(2.0f);
        GL11.glBegin(1);
        GL11.glVertex3d(from.x - cx, from.y - cy, from.z - cz);
        GL11.glVertex3d(end.x - cx, end.y - cy, end.z - cz);
        GL11.glEnd();
        if (this.hitBlock != null) {
            GL11.glDisable(2929);
            GL11.glDepthMask(false);
            this.outline(this.hitBlock, cx, cy, cz, r, g, b, false);
            GL11.glEnable(2929);
            GL11.glDepthMask(true);
        }
    }

    private Vec3 trace(Entity entity, Vec3 from, Vec3 to) {
        Vec3 end;
        double best;
        BlockPos start = xyz.daikirai.compat.LegacyPos.of(MathHelper.floor_double(from.x), MathHelper.floor_double(from.y), MathHelper.floor_double(from.z));
        Block block = mc.level.getBlockState(start).getBlock();
        if (!(block instanceof AirBlock || block instanceof LiquidBlock || block instanceof FireBlock)) {
            this.hitBlock = start;
            return from;
        }
        MovingObjectPosition mop = xyz.daikirai.compat.LegacyWorld.rayTraceBlocks(mc.level, from, to, false, true, false);
        if (mop != null && mop.hitVec != null) {
            end = mop.hitVec;
            this.hitBlock = mop.getBlockPos();
            best = from.distanceToSqr(end);
        } else {
            end = to;
            best = from.distanceToSqr(to);
        }
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len != 0.0) {
            dx /= len;
            dy /= len;
            dz /= len;
        }
        net.minecraft.world.phys.AABB area = entity.getBoundingBox().expandTowards(to.x - from.x, to.y - from.y, to.z - from.z).inflate(1.0, 1.0, 1.0);
        for (Entity other : mc.level.getEntities(entity, area)) {
            double d;
            if (!xyz.daikirai.compat.LegacyPlayer.canCollide(other)) continue;
            float border = Math.max(0.1F, 0.3f);
            AxisAlignedBB bb = xyz.daikirai.compat.AxisAlignedBB.from(other.getBoundingBox().inflate(border, border, border));
            if (bb.isVecInside(from)) {
                if (!(best > 0.0)) continue;
                this.hitBlock = start;
                end = from;
                best = from.distanceToSqr(end);
                continue;
            }
            MovingObjectPosition hit = xyz.daikirai.compat.LegacyHit.intercept(bb, from, to);
            if (hit == null || hit.hitVec == null || !((d = from.distanceToSqr(hit.hitVec)) < best)) continue;
            double step = (double) border + 0.001;
            this.hitBlock = xyz.daikirai.compat.LegacyPos.of(MathHelper.floor_double(hit.hitVec.x + dx * step), MathHelper.floor_double(hit.hitVec.y + dy * step), MathHelper.floor_double(hit.hitVec.z + dz * step));
            AxisAlignedBB cell = new AxisAlignedBB(this.hitBlock.getX(), this.hitBlock.getY(), this.hitBlock.getZ(), this.hitBlock.getX() + 1,
                    this.hitBlock.getY() + 1, this.hitBlock.getZ() + 1);
            MovingObjectPosition cellHit = xyz.daikirai.compat.LegacyHit.intercept(cell, from, to);
            end = cellHit != null && cellHit.hitVec != null ? cellHit.hitVec : hit.hitVec;
            best = d;
        }
        return end;
    }

    @Override
    public void guiButtonToggled(ButtonSetting b) {
        if (b == fireballEnemy && !b.isToggled()) {
            this.aiming.clear();
        }
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        if (!Chat.inWorld()) {
            return;
        }
        if (held != 0) {
            float yaw = (float) Math.toRadians(mc.player.getYRot());
            float pitch = (float) Math.toRadians(mc.player.getXRot());
            EntityRenderDispatcher rm = mc.getEntityRenderDispatcher();
            double x = xyz.daikirai.compat.LegacyRender.viewX(rm) - (double) (MathHelper.cos(yaw) * 0.16f);
            double y = xyz.daikirai.compat.LegacyRender.viewY(rm) + (double) xyz.daikirai.compat.LegacyEntity.eyeHeight(mc.player) - 0.1;
            double z = xyz.daikirai.compat.LegacyRender.viewZ(rm) - (double) (MathHelper.sin(yaw) * 0.16f);
            boolean isBow = held == 2;
            float power = isBow ? 1.0f : 0.4f;
            float mx = -MathHelper.sin(yaw) * MathHelper.cos(pitch) * power;
            float my = -MathHelper.sin(pitch) * power;
            float mz = MathHelper.cos(yaw) * MathHelper.cos(pitch) * power;
            double len = Math.sqrt(mx * mx + my * my + mz * mz);
            mx = (float) ((double) mx / len);
            my = (float) ((double) my / len);
            mz = (float) ((double) mz / len);
            if (isBow) {
                float use = (float) (72000 - mc.player.getUseItemRemainingTicks()) + e.partialTicks;
                float f = use / 20.0f;
                if ((f = (f * f + f * 2.0f) / 3.0f) > 1.0f) {
                    f = 1.0f;
                }
                mx *= (f *= 3.0f);
                my *= f;
                mz *= f;
            } else {
                mx = (float) ((double) mx * 1.5);
                my = (float) ((double) my * 1.5);
                mz = (float) ((double) mz * 1.5);
            }
            GL11.glPushMatrix();
            GL11.glEnable(2848);
            GL11.glBlendFunc(770, 771);
            GL11.glEnable(3042);
            GL11.glDisable(3553);
            GL11.glDisable(2929);
            GL11.glEnable(32925);
            GL11.glDepthMask(false);
            double gravity = isBow ? 0.05 : 0.03;
            ArrayList<double[]> points = new ArrayList<double[]>();
            MovingObjectPosition blockHit = null;
            Entity entityHit = null;
            Direction entityFace = null;
            Direction blockFace = null;
            for (int i = 0; i < 100; ++i) {
                for (int n2 = 0; n2 < 2; ++n2) {
                    points.add(new double[]{x - xyz.daikirai.compat.LegacyRender.viewX(rm), y - xyz.daikirai.compat.LegacyRender.viewY(rm), z - xyz.daikirai.compat.LegacyRender.viewZ(rm)});
                    Vec3 from = new Vec3(x, y, z);
                    Vec3 to = new Vec3(x + (double) (mx / (float) 2), y + (double) (my / (float) 2), z + (double) (mz / (float) 2));
                    double sx = mx / (float) 2;
                    double sy = my / (float) 2;
                    double sz = mz / (float) 2;
                    x = to.x;
                    y = to.y;
                    z = to.z;
                    double drag = Math.pow(0.99, 1.0 / (double) 2);
                    mx = (float) ((double) mx * drag);
                    my = (float) ((double) my * drag);
                    mz = (float) ((double) mz * drag);
                    my = (float) ((double) my - gravity / (double) 2);
                    double h = 0.5;
                    AxisAlignedBB area = new AxisAlignedBB(x - h, y - h, z - h, x + h, y + h, z + h).inflate(1.0, 1.0, 1.0);
                    List<Entity> list = xyz.daikirai.compat.LegacyWorld.getEntitiesWithinAABBExcludingEntity(mc.level, mc.getCameraEntity(), area);
                    double best = 0.0;
                    for (Entity other : list) {
                        if (!(other instanceof LivingEntity) || other instanceof ArmorStand || !xyz.daikirai.compat.LegacyPlayer.canCollide(other) || ((LivingEntity) other).deathTime != 0) continue;
                        if (other instanceof Player && BotCheck.isBot(other, false)) continue;
                        AxisAlignedBB bb = xyz.daikirai.compat.AxisAlignedBB.from(other.getBoundingBox().inflate(0.3f, 0.3f, 0.3f));
                        MovingObjectPosition hit = xyz.daikirai.compat.LegacyHit.intercept(bb, from, to);
                        if (hit == null) continue;
                        double d = from.distanceToSqr(hit.hitVec);
                        if (entityHit != null && !(d < best)) continue;
                        entityHit = other;
                        entityFace = hit.sideHit;
                        best = d;
                    }
                    blockHit = xyz.daikirai.compat.LegacyWorld.rayTraceBlocks(mc.level, from, to, false, false, false);
                    if (blockHit != null) {
                        blockFace = blockHit.sideHit;
                    }
                    if (entityHit != null || blockHit != null) break;
                }
                if (entityHit != null || blockHit != null) break;
            }
            if (entityHit != null && blockHit != null) {
                if (mc.player.distanceToSqr(entityHit) >= xyz.daikirai.compat.LegacyEntity.distanceSqToCenter(mc.player, blockHit.getBlockPos())) {
                    entityHit = null;
                    entityFace = null;
                } else {
                    blockHit = null;
                    blockFace = null;
                }
            }
            Direction face = entityFace == null ? blockFace : entityFace;
            if (entityHit != null && highlightOnEntity.isToggled()) {
                Render3D.color(-55770);
            } else if (face == Direction.UP) {
                Render3D.color(-14221530);
            } else {
                LegacyGL.color(1.0f, 1.0f, 1.0f);
            }
            GL11.glLineWidth(1.8f);
            GL11.glBegin(3);
            for (int i = 0; i < points.size(); ++i) {
                if (i == 0 && shortenLine.isToggled()) continue;
                double[] p = points.get(i);
                GL11.glVertex3d(p[0], p[1], p[2]);
            }
            double ex = x - xyz.daikirai.compat.LegacyRender.viewX(rm);
            double ey = y - xyz.daikirai.compat.LegacyRender.viewY(rm);
            double ez = z - xyz.daikirai.compat.LegacyRender.viewZ(rm);
            double dist = 0.0;
            if (entityHit != null) {
                dist = mc.player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(entityHit.blockPosition()));
            } else if (blockHit != null) {
                dist = mc.player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(blockHit.getBlockPos()));
            }
            if (face != null) {
                double s = autoScaleTarget.isToggled() ? Math.min(0.1 * (1.0 + dist / 500.0), 0.5) : 0.1;
                switch (face) {
                    case WEST:
                    case EAST:
                        GL11.glVertex3d(ex, ey, ez);
                        GL11.glVertex3d(ex, ey - s, ez - s);
                        GL11.glVertex3d(ex, ey + s, ez + s);
                        GL11.glVertex3d(ex, ey, ez);
                        GL11.glVertex3d(ex, ey - s, ez + s);
                        GL11.glVertex3d(ex, ey + s, ez - s);
                        break;
                    case NORTH:
                    case SOUTH:
                        GL11.glVertex3d(ex, ey, ez);
                        GL11.glVertex3d(ex - s, ey - s, ez);
                        GL11.glVertex3d(ex + s, ey + s, ez);
                        GL11.glVertex3d(ex, ey, ez);
                        GL11.glVertex3d(ex + s, ey - s, ez);
                        GL11.glVertex3d(ex - s, ey + s, ez);
                        break;
                    case DOWN:
                    case UP:
                        GL11.glVertex3d(ex, ey, ez);
                        GL11.glVertex3d(ex - s, ey, ez - s);
                        GL11.glVertex3d(ex + s, ey, ez + s);
                        GL11.glVertex3d(ex, ey, ez);
                        GL11.glVertex3d(ex + s, ey, ez - s);
                        GL11.glVertex3d(ex - s, ey, ez + s);
                }
            }
            LegacyGL.resetColor();
            GL11.glEnd();
            GL11.glDisable(3042);
            GL11.glEnable(3553);
            GL11.glEnable(2929);
            GL11.glDisable(32925);
            GL11.glDepthMask(true);
            GL11.glDisable(2848);
            GL11.glPopMatrix();
            if (blockHit != null && face != null && drawBlockOutline.isToggled()) {
                int n3 = face == Direction.UP ? -14221530 : -1;
                Render3D.face(blockHit.getBlockPos(), face, n3, true, false);
            }
        }
        if (!this.thrown.isEmpty() || !this.aiming.isEmpty()) {
            EntityRenderDispatcher rm = mc.getEntityRenderDispatcher();
            double cx = xyz.daikirai.compat.LegacyRender.viewX(rm);
            double cy = xyz.daikirai.compat.LegacyRender.viewY(rm);
            double cz = xyz.daikirai.compat.LegacyRender.viewZ(rm);
            GL11.glPushMatrix();
            LegacyGL.disableTexture2D();
            GL11.glEnable(3042);
            GL11.glBlendFunc(770, 771);
            GL11.glEnable(2848);
            for (LivingEntity en : this.aiming) {
                this.aimLine(en, cx, cy, cz, e.partialTicks);
            }
            for (Entity en : this.thrown) {
                if (en instanceof ThrownEnderpearl) {
                    this.pearlPath(en, cx, cy, cz, xyz.daikirai.compat.LegacyRender.viewPitch(rm), xyz.daikirai.compat.LegacyRender.viewYaw(rm));
                    continue;
                }
                if (!(en instanceof LargeFireball)) continue;
                this.fireballPath(en, cx, cy, cz, xyz.daikirai.compat.LegacyRender.viewPitch(rm), xyz.daikirai.compat.LegacyRender.viewYaw(rm));
            }
            GL11.glDisable(2848);
            GL11.glDisable(3042);
            LegacyGL.enableTexture2D();
            GL11.glPopMatrix();
            RenderUtils.resetColor();
        }
    }

    public void cross(Vec3 v, double nx, double ny, double nz, double cx, double cy, double cz) {
        double s = 0.1;
        double x = v.x - cx;
        double y = v.y - cy;
        double z = v.z - cz;
        double ux = 0.0;
        double uy = 1.0;
        double uz = 0.0;
        if (Math.abs(ny) > 0.95) {
            ux = 1.0;
            uy = 0.0;
        }
        double ax = ny * uz - nz * uy;
        double ay = nz * ux - nx * uz;
        double az = nx * uy - ny * ux;
        double len = Math.sqrt(ax * ax + ay * ay + az * az);
        if (len != 0.0) {
            ax /= len;
            ay /= len;
            az /= len;
            double bx = ay * nz - az * ny;
            double by = az * nx - ax * nz;
            double bz = ax * ny - ay * nx;
            double p1x = (ax + bx) * s;
            double p1y = (ay + by) * s;
            double p1z = (az + bz) * s;
            double p2x = (ax - bx) * s;
            double p2y = (ay - by) * s;
            double p2z = (az - bz) * s;
            GL11.glLineWidth(2.0f);
            GL11.glBegin(1);
            GL11.glVertex3d(x - p1x, y - p1y, z - p1z);
            GL11.glVertex3d(x + p1x, y + p1y, z + p1z);
            GL11.glVertex3d(x - p2x, y - p2y, z - p2z);
            GL11.glVertex3d(x + p2x, y + p2y, z + p2z);
            GL11.glEnd();
        }
    }

    private void fireballPath(Entity e, double cx, double cy, double cz, float pitch, float yaw) {
        float r = 1.0f;
        float g = 0.1f;
        float b = 0.1f;
        LegacyGL.color(r, g, b, 0.8f);
        double dx = e.getX() - e.xOld;
        double dy = e.getY() - e.yOld;
        double dz = e.getZ() - e.zOld;
        if (dx == 0.0 && dy == 0.0 && dz == 0.0) {
            dx = e.getDeltaMovement().x;
            dy = e.getDeltaMovement().y;
            dz = e.getDeltaMovement().z;
        }
        double speed = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (speed == 0.0 || Double.isNaN(speed)) {
            return;
        }
        dx /= speed;
        dy /= speed;
        dz /= speed;
        Vec3 from = new Vec3(e.getX(), e.getY(), e.getZ());
        Vec3 to = new Vec3(e.getX() + dx * (double) this.reach, e.getY() + dy * (double) this.reach, e.getZ() + dz * (double) this.reach);
        this.hitBlock = null;
        Vec3 end = this.trace(e, from, to);
        GL11.glLineWidth(3.0f);
        GL11.glBegin(1);
        GL11.glVertex3d(from.x - cx, from.y - cy, from.z - cz);
        GL11.glVertex3d(end.x - cx, end.y - cy, end.z - cz);
        GL11.glEnd();
        if (this.hitBlock == null) {
            return;
        }
        GL11.glDisable(2929);
        GL11.glDepthMask(false);
        this.outline(this.hitBlock, cx, cy, cz, r, g, b, true);
        double seconds = from.distanceTo(end) / speed / 20.0;
        this.timeLabel(this.hitBlock, seconds, pitch, yaw, cx, cy, cz);
        GL11.glEnable(2929);
        GL11.glDepthMask(true);
    }

    @Override
    public void onDisable() {
        held = 0;
        this.thrown.clear();
        this.aiming.clear();
    }
}
