package xyz.daikirai.module.player;

import net.minecraft.network.protocol.Packet;

import xyz.daikirai.util.PacketUtils;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.util.RotationUtils;
import xyz.daikirai.client.Hypixel;
import xyz.daikirai.client.Overlay;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import xyz.daikirai.compat.EntityJoinWorldEvent;
import xyz.daikirai.compat.SubscribeEvent;

import java.util.HashSet;

public class AntiFireballModule extends Module {
    public static AntiFireballModule instance;
    public static SliderSetting fov, range;
    public static ButtonSetting disableWhileFlying, disableWhileScaffold, rotateWithBlocks, rotateWithProjectiles, silentSwing;
    private final HashSet<Entity> fireballs = new HashSet<>();
    private double lastRange;
    private double rangeSq;
    private static int ticks;
    public static Fireball target;
    public static boolean pending;

    public AntiFireballModule(int key) {
        super("AntiFireball", Category.player, key);
        instance = this;
    }

    public void link() {
        fov = (SliderSetting) ModuleManager.setting(this, "FOV");
        range = (SliderSetting) ModuleManager.setting(this, "Range");
        disableWhileFlying = (ButtonSetting) ModuleManager.setting(this, "Disable while flying");
        disableWhileScaffold = (ButtonSetting) ModuleManager.setting(this, "Disable while scaffold");
        rotateWithBlocks = (ButtonSetting) ModuleManager.setting(this, "Rotate with blocks");
        rotateWithProjectiles = (ButtonSetting) ModuleManager.setting(this, "Rotate with projectiles");
        silentSwing = (ButtonSetting) ModuleManager.setting(this, "Silent swing");
    }

    @Override
    public void onPreUpdateAlways() {
        if (pending) {
            attackPending();
        }
    }

    private static void attackPending() {
        Minecraft mc = Minecraft.getInstance();
        pending = false;
        if (!PacketUtils.noAttackPlaceOrDig() || target == null || mc.level.getEntity(target.getId()) == null) {
            return;
        }
        if (PlayerUtils.isBlocking() || Overlay.screenOpen()) {
            return;
        }
        PlayerUtils.attack(target, silentSwing.enabled);
    }

    @Override
    public void onUpdate() {
        Minecraft mc = Minecraft.getInstance();
        if (++ticks >= 1200) {
            ticks = 0;
            if (!this.fireballs.isEmpty()) {
                this.fireballs.removeIf(e -> mc.level.getEntity(e.getId()) == null);
            }
        }
        if (Overlay.screenOpen() || disableWhileFlying.enabled && mc.player.getAbilities().flying || disableWhileScaffold.enabled && ScaffoldModule.active) {
            pending = false;
            target = null;
            return;
        }
        target = this.find();
        if (target != null && mc.player.tickCount % 2 == 0) {
            pending = true;
        }
    }

    @Override
    public void onDisable() {
        pending = false;
        ticks = 0;
        this.fireballs.clear();
        target = null;
    }

    private Fireball find() {
        Minecraft mc = Minecraft.getInstance();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LargeFireball)) continue;
            if (!this.fireballs.contains(e)) continue;
            if (mc.player.distanceToSqr(e) > this.rangeSq) continue;
            float f = (float) fov.getInput();
            if (f != 360.0f && !PlayerUtils.inFov(f, e)) continue;
            return (Fireball) e;
        }
        return null;
    }

    @Override
    public void guiUpdate() {
        if (this.lastRange != range.getInput()) {
            this.lastRange = range.getInput();
            this.rangeSq = this.lastRange * this.lastRange;
        }
    }

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.entity == mc.player) {
            this.fireballs.clear();
        } else if (Hypixel.state != Hypixel.State.LOBBY && e.entity instanceof LargeFireball && mc.player.distanceToSqr(e.entity) > 20.0) {
            this.fireballs.add(e.entity);
        }
    }

    @Override
    public float[] getRotations(float lastYaw, float lastPitch) {
        Minecraft mc = Minecraft.getInstance();
        if (target != null) {
            ItemStack s = mc.player.getMainHandItem();
            if (s != null) {
                if (!rotateWithBlocks.enabled && s.getItem() instanceof BlockItem) {
                    return null;
                }
                if (!rotateWithProjectiles.enabled && (xyz.daikirai.compat.LegacyItems.isSnowball(s.getItem()) || xyz.daikirai.compat.LegacyItems.isEgg(s.getItem())
                        || xyz.daikirai.compat.LegacyItems.isEnderPearl(s.getItem()) || xyz.daikirai.compat.LegacyItems.isFireball(s.getItem()) || xyz.daikirai.compat.LegacyItems.isBow(s.getItem()))) {
                    return null;
                }
            }
            return RotationUtils.toEntityFixed(target, lastYaw, lastPitch);
        }
        return null;
    }
}
