package xyz.daikirai.module.movement;

import xyz.daikirai.compat.LegacyKeys;

import xyz.daikirai.client.Overlay;
import xyz.daikirai.event.MotionEvent;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.player.InvManagerModule;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.util.PacketQueue;
import xyz.daikirai.util.PacketUtils;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.util.RotationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.Options;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import xyz.daikirai.compat.MathHelper;
import xyz.daikirai.compat.GuiOpenEvent;
import xyz.daikirai.compat.EntityJoinWorldEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.TickEvent;
import xyz.daikirai.compat.lwjgl.Keyboard;
import xyz.daikirai.compat.lwjgl.Mouse;
import xyz.daikirai.compat.Display;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class InvMoveModule extends Module {
    public static InvMoveModule instance;
    public static SliderSetting inventorySetting, chestSetting, motion;
    public static ButtonSetting modifyMotionAfterClick, slowMotionWhenNecessary, allowJumping, allowMovement, allowMidair, allowRotating,
            allowSpeedPotion, allowSprinting, onlyWithInventoryManager;

    public enum Inventory {
        Disabled, Vanilla, Legit, Legit_pa1Slowpa2, Pause, Blink, Close;

        public boolean isLegitMode() {
            return this == Legit || this == Legit_pa1Slowpa2;
        }
    }

    public enum Chest {
        Disabled, Vanilla, Pause, Blink
    }

    public enum State {
        IDLE, OPEN, ACTIVE, FINISH
    }

    public static Inventory inventory = Inventory.Vanilla;
    public static Chest chest = Chest.Vanilla;
    private static State state = State.IDLE;
    private static final LinkedHashMap<Integer, List<ServerboundContainerClickPacket>> queued = new LinkedHashMap<Integer, List<ServerboundContainerClickPacket>>();
    private static final Map<Integer, Boolean> emptyCursor = new HashMap<Integer, Boolean>();
    private static boolean closeQueued;
    private static int slowTicks;
    private static boolean clickedThisTick, clicked;
    private static boolean blinking;
    private static int releaseTicks;
    private static boolean sendClose;
    private static ServerboundContainerClosePacket ownClose;
    private static boolean closed;
    private static final float[] screenRotation = {0.0f, 100.0f};
    private static boolean mouseLook;
    private static List<KeyMapping> keys;

    public InvMoveModule(int key) {
        super("InvMove", Category.movement, key);
        instance = this;
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    private static List<KeyMapping> keys() {
        if (keys == null) {
            Minecraft mc = mc();
            keys = Arrays.asList(mc.options.keyUp, mc.options.keyDown, mc.options.keyRight, mc.options.keyLeft,
                    mc.options.keyJump, mc.options.keyShift);
        }
        return keys;
    }

    public void link() {
        inventorySetting = (SliderSetting) ModuleManager.setting(this, "Inventory");
        chestSetting = (SliderSetting) ModuleManager.setting(this, "Chest & others");
        motion = (SliderSetting) ModuleManager.setting(this, "Motion");
        modifyMotionAfterClick = (ButtonSetting) ModuleManager.setting(this, "Modify motion after click");
        slowMotionWhenNecessary = (ButtonSetting) ModuleManager.setting(this, "Slow motion when necessary");
        allowJumping = (ButtonSetting) ModuleManager.setting(this, "Allow jumping");
        allowMovement = (ButtonSetting) ModuleManager.setting(this, "Allow movement");
        allowMidair = (ButtonSetting) ModuleManager.setting(this, "Allow midair");
        allowRotating = (ButtonSetting) ModuleManager.setting(this, "Allow rotating");
        allowSpeedPotion = (ButtonSetting) ModuleManager.setting(this, "Allow speed potion");
        allowSprinting = (ButtonSetting) ModuleManager.setting(this, "Allow sprinting");
        onlyWithInventoryManager = (ButtonSetting) ModuleManager.setting(this, "Only with inventory manager");
    }

    @Override
    public void onPostPlayerInput() {
        if (inventory.isLegitMode() && (slowTicks > 0 || state == State.ACTIVE && waiting())) {
            PlayerUtils.setForward(0.0f);
            PlayerUtils.setStrafe(0.0f);
            PlayerUtils.setJump(false);
            PlayerUtils.setSneak(false);
        } else if (clickedThisTick && (inventory == Inventory.Pause && inInventory() || chest == Chest.Pause && inChest())) {
            PlayerUtils.setForward(0.0f);
            PlayerUtils.setStrafe(0.0f);
        }
    }

    private static boolean inCreative() {
        return mc().gui.screen() instanceof CreativeModeInventoryScreen;
    }

    @Override
    public void onPostMotion() {
        clickedThisTick = false;
        if (inventory.isLegitMode()) {
            if (state == State.FINISH) {
                state = queued.isEmpty() ? State.IDLE : State.OPEN;
            }
            if (slowTicks > 0) {
                --slowTicks;
            }
        }
    }

    public static boolean busy() {
        return inventory.isLegitMode() && (slowTicks > 0 || state == State.OPEN || state == State.ACTIVE && waiting());
    }

    @Override
    public boolean onSendPacket(Packet<?> packet) {
        if (packet instanceof ServerboundClientCommandPacket) {
            return onOpen((ServerboundClientCommandPacket) packet);
        }
        if (packet instanceof ServerboundContainerClosePacket) {
            return onClose((ServerboundContainerClosePacket) packet);
        }
        if (packet instanceof ServerboundContainerClickPacket) {
            return onClick((ServerboundContainerClickPacket) packet);
        }
        return true;
    }

    private static boolean onOpen(ServerboundClientCommandPacket p) {
        // 26.3 opens the inventory client-side; no C0D is sent any more.
        return true;
    }

    private static boolean onClick(ServerboundContainerClickPacket p) {
        Minecraft mc = mc();
        if (inventory.isLegitMode() && inInventory()) {
            boolean holding = mc.player.getInventory().getSelectedItem() != null;
            if (!holding) {
                int mode = p.containerInput().ordinal();
                if (mode == 3) {
                    return false;
                }
                if (mode == 0 && (int) p.buttonNum() == 1) {
                    int slot = p.slotNum();
                    if (slot >= 0 && slot < mc.player.inventoryMenu.slots.size() && mc.player.inventoryMenu.getSlot(slot).getItem() == null) {
                        return false;
                    }
                } else if (mode == 4 && p.slotNum() == -999) {
                    return false;
                }
            }
            int tick = mc.player.tickCount;
            queued.computeIfAbsent(tick, k -> new ArrayList<ServerboundContainerClickPacket>()).add(p);
            emptyCursor.put(tick, !holding);
            clicked = true;
            clickedThisTick = true;
            if (state == State.IDLE) {
                state = State.OPEN;
            }
            return false;
        }
        if (inventory == Inventory.Close && !inChestLike()) {
            sendClose = true;
            if (!blinking) {
                blinking = true;
                PacketQueue.open();
                releaseTicks = 3;
            }
        }
        clickedThisTick = true;
        clicked = true;
        return true;
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        Minecraft mc = mc();
        if (e.phase != TickEvent.Phase.END || !mouseLook) {
            return;
        }
        if (Display.isActive()) {
            int x = Mouse.getX();
            int y = Mouse.getY();
            int cx = mc.getWindow().getWidth() / 2;
            int cy = mc.getWindow().getHeight() / 2;
            int dx = x - cx;
            int dy = y - cy;
            double d = mc.options.sensitivity().get() * 0.6 + 0.2;
            double d2 = d * d * d * 1.2;
            mc.player.setYRot((float) ((double) mc.player.getYRot() + (double) dx * d2));
            mc.player.setXRot((float) ((double) mc.player.getXRot() - (double) dy * d2));
            
        }
    }

    @Override
    public String getInfo() {
        if (inventory != Inventory.Disabled) {
            if (inventory.isLegitMode()) {
                return "Legit";
            }
            return inventory.name();
        }
        if (chest != Chest.Disabled) {
            return chest.name();
        }
        return null;
    }

    public static boolean inInventory() {
        return mc().gui.screen() instanceof InventoryScreen;
    }

    private static void sendCloseNow() {
        PacketUtils.sendThroughLag(new ServerboundContainerClosePacket(0));
        if (inventory == Inventory.Legit_pa1Slowpa2) {
            slowTicks = 1;
        }
        closeQueued = false;
        state = State.FINISH;
    }

    private static boolean inChest() {
        return mc().gui.screen() instanceof ContainerScreen;
    }

    public static boolean inChestLike() {
        Minecraft mc = mc();
        return inChest() || mc.gui.screen() instanceof CraftingScreen || mc.gui.screen() instanceof FurnaceScreen || mc.gui.screen() instanceof BeaconScreen
                || mc.gui.screen() instanceof BrewingStandScreen || mc.gui.screen() instanceof DispenserScreen;
    }

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent e) {
        if (e.entity == mc().player) {
            this.onDisable();
        }
    }

    public static void arrowRotate() {
        Minecraft mc = mc();
        float yaw = 0.0f;
        float pitch = 0.0f;
        if (Keyboard.isKeyDown(205)) {
            yaw += 8.0f;
        }
        if (Keyboard.isKeyDown(203)) {
            yaw -= 8.0f;
        }
        if (Keyboard.isKeyDown(200)) {
            pitch -= 5.0f;
        }
        if (Keyboard.isKeyDown(208)) {
            pitch += 5.0f;
        }
        if (yaw != 0.0f) {
            yaw = (float) ((double) yaw + (Math.random() - 0.5));
            mc.player.setYRot(mc.player.getYRot() + (yaw));
        }
        if (pitch != 0.0f) {
            pitch = (float) ((double) pitch + (Math.random() - 0.5));
            mc.player.setXRot(MathHelper.clamp_float(mc.player.getXRot() + pitch, -90.0f, 90.0f));
        }
    }

    @Override
    public void onDisable() {
        if (blinking) {
            blinking = false;
            PacketQueue.close();
        }
        mouseLook = false;
        sendClose = false;
        closed = false;
        clickedThisTick = false;
        clicked = false;
        releaseTicks = 0;
        screenRotation[1] = 100.0f;
        ownClose = null;
        resetLegit();
    }

    private static boolean onClose(ServerboundContainerClosePacket p) {
        clicked = false;
        if (inventory.isLegitMode() && (inInventory() || state != State.IDLE || !queued.isEmpty())) {
            if (state != State.IDLE || !queued.isEmpty()) {
                closeQueued = true;
            }
            return false;
        }
        if (inventory == Inventory.Blink || chest == Chest.Blink) {
            if (blinking) {
                releaseTicks = 2;
            }
        } else if (inventory == Inventory.Close && inInventory() && p != ownClose) {
            return false;
        }
        return true;
    }

    private static void resetLegit() {
        state = State.IDLE;
        queued.clear();
        emptyCursor.clear();
        closeQueued = false;
    }

    @Override
    public void guiUpdate() {
        inventory = Inventory.values()[(int) inventorySetting.getInput()];
        chest = Chest.values()[(int) chestSetting.getInput()];
    }

    @Override
    public void onPreMotion(MotionEvent e) {
        Minecraft mc = mc();
        if (releaseTicks > 0 && --releaseTicks == 0) {
            blinking = false;
            PacketQueue.close();
        }
        if (inventory.isLegitMode()) {
            if (state == State.OPEN) {
                PacketUtils.sendThroughLag(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
                state = State.ACTIVE;
            } else if (state == State.ACTIVE) {
                if (!queued.isEmpty()) {
                    Map.Entry<Integer, List<ServerboundContainerClickPacket>> entry = queued.entrySet().iterator().next();
                    int tick = entry.getKey();
                    for (ServerboundContainerClickPacket p : entry.getValue()) {
                        PacketUtils.sendThroughLag(p);
                    }
                    boolean empty = Boolean.TRUE.equals(emptyCursor.remove(tick));
                    queued.remove(tick);
                    if (queued.isEmpty() && (empty || closeQueued)) {
                        sendCloseNow();
                    }
                } else if (closeQueued) {
                    sendCloseNow();
                }
            }
        } else if (state != State.IDLE || !queued.isEmpty() || closeQueued) {
            resetLegit();
        }
        if (closed) {
            closed = false;
            screenRotation[1] = 100.0f;
        }
        if (sendClose) {
            sendClose = false;
            ownClose = new ServerboundContainerClosePacket(0);
            PacketUtils.send(ownClose);
            e.yaw = RotationManager.lastYaw;
            e.pitch = RotationManager.lastPitch;
        }
        mouseLook = false;
        if (mc.gui.screen() == null || mc.gui.screen() instanceof ChatScreen || Overlay.ownScreen()) {
            return;
        }
        if (!allowMidair.isToggled() && PlayerUtils.groundTicks <= 2L) {
            return;
        }
        if (!allowSpeedPotion.isToggled() && PlayerUtils.speedLevel() > 0) {
            return;
        }
        if (onlyWithInventoryManager.isToggled() && (ModuleManager.enabled("InvManager") == null || InvManagerModule.pausedInLobby())) {
            return;
        }
        boolean container = true;
        if (inInventory()) {
            if (inventory == Inventory.Disabled) {
                return;
            }
            if (onlyWithInventoryManager.isToggled() && !InvManagerModule.autoArmor.isNotDefault() && !InvManagerModule.autoSort.isNotDefault()
                    && !InvManagerModule.inventoryCleaner.isNotDefault()) {
                return;
            }
        } else if (inChestLike()) {
            if (chest == Chest.Disabled) {
                return;
            }
            if (onlyWithInventoryManager.isToggled() && !InvManagerModule.chestStealer.isNotDefault()) {
                return;
            }
            if (chest == Chest.Blink && !blinking) {
                blinking = true;
                PacketQueue.open();
            }
        } else {
            if (inCreative()) {
                return;
            }
            container = false;
        }
        if (container) {
            if (screenRotation[1] == 100.0f) {
                screenRotation[0] = mc.player.getYRot();
                screenRotation[1] = mc.player.getXRot();
            }
            if (motion.isNotDefault() && (!modifyMotionAfterClick.isToggled() || clicked) && PlayerUtils.isMoving()) {
                double d = motion.getInput();
                if (slowMotionWhenNecessary.isToggled()) {
                    if (!xyz.daikirai.compat.LegacyPackets.onGround(mc.player)) {
                        d -= 0.2;
                        if (!allowSprinting.isToggled()) {
                            d -= 0.05;
                        }
                    }
                    d -= PlayerUtils.perSpeedLevel(0.25);
                    d = Math.max(0.0, d);
                }
                PlayerUtils.multiplyMotion(d);
            }
        }
        if (allowMovement.isToggled()) {
            setKeys(false, false, container);
        }
        if (allowRotating.isToggled()) {
            arrowRotate();
            if (ModuleManager.enabled("InvManager") != null && inChest() && InvManagerModule.chestStealer.isNotDefault() && InvManagerModule.closeChest.isToggled()
                    && (InvManagerModule.stealFromCustomChests.isToggled() || xyz.daikirai.compat.LegacyInventory.containerName(((ChestMenu) mc.player.containerMenu).getContainer()).contains("Chest"))) {
                mouseLook = true;
            }
        }
    }

    public static void setKeys(boolean release, boolean all, boolean container) {
        for (KeyMapping k : keys()) {
            if (!all && container) {
                if (k == mc().options.keyShift) continue;
                if (k == mc().options.keyJump && !allowJumping.isToggled()) continue;
            }
            xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(k), !release && k.isDown());
        }
    }

    private static boolean waiting() {
        if (inventory == Inventory.Legit_pa1Slowpa2) {
            return true;
        }
        if (closeQueued) {
            return queued.size() > 1;
        }
        if (queued.size() != 1) {
            return true;
        }
        Map.Entry<Integer, List<ServerboundContainerClickPacket>> entry = queued.entrySet().iterator().next();
        return !Boolean.TRUE.equals(emptyCursor.get(entry.getKey()));
    }

    @Override
    public float[] getRotations(float yaw, float pitch) {
        if (screenRotation[1] != 100.0f) {
            return screenRotation;
        }
        return null;
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent e) {
        if (e.gui == null && (inInventory() || inChestLike() || inCreative())) {
            closed = true;
            setKeys(false, true, false);
        }
    }
}
