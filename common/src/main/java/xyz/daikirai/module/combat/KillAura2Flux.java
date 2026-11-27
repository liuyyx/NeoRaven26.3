package xyz.daikirai.module.combat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.squid.Squid;
import net.minecraft.world.entity.player.Player;
import xyz.daikirai.compat.AxisAlignedBB;
import xyz.daikirai.compat.MathHelper;
import net.minecraft.world.phys.Vec3;
import xyz.daikirai.client.BotCheck;
import xyz.daikirai.client.Friends;
import xyz.daikirai.client.Hypixel;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.Setting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.util.RotationUtils;

/** Flux's target selection and cadence using the client's normal camera and attack path. */
final class KillAura2Flux {
    private final Minecraft mc = Minecraft.getInstance();
    final List<Setting> settings = new ArrayList<>();
    private final SliderSetting mode = mode("Flux mode", "Single", "Switch");
    private final SliderSetting priority = mode("Priority", "Angle", "Health", "FOV", "Range", "Armor");
    private final SliderSetting range = slider("Range", 4.2, 1, 8, .1, " m");
    private final SliderSetting aps = slider("APS", 10, 1, 20, 1, "");
    private final SliderSetting switchDelay = slider("Switch Delay", 1000, 100, 2000, 100, " ms");
    private final SliderSetting switchSize = slider("Switch Size", 3, 1, 8, 1, "");
    private final SliderSetting fov = slider("FOV", 360, 10, 360, 10, "°");
    private final ButtonSetting rotateInstantly = flag("Rotate Instantly", true);
    private final SliderSetting rotationSpeed = slider("Rotation Speed", 120, 30, 180, 1, "°");
    private final SliderSetting yawOffset = slider("Yaw Offset", 0, -1, 1, .1, "");
    private final SliderSetting pitchOffset = slider("Pitch Offset", 0, -1, 1, .1, "");
    private final ButtonSetting players = flag("Players", true);
    private final ButtonSetting mobs = flag("Mobs", false);
    private final ButtonSetting invisible = flag("Invisible", true);
    final ButtonSetting autoDisable = flag("Auto Disable", true);

    private final List<LivingEntity> candidates = new ArrayList<>();
    private ClientLevel world;
    private Player owner;
    private LivingEntity target;
    private long lastSwitch, nextAttack;

    void reset() {
        world = null;
        owner = null;
        clearTarget();
        nextAttack = 0;
    }

    boolean syncPlayer() {
        boolean changed = owner != null && (owner != mc.player || world != mc.level);
        if (owner != mc.player || world != mc.level) {
            reset();
            owner = mc.player;
            world = mc.level;
        }
        return changed;
    }

    void clearTarget() {
        candidates.clear();
        target = null;
        lastSwitch = 0;
    }

    String modeName() {
        return mode.options[(int) Math.round(mode.getInput())];
    }

