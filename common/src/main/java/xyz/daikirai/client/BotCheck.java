package xyz.daikirai.client;

import xyz.daikirai.compat.LegacyWorld;
import xyz.daikirai.compat.LegacyPlayer;

import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;
import xyz.daikirai.compat.AxisAlignedBB;
import xyz.daikirai.compat.MathHelper;
import xyz.daikirai.compat.MovingObjectPosition;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Random;

public final class BotCheck {
    private static final Minecraft mc = Minecraft.getInstance();
    private static final Random RANDOM = new Random();

    public static HashMap<Player, Long> recentlySpawned = new HashMap<Player, Long>();
    private static long lastWatchdogMessage;
    private static int watchdogId;

    private static final String[] WATCHDOG = new String[]{
            "&cWatchdog just arrived. Staff is watching you RIGHT NOW!",
            "&cYo, Watchdog bot just rolled up. You're totally screwed, bro.",
            "&cWatchdog boutta spin da block on you. It's wraps fam.",
            "&cOh no, Watchdog just showed up. Time to say goodbye :/",
            "&cWatchdog's here and it's not looking good. RIP :(",
            "&cOh snap, Watchdog's here. Looks like the ban screen's coming up >_<",
            "&cYikes, Watchdog spotted you. You're in big trouble now!",
            "&cWatchdog's watching you closely. Better start praying!",
            "&cOh boy, Watchdog just entered the lobby. Things ain't looking good.",
            "&cWatchdog just said 'nice hacks' in chat. Pack it up, chief.",
            "&cBro, Watchdog just pulled up with receipts. It's GG for you."};

    private BotCheck() {
    }

    public static boolean aboveSpawn(Entity entity) {
        Module antiBot = ModuleManager.get("AntiBot");
        if (antiBot == null || !antiBot.isEnabled()) {
            return false;
        }
        SliderSetting pitSpawn = (SliderSetting) ModuleManager.setting(antiBot, "Pit spawn");
        return pitSpawn.getInput() != pitSpawn.defaultValue && entity.getY() >= pitSpawn.getInput();
    }

    public static boolean isBot(Entity entity) {
        return isBot(entity, true);
    }

    public static boolean isBot(Entity entity, boolean useSpawnDelay) {
        if (!(entity instanceof Player) || xyz.daikirai.compat.LegacyEntity.isDeadOrDying(entity)) {
            return true;
        }
        if (Hypixel.isFakeEntity(entity)) {
            return true;
        }
        Module antiBot = ModuleManager.get("AntiBot");
        if (antiBot == null || !antiBot.isEnabled()) {
            return false;
        }
        SliderSetting spawnDelay = (SliderSetting) ModuleManager.setting(antiBot, "Delay (spawn)");
        ButtonSetting disableInDuels = (ButtonSetting) ModuleManager.setting(antiBot, "^ Disable in duels");
        ButtonSetting tabList = (ButtonSetting) ModuleManager.setting(antiBot, "Tab list");
        ButtonSetting filterWatchdog = (ButtonSetting) ModuleManager.setting(antiBot, "Filter watchdog");
        Player p = (Player) entity;
        if (useSpawnDelay && spawnDelay.getInput() != spawnDelay.defaultValue && !recentlySpawned.isEmpty() && recentlySpawned.containsKey(p)
                && (!disableInDuels.isToggled() || !Hypixel.duels(2))) {
            return true;
        }
        if (tabList.isToggled() && Hypixel.info(p) == null) {
            return true;
        }
        if (!Hypixel.onHypixel()) {
            return false;
        }
        String name = p.getName().getString();
        if (name.isEmpty()) {
            return true;
        }
        if (p.getHealth() != 20.0f && name.length() >= 3 && name.charAt(0) == Chat.SECTION && name.charAt(1) == 'c') {
            return true;
        }
        String display = p.getDisplayName().getString();
        if (p.hurtDuration == 0) {
            int n = display.length();
            if (p.getHealth() == 20.0f) {
                if (display.charAt(0) != Chat.SECTION) {
                    if (n == 10) {
                        return true;
                    }
                    if (n >= 4 && display.charAt(0) == 'c' && display.charAt(1) == 'p' && display.charAt(2) == '_') {
                        return true;
                    }
                    if (display.equals("Opalsmith")) {
                        return true;
                    }
                }
                if (n == 12 && p.isSleeping() && display.charAt(0) == Chat.SECTION) {
                    return true;
                }
                if (n >= 7 && display.charAt(2) == '[' && display.charAt(3) == 'N' && display.charAt(6) == ']') {
                    return true;
                }
            } else if (n >= 3) {
                if (display.charAt(0) == Chat.SECTION) {
                    if (p.isInvisible() && display.charAt(1) == 'c') {
                        return true;
                    }
                } else {
                    return true;
                }
            }
        }
        PlayerInfo info;
        PlayerTeam team;
        if (filterWatchdog.isToggled() && display.length() >= 3 && display.charAt(0) == Chat.SECTION && display.charAt(1) == 'c'
                && (info = Hypixel.info(p)) != null && (team = info.getTeam()) != null && team.getName().isEmpty()) {
            long now = System.currentTimeMillis();
            if (p.getMainHandItem() != null && Math.abs(now - lastWatchdogMessage) >= 1000L) {
                lastWatchdogMessage = now;
                if (watchdogId == 0) {
                    Sounds.queue("note.pling", 1.0f, 1.0f);
                    Chat.print(WATCHDOG[RANDOM.nextInt(WATCHDOG.length)]);
                }
                watchdogId = xyz.daikirai.compat.LegacyPackets.id(p);
            }
            return true;
        }
        return false;
    }

