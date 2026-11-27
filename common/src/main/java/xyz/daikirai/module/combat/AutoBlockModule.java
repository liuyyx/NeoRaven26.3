package xyz.daikirai.module.combat;

import xyz.daikirai.compat.LegacyInteractAction;

import xyz.daikirai.compat.LegacyPackets;

import net.minecraft.core.Direction;

import xyz.daikirai.client.BotCheck;
import xyz.daikirai.client.Chat;
import xyz.daikirai.client.Hypixel;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.util.ItemUtils;
import xyz.daikirai.util.KeyUtils;
import xyz.daikirai.util.MathUtils;
import xyz.daikirai.util.PacketQueue;
import xyz.daikirai.util.PlayerUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import xyz.daikirai.compat.MouseEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.TickEvent;
import xyz.daikirai.compat.lwjgl.Mouse;

public class AutoBlockModule extends Module {
    public static SliderSetting maxHurtTime, maxHoldDuration, randomHoldDuration, cooldown, range, lagChance, lagDuration;
    public static ButtonSetting disableBlockOutOfRange, disableWhileChasing, forceBlockAnimation, ignoreMobs, ignoreTeammates,
            onlyWhileLeftClicking, onlyWhileRightClicking, onlyWhileTargeting, flushOnAttack, flushOnInteractItem;

    public static boolean fakeBlocking;
    private static int holdTicks, cooldownTicks;
    private static boolean hadSword;
    private static boolean lagging;
    private static long lagUntil;
    private static boolean startLag, flush;
    private static int lagAccumulator;
    private static double rangeValue, rangeSq;