    LivingEntity tick() {
        long now = System.nanoTime();
        candidates.clear();
        for (Entity entity : world.entitiesForRendering()) {
            if (entity instanceof LivingEntity && valid((LivingEntity) entity)) {
                candidates.add((LivingEntity) entity);
            }
        }
        if (candidates.isEmpty()) {
            clearTarget();
            return null;
        }
        candidates.sort(comparator().thenComparingInt(Entity::getId));
        if (mode.getInput() == 0) {
            target = candidates.get(0);
        } else {
            int count = Math.min(candidates.size(), (int) switchSize.getInput());
            int index = candidates.indexOf(target);
            if (index < 0 || index >= count) {
                target = candidates.get(0);
                lastSwitch = now;
            } else if (now - lastSwitch >= switchDelay.getInput() * 1_000_000L) {
                target = candidates.get((index + 1) % count);
                lastSwitch = now;
            }
        }
        // The renderer updates the vanilla mouse-over result after camera rotation.
        // Requiring that hit keeps actual attacks within normal reach and line of sight.
        if (now >= nextAttack && xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult) != null && xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).entityHit == target
                && xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).hitVec != null
                && owner.getEyePosition(1).distanceTo(xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).hitVec) <= PlayerUtils.vanillaReach()
                && !owner.isUsingItem()) {
            PlayerUtils.attack(target, false);
            nextAttack = now + (long) (1_000_000_000L / aps.getInput());
        }
        rotate();
        return target;
    }

    private boolean valid(LivingEntity entity) {
        if (entity == owner || !entity.isAlive() || entity.deathTime != 0
                || (!invisible.isToggled() && entity.isInvisible())
                || owner.distanceToSqr(entity) > range.getInput() * range.getInput()
                || (fov.getInput() < 360 && !PlayerUtils.inFov((float) fov.getInput(), entity))) {
            return false;
        }
        if (entity instanceof Player) {
            Player player = (Player) entity;
            if (!players.isToggled() || player.isSpectator() || Friends.isFriend(player.getName().getString())
                    || Hypixel.sameTeam(player) || BotCheck.isBot(player)) return false;
        } else if (!mobs.isToggled() || !(entity instanceof PathfinderMob || entity instanceof Slime
                || entity instanceof Bat || entity instanceof Squid)) {
            return false;
        }
        return RotationUtils.canSee(entity);
    }

    private Comparator<LivingEntity> comparator() {
        switch ((int) priority.getInput()) {
            case 1: return Comparator.comparingDouble(LivingEntity::getHealth);
            case 2: return Comparator.comparingDouble(this::viewAngle);
            case 3: return Comparator.comparingDouble(e -> owner.distanceToSqr(e));
            case 4: return Comparator.comparingInt(LivingEntity::getArmorValue);
            default: return Comparator.comparingDouble(this::yawDifference);
        }
    }

    private double yawDifference(LivingEntity entity) {
        float[] wanted = RotationUtils.toEntityBox(entity);
        return Math.abs(MathHelper.wrapAngleTo180_float(wanted[0] - owner.getYRot()));
    }

    private double viewAngle(LivingEntity entity) {
        float[] wanted = RotationUtils.toEntityBox(entity);
        double yaw = MathHelper.wrapAngleTo180_float(wanted[0] - owner.getYRot());
        return Math.hypot(yaw, wanted[1] - owner.getXRot());
    }

    private void rotate() {
        AxisAlignedBB box = xyz.daikirai.compat.AxisAlignedBB.from(target.getBoundingBox());
        double horizontal = MathHelper.clamp_double(.5 + yawOffset.getInput() / 2, .05, .95);
        double vertical = MathHelper.clamp_double(.5 + pitchOffset.getInput() / 2, .05, .95);
        Vec3 point = new Vec3(box.minX + (box.maxX - box.minX) * horizontal,
                box.minY + (box.maxY - box.minY) * vertical, box.minZ + (box.maxZ - box.minZ) * horizontal);
        if (xyz.daikirai.compat.LegacyWorld.rayTraceBlocks(world, owner.getEyePosition(1), point, false, false, false) != null) {
            Vec3 visible = RotationUtils.visiblePoint(target);
            if (visible != null) point = visible;
        }
        float[] wanted = RotationUtils.toVec(point);
        float step = rotateInstantly.isToggled() ? 180 : (float) rotationSpeed.getInput();
        owner.setYRot(owner.getYRot() + (MathHelper.clamp_float(
                MathHelper.wrapAngleTo180_float(wanted[0] - owner.getYRot()), -step, step)));
        owner.setXRot(owner.getXRot() + (MathHelper.clamp_float(wanted[1] - owner.getXRot(), -step, step)));
    }

    private SliderSetting slider(String name, double value, double min, double max, double step, String suffix) {
        SliderSetting setting = new SliderSetting(name, "", suffix, value, min, max, step, null, null);
        settings.add(setting);
        return setting;
    }

    private SliderSetting mode(String name, String... options) {
        SliderSetting setting = new SliderSetting(name, "", "", 0, 0, options.length - 1, 1, options, null);
        settings.add(setting);
        return setting;
    }

    private ButtonSetting flag(String name, boolean value) {
        ButtonSetting setting = new ButtonSetting(name, value);
        settings.add(setting);
        return setting;
    }
}
