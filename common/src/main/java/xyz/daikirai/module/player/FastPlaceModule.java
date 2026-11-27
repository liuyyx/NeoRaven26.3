package xyz.daikirai.module.player;

import xyz.daikirai.compat.LegacyPackets;
import xyz.daikirai.compat.LegacyText;

import net.minecraft.core.Direction;

import net.minecraft.network.protocol.Packet;

import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.util.RenderUtils;
import net.minecraft.client.Minecraft;
import xyz.daikirai.compat.gl.LegacyGL;
import xyz.daikirai.compat.Blocks;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import xyz.daikirai.compat.ReflectionHelper;
import xyz.daikirai.compat.lwjgl.Mouse;

import java.lang.reflect.Field;

public class FastPlaceModule extends Module {
    public static FastPlaceModule instance;
    public static SliderSetting delay, minimumHoldTime;
    public static ButtonSetting allowLadders, autoSwapBlocks, blocksOnly, pitchCheck, showBlockCount;
    private static Field rightClickDelay;
    private static boolean active;
    private static long fadeInStart, fadeOutStart;
    private static long holdStart;
    private static String countText;
    private static int lastSlot = -1;
    private static boolean lastHeldBlocks;

    public FastPlaceModule(int key) {
        super("FastPlace", Category.player, key);
        instance = this;
        try {
            rightClickDelay = ReflectionHelper.findField(Minecraft.class, "rightClickDelayTimer", "field_71467_ac");
        } catch (Exception ignored) {
        }
    }

    public void link() {
        delay = (SliderSetting) ModuleManager.setting(this, "Delay");
        minimumHoldTime = (SliderSetting) ModuleManager.setting(this, "Minimum hold time");
        allowLadders = (ButtonSetting) ModuleManager.setting(this, "Allow ladders");
        autoSwapBlocks = (ButtonSetting) ModuleManager.setting(this, "Auto swap blocks");
        blocksOnly = (ButtonSetting) ModuleManager.setting(this, "Blocks only");
        pitchCheck = (ButtonSetting) ModuleManager.setting(this, "Pitch check");
        showBlockCount = (ButtonSetting) ModuleManager.setting(this, "Show block count");
    }

    public static String countText() {
        return countText;
    }

    public static Field rightClickDelayField() {
        return rightClickDelay;
    }

    @Override
    public boolean onSendPacket(net.minecraft.network.protocol.Packet<?> packet) {
        if (!(packet instanceof ServerboundUseItemOnPacket)) {
            return true;
        }
        ServerboundUseItemOnPacket p = (ServerboundUseItemOnPacket) packet;
        return xyz.daikirai.compat.LegacyPackets.directionValue(p) != 255 || !(xyz.daikirai.compat.LegacyPackets.item(p) != null && xyz.daikirai.compat.LegacyPackets.item(p).getItem() instanceof BlockItem) || !(Math.random() > 0.4);
    }

    private static void setActive(boolean b) {
        if (b) {
            if (!active) {
                active = true;
                fadeInStart = System.currentTimeMillis();
            }
        } else if (active) {
            active = false;
            fadeOutStart = System.currentTimeMillis();
        }
    }

    private static void updateCount() {
        Minecraft mc = Minecraft.getInstance();
        int n = autoSwapBlocks.enabled ? AutoSwapModule.countBlocks() : mc.player.getMainHandItem().getCount();
        String color = null;
        if (n <= 5) {
            color = "§c";
        } else if (n <= 15) {
            color = "§6";
        } else if (n <= 25) {
            color = "§e";
        }
        if (color == null) {
            countText = n + " blocks";
        } else {
            countText = color + n + "§f blocks";
        }
    }

    public static void renderCount() {
        if (showBlockCount == null || !showBlockCount.enabled || countText == null || ScaffoldModule.countText != null
                || SafeWalkModule.scaffoldActive) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        int alpha;
        if (active) {
            long l = now - fadeInStart;
            alpha = l < 125L ? (int) ((float) l / 125.0f * 240.0f) : 240;
        } else {
            long l = now - fadeOutStart;
            if (l < 125L) {
                alpha = (int) (240.0f - (float) l / 125.0f * 240.0f);
            } else {
                alpha = 0;
                countText = null;
            }
        }
        if (alpha > 0) {
            float x = (float) RenderUtils.scaledWidth / 2.0f + 11.0f;
            float y = (float) RenderUtils.scaledHeight / 2.0f - 3.0f;
            LegacyGL.enableBlend();
            LegacyGL.tryBlendFuncSeparate(770, 771, 1, 0);
            xyz.daikirai.compat.LegacyText.drawString(Minecraft.getInstance().font, countText, x, y, RenderUtils.withAlpha(-1, RenderUtils.clampAlpha(alpha)), true);
            LegacyGL.disableBlend();
        }
    }

    @Override
    public void onDisable() {
        setActive(false);
        lastHeldBlocks = false;
        holdStart = 0L;
    }

    @Override
    public void onUpdate() {
        Minecraft mc = Minecraft.getInstance();
        if (pitchCheck.enabled && mc.player.getXRot() < 65.0f) {
            setActive(false);
            return;
        }
        int slot = mc.player.getInventory().getSelectedSlot();
        boolean blocks = PlayerUtils.holdingScaffoldBlock();
        if (autoSwapBlocks.enabled && (!blocks || (double) mc.player.getMainHandItem().getCount() <= AutoSwapModule.switchAt.getInput())
                && lastHeldBlocks && slot == lastSlot) {
            AutoSwapModule.swap(xyz.daikirai.util.SwapSlot.FastPlace);
            blocks = PlayerUtils.holdingScaffoldBlock();
        }
        lastSlot = slot;
        lastHeldBlocks = blocks;
        if (blocks) {
            if (showBlockCount.enabled) {
                updateCount();
            }
        } else {
            ItemStack held = mc.player.getMainHandItem();
            boolean ladder = held != null && held.getItem() instanceof BlockItem && ((BlockItem) held.getItem()).getBlock() == Blocks.ladder;
            if (!(!blocksOnly.enabled || allowLadders.enabled && ladder)) {
                setActive(false);
                return;
            }
            countText = null;
        }
        if (minimumHoldTime.isNotDefault()) {
            long now = System.currentTimeMillis();
            if (!Mouse.isButtonDown(1)) {
                holdStart = 0L;
                setActive(false);
                return;
            }
            if (holdStart == 0L) {
                holdStart = now;
            }
            if ((double) (now - holdStart) < minimumHoldTime.getInput() - 10.0) {
                setActive(false);
                return;
            }
        }
        setActive(true);
        try {
            int d = (int) delay.getInput();
            if (d > 1) {
                if (rightClickDelay.getInt(mc) == 4) {
                    rightClickDelay.set(mc, d);
                }
            } else {
                rightClickDelay.set(mc, 1);
            }
        } catch (IllegalAccessException | IndexOutOfBoundsException ignored) {
        }
    }
}
