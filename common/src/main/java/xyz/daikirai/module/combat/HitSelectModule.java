package xyz.daikirai.module.combat;

import xyz.daikirai.compat.LegacyInteractAction;

import xyz.daikirai.compat.LegacyPotions;

import net.minecraft.network.protocol.Packet;

import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.client.Chat;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import xyz.daikirai.compat.Potion;
import xyz.daikirai.compat.MovingObjectPosition;
import xyz.daikirai.compat.MouseEvent;
import xyz.daikirai.compat.EntityJoinWorldEvent;
import xyz.daikirai.compat.SubscribeEvent;

import java.util.HashMap;

public class HitSelectModule extends Module {
    public static HitSelectModule instance;
    public static SliderSetting pause, onlyInCombo;
    public static ButtonSetting disableOnLowHealth, fakeSwing, forceFirstHit, onlyCriticalHits, onlyWhileJumping, resetComboOnSwap,
            resetOnDamage, manual, autoClicker, killAura;
    private static int combo;
    private static int lastTarget;
    private static int hurtLimit;
    private static long lastAttack, damagedAt;
    private static final HashMap<Integer, Long> firstHits = new HashMap<>();

    public HitSelectModule(int key) {
        super("Hit Select", Category.combat, key);
        instance = this;
    }

    public void link() {
        pause = (SliderSetting) ModuleManager.setting(this, "Pause");
        onlyInCombo = (SliderSetting) ModuleManager.setting(this, "Only in combo");
        disableOnLowHealth = (ButtonSetting) ModuleManager.setting(this, "Disable on low health");
        fakeSwing = (ButtonSetting) ModuleManager.setting(this, "Fake swing");
        forceFirstHit = (ButtonSetting) ModuleManager.setting(this, "Force first hit");
        onlyCriticalHits = (ButtonSetting) ModuleManager.setting(this, "Only critical hits");
        onlyWhileJumping = (ButtonSetting) ModuleManager.setting(this, "Only while jumping");
        resetComboOnSwap = (ButtonSetting) ModuleManager.setting(this, "Reset combo on swap");
        resetOnDamage = (ButtonSetting) ModuleManager.setting(this, "Reset on damage");
        manual = (ButtonSetting) ModuleManager.setting(this, "Manual");
        autoClicker = (ButtonSetting) ModuleManager.setting(this, "AutoClicker");
        killAura = (ButtonSetting) ModuleManager.setting(this, "KillAura");
    }

    public static boolean on() {
        return instance != null && instance.isEnabled();
    }

    @Override
    public boolean onSendPacket(net.minecraft.network.protocol.Packet<?> packet) {
        if (packet instanceof net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket) {
            onHeldItemChange();
        } else if (packet instanceof ServerboundInteractPacket) {
            onUseEntity((ServerboundInteractPacket) packet);
        }
        return true;
    }

    public static void onUseEntity(ServerboundInteractPacket p) {
        Entity e;
        if (!onlyInCombo.isAtMin() && xyz.daikirai.compat.LegacyPackets.interactAction(p) == LegacyInteractAction.ATTACK && (e = xyz.daikirai.compat.LegacyPackets.interactedEntity(p, Minecraft.getInstance().level)) != null) {
            lastTarget = xyz.daikirai.compat.LegacyPackets.id(e);
            lastAttack = System.currentTimeMillis();
        }
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.button != 0 || !e.buttonstate) {
            return;
        }
        if (!autoClicker.enabled && AutoClickerModule.clicking()) {
            return;
        }
        if (!manual.enabled) {
            return;
        }
        if (!Chat.inWorld() || xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult) == null || xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).typeOfHit != MovingObjectPosition.MovingObjectType.ENTITY) {
            return;
        }
        if (hold(xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).entityHit)) {
            e.setCanceled(true);
        }
    }

    public static boolean holdForKillAura(Entity e) {
        return killAura.enabled && hold(e);
    }

    @Override
    public boolean onReceivePacket(net.minecraft.network.protocol.Packet packet, net.minecraft.network.PacketListener handler) {
        if (!(packet instanceof ClientboundEntityEventPacket)) {
            return true;
        }
        ClientboundEntityEventPacket p = (ClientboundEntityEventPacket) packet;
        Entity e;
        if (!onlyInCombo.isAtMin() && p.getEventId() == 2 && Math.abs(System.currentTimeMillis() - lastAttack) < 750L
                && (e = p.getEntity(Minecraft.getInstance().level)) != null && xyz.daikirai.compat.LegacyPackets.id(e) == lastTarget) {
            ++combo;
        }
        return true;
    }

    public static boolean hold(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (!(on() && entity instanceof LivingEntity)) {
            return false;
        }
        if (disableOnLowHealth.enabled && !mc.player.getAbilities().instabuild && mc.player.getHealth() <= 4.0f) {
            return false;
        }
        if (!onlyInCombo.isAtMin() && combo < (int) onlyInCombo.getInput()) {
            return false;
        }
        if (onlyWhileJumping.enabled && !mc.options.keyJump.isDown()) {
            return false;
        }
        if (damagedAt != 0L && Math.abs(System.currentTimeMillis() - damagedAt) < 170L) {
            return false;
        }
        boolean hold = shouldHold((LivingEntity) entity);
        if (hold && forceFirstHit.enabled) {
            long now = System.currentTimeMillis();
            Long t = firstHits.get(xyz.daikirai.compat.LegacyPackets.id(entity));
            if (t == null || now - t > 10000L) {
                hold = false;
            }
            firstHits.put(xyz.daikirai.compat.LegacyPackets.id(entity), now);
        }
        if (hold && fakeSwing.enabled) {
            PlayerUtils.restartSwing();
        }
        return hold;
    }

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent e) {
        if (e.entity == Minecraft.getInstance().player) {
            combo = 0;
            firstHits.clear();
        }
    }

    @Override
    public void onUpdate() {
        if (combo > 0 && Math.abs(System.currentTimeMillis() - lastAttack) > 1250L) {
            combo = 0;
        }
    }

    private static void onHeldItemChange() {
        if (resetComboOnSwap.enabled) {
            combo = 0;
        }
    }

    private static boolean shouldHold(LivingEntity e) {
        Minecraft mc = Minecraft.getInstance();
        if (!pause.isAtMin() && e.hurtTime > hurtLimit) {
            return true;
        }
        return !(!onlyCriticalHits.enabled || xyz.daikirai.compat.LegacyPackets.onGround(mc.player) || mc.player.fallDistance != 0.0f || mc.player.isInWater()
                || mc.player.getVehicle() != null || xyz.daikirai.compat.LegacyPotions.has(mc.player, Potion.blindness) || mc.player.onClimbable());
    }

    @Override
    public void onDisable() {
        combo = 0;
        damagedAt = 0L;
        firstHits.clear();
    }

    @Override
    public void onKnockback(net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket packet, long now) {
        combo = 0;
        if (resetOnDamage.enabled) {
            if (KillAuraModule.target != null) {
                KillAuraModule.forceAttacks(2);
            } else {
                damagedAt = now;
            }
        }
    }

    @Override
    public void guiUpdate() {
        hurtLimit = 10 - (int) pause.getInput() / 50;
    }
}