    public static LivingEntity lookingAt(double range) {
        MovingObjectPosition mop = rayTrace(null, range, mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYRot(), mc.player.getXRot());
        if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY && mop.entityHit instanceof LivingEntity) {
            return (LivingEntity) mop.entityHit;
        }
        return null;
    }

    public static void resetWatchdog() {
        watchdogId = 0;
    }

    public static void renderWatchdog(float pt) {
        if (watchdogId == 0) {
            return;
        }
        Entity e = mc.level.getEntity(watchdogId);
        if (e == null) {
            watchdogId = 0;
            return;
        }
        xyz.daikirai.util.Render3D.entityBox(e, 2, java.awt.Color.red.getRGB(), pt);
    }

    public static MovingObjectPosition rayTraceBlocks(double d) {
        Vec3 eyes = new Vec3(mc.player.getX(), mc.player.getY() + (double) xyz.daikirai.compat.LegacyEntity.eyeHeight(mc.player), mc.player.getZ());
        Vec3 dir = look(mc.player.getYRot(), mc.player.getXRot());
        Vec3 end = eyes.add(dir.x * d, dir.y * d, dir.z * d);
        return xyz.daikirai.compat.LegacyWorld.rayTraceBlocks(mc.level, eyes, end, false, false, false);
    }

    public static Vec3 look(float yaw, float pitch) {
        float f3 = MathHelper.cos((yaw *= -((float) Math.PI / 180)) - (float) Math.PI);
        float f4 = MathHelper.sin(yaw - (float) Math.PI);
        float f5 = -MathHelper.cos(pitch *= -((float) Math.PI / 180));
        float f6 = MathHelper.sin(pitch);
        return new Vec3(f4 * f5, f6, f3 * f5);
    }

    public static MovingObjectPosition rayTrace(Entity only, double d, double x, double y, double z, float yaw, float pitch) {
        Entity hit = null;
        Vec3 eyes = new Vec3(x, y + (double) xyz.daikirai.compat.LegacyEntity.eyeHeight(mc.player), z);
        Vec3 dir = look(yaw, pitch);
        Vec3 end = eyes.add(dir.x * d, dir.y * d, dir.z * d);
        Vec3 hitVec = null;
        Entity view = mc.getCameraEntity();
        List<Entity> list = xyz.daikirai.compat.LegacyWorld.getEntitiesWithinAABBExcludingEntity(mc.level, view,
                xyz.daikirai.compat.LegacyHit.addCoord(view.getBoundingBox(), dir.x * d, dir.y * d, dir.z * d).inflate(1.0, 1.0, 1.0));
        double best = d;
        for (Entity e : list) {
            if (!xyz.daikirai.compat.LegacyPlayer.canCollide(e)) continue;
            if (only != null && e != only) continue;
            float border = 0.1F;
            AxisAlignedBB bb = xyz.daikirai.compat.AxisAlignedBB.from(e.getBoundingBox().inflate(border, border, border));
            MovingObjectPosition mop = xyz.daikirai.compat.LegacyHit.intercept(bb, eyes, end);
            if (bb.isVecInside(eyes)) {
                if (!(best >= 0.0)) continue;
                hit = e;
                hitVec = mop == null ? eyes : mop.hitVec;
                best = 0.0;
                continue;
            }
            double dist;
            if (mop == null || !((dist = eyes.distanceTo(mop.hitVec)) < best) && best != 0.0) continue;
            if (e == view.getRootVehicle()) {
                if (best != 0.0) continue;
                hit = e;
                hitVec = mop.hitVec;
                continue;
            }
            hit = e;
            hitVec = mop.hitVec;
            best = dist;
        }
        return hit == null ? null : new MovingObjectPosition(hit, hitVec);
    }
}
