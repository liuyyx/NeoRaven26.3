package xyz.daikirai.module.network;

import xyz.daikirai.compat.LegacyInteractAction;

import xyz.daikirai.compat.LegacyPackets;

import net.minecraft.core.Direction;

import xyz.daikirai.util.PacketQueue;
import xyz.daikirai.client.Chat;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.SettingsModule;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.util.Render3D;
import xyz.daikirai.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.SubscribeEvent;

public class BlinkModule extends Module {
    public static BlinkModule instance;
    public static SliderSetting autoDisable;
    public static ButtonSetting cancelKnockback, disableOnAttack, disableOnInventory, disableOnMine, disableOnPlace, showBlinkTicks,
            showInitialPosition;
    public static boolean blinking;
    private static int ticks;
    public static String text;
    private static long stoppedAt;
    public static RemotePlayer ghost;

    public BlinkModule(int key) {
        super("Blink", Category.network, key);
        instance = this;
    }

    public void link() {
        autoDisable = (SliderSetting) ModuleManager.setting(this, "Auto-disable");
        cancelKnockback = (ButtonSetting) ModuleManager.setting(this, "Cancel knockback");
        disableOnAttack = (ButtonSetting) ModuleManager.setting(this, "Disable on attack");
        disableOnInventory = (ButtonSetting) ModuleManager.setting(this, "Disable on inventory");
        disableOnMine = (ButtonSetting) ModuleManager.setting(this, "Disable on mine");
        disableOnPlace = (ButtonSetting) ModuleManager.setting(this, "Disable on place");
        showBlinkTicks = (ButtonSetting) ModuleManager.setting(this, "Show blink ticks");
        showInitialPosition = (ButtonSetting) ModuleManager.setting(this, "Show initial position");
    }

    @Override
    public void onPacketHeld(Packet<?> p) {
        if (p instanceof ServerboundInteractPacket) {
            if (disableOnAttack.enabled && xyz.daikirai.compat.LegacyPackets.interactAction(p) == LegacyInteractAction.ATTACK) {
                instance.disable();
            }
        } else if (p instanceof ServerboundContainerClickPacket) {
            if (disableOnInventory.enabled) {
                instance.disable();
            }
        } else if (p instanceof ServerboundPlayerActionPacket) {
            ServerboundPlayerActionPacket d;
            if (disableOnMine.enabled && ((d = (ServerboundPlayerActionPacket) p).getAction() == ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK
                    || d.getAction() == ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK)) {
                instance.disable();
            }
        } else if (p instanceof ServerboundUseItemOnPacket && disableOnPlace.enabled) {
            ServerboundUseItemOnPacket c = (ServerboundUseItemOnPacket) p;
            if (xyz.daikirai.compat.LegacyPackets.item(c) != null && xyz.daikirai.compat.LegacyPackets.item(c).getItem() instanceof BlockItem && xyz.daikirai.compat.LegacyPackets.directionValue(c) != 255) {
                instance.disable();
            }
        }
    }

    @Override
    public void onEnable() {
        Minecraft mc = Minecraft.getInstance();
        setBlinking(true);
        if (showInitialPosition.enabled) {
            ghost = new RemotePlayer(mc.level, xyz.daikirai.compat.LegacyPlayer.profile(mc.player));
            ghost.setId(-170);
            ghost.copyPosition(mc.player);
        }
    }

    @Override
    public void onPacketQueueTick() {
        boolean timed = hasAutoDisable();
        int duration = timed ? autoDisableTicks() : 0;
        if (timed && ticks >= duration) {
            text = "0";
            instance.disable();
            return;
        }
        ++ticks;
        text = String.valueOf(timed ? Math.max(0, duration - ticks + 1) : ticks);
    }

    @Override
    public boolean isBlinking() {
        return blinking;
    }

    @Override
    public String getInfo() {
        return String.valueOf(ticks);
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (ghost == null || !Chat.inWorld()) {
            return;
        }
        if (SettingsModule.hideFirstPersonSelfEsp.enabled && xyz.daikirai.compat.LegacyCamera.thirdPersonView(mc.options) == 0) {
            return;
        }
        Render3D.entityBox(ghost, 2, Theme.defaultTheme.getRGB(0.0), e.partialTicks);
    }

    @Override
    public void onDisable() {
        setBlinking(false);
        ghost = null;
    }

    @Override
    public boolean canBeEnabled() {
        if (blinking) {
            return false;
        }
        if (Minecraft.getInstance().isLocalServer()) {
            Chat.moduleMessage(this, "&cCan't enable in singleplayer.");
            return false;
        }
        return true;
    }

    public static void setBlinking(boolean b) {
        if (b) {
            if (!blinking) {
                blinking = true;
                ticks = 0;
                text = "0";
                PacketQueue.open();
            }
        } else if (blinking) {
            blinking = false;
            stoppedAt = System.currentTimeMillis();
            PacketQueue.close();
        }
    }

    /** Current Blink tick count used by the Dynamic Island HUD. */
    public static int displayTicks() {
        return Math.max(0, ticks);
    }

    /** Whether Blink is running with a finite auto-disable timer. */
    public static boolean hasAutoDisable() {
        return autoDisable != null && autoDisable.isNotDefault();
    }

    /** Elapsed portion of the auto-disable timer, used for the island's progress indicator. */
    public static float autoDisableProgress() {
        if (!hasAutoDisable()) {
            return 0.0F;
        }
        int total = autoDisableTicks();
        return total <= 0 ? 0.0F : Math.min(1.0F, ticks / (float) total);
    }

    private static int autoDisableTicks() {
        return Math.max(1, (int) (autoDisable.getInput() * 20.0F));
    }

    public static void updateDisplayState() {
        if (!blinking && System.currentTimeMillis() - stoppedAt >= 125L) {
            text = null;
        }
    }

    public static boolean displayEnabled() {
        return showBlinkTicks != null && showBlinkTicks.enabled;
    }
}