    public AutoBlockModule(int key) {
        super("AutoBlock", Category.combat, key);
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    public void link() {
        maxHurtTime = (SliderSetting) ModuleManager.setting(this, "Max hurt time");
        maxHoldDuration = (SliderSetting) ModuleManager.setting(this, "Max hold duration");
        randomHoldDuration = (SliderSetting) ModuleManager.setting(this, "Random hold duration");
        cooldown = (SliderSetting) ModuleManager.setting(this, "Cooldown");
        range = (SliderSetting) ModuleManager.setting(this, "Range");
        disableBlockOutOfRange = (ButtonSetting) ModuleManager.setting(this, "Disable block out of range");
        disableWhileChasing = (ButtonSetting) ModuleManager.setting(this, "Disable while chasing");
        forceBlockAnimation = (ButtonSetting) ModuleManager.setting(this, "Force block animation");
        ignoreMobs = (ButtonSetting) ModuleManager.setting(this, "Ignore mobs");
        ignoreTeammates = (ButtonSetting) ModuleManager.setting(this, "Ignore teammates");
        onlyWhileLeftClicking = (ButtonSetting) ModuleManager.setting(this, "Only while left clicking");
        onlyWhileRightClicking = (ButtonSetting) ModuleManager.setting(this, "Only while right clicking");
        onlyWhileTargeting = (ButtonSetting) ModuleManager.setting(this, "Only while targeting");
        lagChance = (SliderSetting) ModuleManager.setting(this, "Lag chance");
        lagDuration = (SliderSetting) ModuleManager.setting(this, "Lag duration");
        flushOnAttack = (ButtonSetting) ModuleManager.setting(this, "Flush on attack");
        flushOnInteractItem = (ButtonSetting) ModuleManager.setting(this, "Flush on interact item");
    }

    @Override
    public boolean isFakeBlocking() {
        return fakeBlocking;
    }

    @Override
    public boolean onSendPacket(Packet<?> packet) {
        if (lagging) {
            if (packet instanceof ServerboundInteractPacket) {
                if (flushOnAttack.isToggled() && LegacyPackets.interactAction(packet) == LegacyInteractAction.ATTACK) {
                    flush = true;
                }
            } else if (packet instanceof ServerboundUseItemOnPacket && flushOnInteractItem.isToggled()
                    && !ItemUtils.isSword(xyz.daikirai.compat.LegacyPackets.item(packet))) {
                flush = true;
            }
        } else if (packet instanceof ServerboundUseItemOnPacket) {
            ServerboundUseItemOnPacket p = (ServerboundUseItemOnPacket) packet;
            if (xyz.daikirai.compat.LegacyPackets.directionValue(p) == 255 && ItemUtils.isSword(xyz.daikirai.compat.LegacyPackets.item(p)) && rollLag()) {
                startLag = true;
            }
        }
        return true;
    }

    private static boolean hurtTimeOk() {
        int n = (int) Math.ceil((double) (int) maxHurtTime.getInput() / 50.0);
        return mc().player.hurtTime <= n;
    }

    @Override
    public void guiUpdate() {
        rangeValue = range.getInput();
        double d = rangeValue + 1.2;
        rangeSq = d * d;
    }

    @Override
    public void onPostMotion() {
        Minecraft mc = mc();
        if (flush) {
            flush = false;
            if (lagging) {
                stopLag();
            }
        }
        if (startLag) {
            startLag = false;
            if (!lagging) {
                lagging = true;
                PacketQueue.open();
            }
            lagUntil = System.currentTimeMillis() + (long) (int) lagDuration.getInput();
        }
        boolean right = Mouse.isButtonDown(1);
        boolean sword = PlayerUtils.holdingSword();
        boolean manual = right && !onlyWhileRightClicking.isToggled();
        boolean keepHeld = right && (!onlyWhileRightClicking.isToggled() || !sword);
        boolean block;
        if (!forceBlockAnimation.isToggled()) {
            block = canBlock() && hurtTimeOk() && conditions();
            fakeBlocking = false;
        } else {
            fakeBlocking = canBlock() && conditions();
            block = fakeBlocking && hurtTimeOk();
        }
        if (cooldownTicks > 0) {
            --cooldownTicks;
        }
        if (holdTicks > 0) {
            --holdTicks;
            if (!block || holdTicks == 0) {
                holdTicks = 0;
                if (!keepHeld) {
                    release();
                }
            }
        } else if (block && !manual && cooldownTicks == 0) {
            int n = (int) Math.ceil((double) (int) maxHoldDuration.getInput() / 50.0);
            int n2 = 0;
            if (!randomHoldDuration.isAtMin()) {
                n2 = (int) Math.ceil((double) (int) randomHoldDuration.getInput() / 50.0);
                n2 = Math.min(MathUtils.RANDOM.nextInt(n2 + 1), MathUtils.RANDOM.nextInt(n2 + 1));
            }
            holdTicks = n + n2;
            KeyUtils.press(mc.options.keyUse);
        }
        if (onlyWhileRightClicking.isToggled() && right && !sword && hadSword) {
            KeyUtils.press(mc.options.keyUse);
        }
        hadSword = sword;
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        if (!lagging || e.phase == TickEvent.Phase.START) {
            return;
        }
        if (System.currentTimeMillis() >= lagUntil) {
            stopLag();
        }
    }

    @Override
    public void onDisable() {
        hadSword = false;
        flush = false;
        startLag = false;
        fakeBlocking = false;
        if (lagging) {
            stopLag();
        }
        if (holdTicks > 0) {
            holdTicks = 0;
            KeyUtils.release(mc().options.keyUse);
        }
        cooldownTicks = 0;
    }

    private static boolean conditions() {
        if (onlyWhileTargeting.isToggled() && !PlayerUtils.targetMatches(ignoreMobs.isToggled() ? 0 : 1)) {
            return false;
        }
        if (onlyWhileLeftClicking.isToggled() && !PlayerUtils.isClicking()) {
            return false;
        }
        if (onlyWhileRightClicking.isToggled() && !Mouse.isButtonDown(1)) {
            return false;
        }
        return enemyInRange();
    }

    @Override
    public void onKnockback(ClientboundSetEntityMotionPacket packet, long sinceLast) {
        if (holdTicks > 0) {
            holdTicks = 0;
            release();
        }
    }

    private static boolean canBlock() {
        return mc().gui.screen() == null && (KillAuraModule.target == null || !KillAuraModule.autoBlock.packet) && PlayerUtils.holdingSword();
    }

    private static boolean enemyInRange() {
        Minecraft mc = mc();
        if (range.getInput() == range.getMax()) {
            return true;
        }
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity)) continue;
            LivingEntity e = (LivingEntity) entity;
            if (e == mc.player || e.deathTime != 0) continue;
            if (xyz.daikirai.module.world.AntiBotModule.ignored(e)) continue;
            if (mc.player.distanceToSqr(e) > rangeSq) continue;
            if (e instanceof Player) {
                if (PlayerUtils.isFriend((Player) e)) continue;
                if (BotCheck.isBot(e)) continue;
            } else if (ignoreMobs.isToggled() || !xyz.daikirai.module.render.DamageTagsModule.isMob(e)) continue;
            if (disableWhileChasing.isToggled() && PlayerUtils.awayFromPlayer(e)) continue;
            if (!PlayerUtils.rayHits(e, rangeValue)) continue;
            if (ignoreTeammates.isToggled() && Hypixel.sameTeam(e)) continue;
            return true;
        }
        return false;
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (e.button != 1 || !e.buttonstate || !Chat.inWorld()) {
            return;
        }
        if (disableBlockOutOfRange.isToggled() && canBlock() && !PlayerUtils.lookingAtInteractable() && !PlayerUtils.lookingAtBot()) {
            e.setCanceled(true);
        }
    }

    private static void stopLag() {
        flush = false;
        lagging = false;
        PacketQueue.close();
    }

    private static void release() {
        KeyUtils.release(mc().options.keyUse);
        if (!cooldown.isAtMin()) {
            cooldownTicks = (int) Math.ceil((double) (int) cooldown.getInput() / 50.0);
        }
    }

    private static boolean rollLag() {
        if (lagChance.isAtMin() || mc().isLocalServer()) {
            return false;
        }
        if ((lagAccumulator += (int) lagChance.getInput()) >= 100) {
            lagAccumulator -= 100;
            return true;
        }
        return false;
    }
}
