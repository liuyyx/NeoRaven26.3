package xyz.daikirai.module.combat;

import xyz.daikirai.compat.LegacyInput;

import xyz.daikirai.event.MotionEvent;
import xyz.daikirai.mixin.IEntityPlayerSP;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.util.PacketUtils;
import xyz.daikirai.util.PlayerUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.handshake.ClientIntentionPacket;
import net.minecraft.network.protocol.login.ServerboundHelloPacket;
import net.minecraft.network.protocol.login.ServerboundKeyPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.status.ServerboundStatusRequestPacket;
import net.minecraft.network.protocol.ping.ServerboundPingRequestPacket;
import xyz.daikirai.compat.EntityJoinWorldEvent;
import xyz.daikirai.compat.SubscribeEvent;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Port of Moonlight's {@code AutoGapple} (OldGrimModule/Gapple) for this client.
 *
 * <p>The module eats a golden apple out of the hotbar without holding right click: while it lags,
 * every outgoing packet except a small whitelist is queued, so the server sees the player frozen
 * and then receives the held movement packets, a slot change to the apple and the use-item packet
 * in one burst. The queue is flushed either when the configured number of held {@code C03}s is
 * reached ({@link #PACKET_TARGET}) or on the "use count" schedule.</p>
 *
 * <p>The original drew its own bar in the middle of the screen; that bar is intentionally not
 * ported. Progress is exposed through {@link #progress()} / {@link #moving()} and the Dynamic
 * Island renders it with a Material 3 wavy progress indicator instead.</p>
 */
public class AutoGappleModule extends Module {
    /** {@code Mode}: the health-gated Moonlight behaviour. */
    public static final int MODE_MOONLIGHT = 0;
    /** {@code Mode}: SilenceFix's manual "eat whenever the module is on" behaviour. */
    public static final int MODE_SILENCE = 1;

    /** {@code After eat}: put the previous slot back. */
    public static final int AFTER_EAT_RESTORE = 0;
    /** {@code After eat}: always switch to {@code After eat: slot} after an apple. */
    public static final int AFTER_EAT_FIXED = 1;

    /** Bounds and default of "Hold packets": the withheld C03 count the island gauge runs to. */
    public static final int MIN_PACKETS = 3;
    public static final int MAX_PACKETS = 40;
    public static final int DEFAULT_PACKETS = 32;
    /** Non-motion packets are released this often so keepalives/transactions never stall. */
    private static final int KEEPALIVE_TICKS = 5;
    /** "Smart mode" waits at most this many ticks for our hit to land before using anyway. */
    private static final int SMART_WAIT_LIMIT = 10;
    /**
     * Ticks the use packet must stay untouched after an eat: the server finishes the apple after
     * the 32-tick use duration, and a second {@code C08} before that resets {@code itemInUseCount},
     * so the apple would never actually be consumed.
     */
    private static final int EAT_COOLDOWN = 34;

    public static AutoGappleModule instance;

    private static SliderSetting mode, delay, health, holdPackets, afterEat, afterEatSlot;
    private static ButtonSetting smartMode, stopMove, alwaysAttack, autoClose, lagInAir, invalidC03;

    /** 0..1 fraction of held movement packets, read by the island gauge. */
    private static float progress;
    /** Number of held movement packets (the gauge's counter). */
    private static int heldMoves;
    /** True while the module is holding packets for an apple. */
    private static boolean eating;
    /** Preview seam: pins the gauge state and keeps the tick logic out of the way. */
    private static boolean previewing;

    private final Deque<Packet<?>> held = new ArrayDeque<Packet<?>>();
    private long lastUse;
    private int slot = -1;
    /** Slot to return to once the selected apple finished its 32-tick use. */
    private int restoreSlot = -1;
    /** Slot the apple was actually eaten from (detects a manual hotbar change mid-eat). */
    private int eatSlot = -1;
    private boolean needSkip;
    private int smartWait;
    private int eatCooldown;
    private float lastYaw;
    private float lastPitch;

    public AutoGappleModule(int key) {
        super("AutoGapple", Category.combat, key);
        instance = this;
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    public void link() {
        mode = (SliderSetting) ModuleManager.setting(this, "Mode");
        delay = (SliderSetting) ModuleManager.setting(this, "Delay");
        health = (SliderSetting) ModuleManager.setting(this, "Health");
        holdPackets = (SliderSetting) ModuleManager.setting(this, "Hold packets");
        afterEat = (SliderSetting) ModuleManager.setting(this, "After eat");
        afterEatSlot = (SliderSetting) ModuleManager.setting(this, "After eat: slot");
        smartMode = (ButtonSetting) ModuleManager.setting(this, "Smart mode");
        stopMove = (ButtonSetting) ModuleManager.setting(this, "Stop move when eating");
        alwaysAttack = (ButtonSetting) ModuleManager.setting(this, "Always attack");
        autoClose = (ButtonSetting) ModuleManager.setting(this, "Close when no golden apple");
        lagInAir = (ButtonSetting) ModuleManager.setting(this, "Lag when in air");
        invalidC03 = (ButtonSetting) ModuleManager.setting(this, "Send invalid C03");
    }

    // ------------------------------------------------------------------ //
    // Island / HUD accessors
    // ------------------------------------------------------------------ //

    public static boolean isEating() {
        return eating;
    }

    public static float progress() {
        return progress;
    }

    public static int moving() {
        return heldMoves;
    }

    /** {@code Mode}: 0 = Moonlight (health gated), 1 = SilenceFix (manual, always eating). */
    public static int mode() {
        return mode == null ? MODE_MOONLIGHT : (int) Math.round(mode.getInput());
    }

    public static boolean silenceMode() {
        return mode() == MODE_SILENCE;
    }

    /** Withheld C03 count the module waits for and the island gauge fills to. */
    public static int targetPackets() {
        if (holdPackets == null) {
            return DEFAULT_PACKETS;
        }
        int value = (int) Math.round(holdPackets.getInput());
        return Math.max(MIN_PACKETS, Math.min(MAX_PACKETS, value));
    }

    /** KillAura keeps attacking while the apple is being eaten when "Always attack" is on. */
    public static boolean keepsAttacking() {
        return instance != null && instance.isEnabled() && eating && alwaysAttack != null
                && alwaysAttack.isToggled();
    }

    /**
     * Preview seam: pins the progress the island reads without a live eat, so the gauge can be
     * captured deterministically. While previewing, the tick and packet logic stay out of the way.
     */
    public static void preview(float value, int moves) {
        previewing = true;
        eating = true;
        heldMoves = Math.max(0, moves);
        progress = value < 0.0F ? 0.0F : Math.min(value, 1.0F);
    }

    /** Preview seam: ends {@link #preview(float, int)}. */
    public static void clearPreview() {
        previewing = false;
        eating = false;
        heldMoves = 0;
        progress = 0.0F;
    }

    @Override
    public String getInfo() {
        return eating ? Math.round(progress * 100.0F) + "%" : null;
    }

    // ------------------------------------------------------------------ //
    // Module lifecycle
    // ------------------------------------------------------------------ //

    @Override
    public void onEnable() {
        reset();
        lastUse = System.currentTimeMillis();
    }

    @Override
    public void onDisable() {
        eatCooldown = 0;
        restoreSlot();
        eating = false;
        release();
        reset();
    }

    private void reset() {
        held.clear();
        heldMoves = 0;
        progress = 0.0F;
        eating = false;
        previewing = false;
        needSkip = false;
        smartWait = 0;
        eatCooldown = 0;
        slot = -1;
        restoreSlot = -1;
        eatSlot = -1;
        lastYaw = 0.0F;
        lastPitch = 0.0F;
    }

    @SubscribeEvent
    public void onJoinWorld(EntityJoinWorldEvent e) {
        if (e.entity == mc().player) {
            eatCooldown = 0;
            restoreSlot();
            eating = false;
            release();
            reset();
            lastUse = System.currentTimeMillis();
        }
    }

    // ------------------------------------------------------------------ //
    // Per tick (motion pre / post)
    // ------------------------------------------------------------------ //

    @Override
    public void onPreMotion(MotionEvent e) {
        if (previewing) {
            return;
        }
        Minecraft mc = mc();
        if (mc.player == null || !mc.player.isAlive()) {
            stopEating(true);
            return;
        }
        if (eatCooldown > 0) {
            --eatCooldown;
            if (eatCooldown == 0) {
                restoreSlot();
            }
        }
        boolean ready = mc.gameMode != null
                && mc.gameMode.getPlayerMode().isSurvival()
                && (silenceMode() || passed(delayMs()));
        if (!ready) {
            stopEating(false);
            return;
        }
        slot = appleSlot();
        // SilenceFix eats for as long as the module is on; Moonlight only below "Health".
        boolean wanted = slot != -1 && (silenceMode() || mc.player.getHealth() < (float) health.getInput());
        if (!wanted) {
            stopEating(false);
            return;
        }
        eating = true;
        // The motion queue accumulates until "Hold packets" is reached; the scheduled pass only
        // drains the non-motion packets, so the withheld C03s (and the gauge) keep climbing.
        if (heldMoves >= targetPackets() && eatCooldown == 0) {
            if (!deferForTarget()) {
                eat();
            }
        } else if (mc.player.tickCount % KEEPALIVE_TICKS == 0) {
            releaseNonMotion();
        }
    }

    /**
     * Leaves the eating state. While an apple is still being used the queue and the selected slot
     * are kept until the use finishes, otherwise aborting would waste the apple.
     */
    private void stopEating(boolean force) {
        if (eatCooldown > 0 && !force) {
            eating = true;
            return;
        }
        eatCooldown = 0;
        if (force) {
            restoreSlot();
        }
        if (eating) {
            eating = false;
            release();
        } else {
            clearProgress();
        }
    }

    @Override
    public void onPostPlayerInput() {
        Minecraft mc = mc();
        if (mc.player == null || mc.gameMode == null || !eating) {
            needSkip = false;
            return;
        }
        boolean lock = stopMove.isToggled();
        if (!lock) {
            if (invalidC03.isToggled()) {
                lock = lagInAir.isToggled();
            } else {
                lock = lagInAir.isToggled() && !needSkip && !xyz.daikirai.compat.LegacyPackets.onGround(mc.player)
                        && ((IEntityPlayerSP) mc.player).getPositionUpdateTicks() < 19;
            }
        }
        if (silenceMode()) {
            // SilenceFix holds the player still for the whole eat and cancels the movement math
            // while the position updates are stale (its onMoveMath: positionUpdateTicks < 19).
            lock = true;
        }
        needSkip = false;
        if (!lock) {
            return;
        }
        // "Stop move when eating" mirrors the original's zeroed move input; the in-air variant
        // cancels the tick's movement instead of the original's MoveMath event.
        xyz.daikirai.compat.LegacyInput.setForward(mc.player, 0.0F);
        xyz.daikirai.compat.LegacyInput.setStrafe(mc.player, 0.0F);
        mc.player.setSprinting(false);
    }

    // ------------------------------------------------------------------ //
    // Packets
    // ------------------------------------------------------------------ //

    @Override
    public boolean onSendPacket(Packet<?> packet) {
        if (previewing) {
            return true;
        }
        Minecraft mc = mc();
        if (mc.player == null || mc.getConnection() == null || mc.gameMode == null
                || !mc.gameMode.getPlayerMode().isSurvival()) {
            return true;
        }
        if (!eating) {
            return true;
        }
        if (silenceMode() && mc.isLocalServer()) {
            // SilenceFix bails out of the lag in singleplayer. Keep the gauge moving by counting the
            // motion packets that go out normally, so the eat still happens on schedule.
            if (packet instanceof ServerboundMovePlayerPacket) {
                ++heldMoves;
                updateProgress();
            }
            return true;
        }
        if (packet instanceof ClientIntentionPacket || packet instanceof ServerboundHelloPacket
                || packet instanceof ServerboundStatusRequestPacket || packet instanceof ServerboundPingRequestPacket
                || packet instanceof ServerboundKeyPacket || packet instanceof ServerboundChatPacket) {
            return true;
        }
        if (packet instanceof ServerboundSetCarriedItemPacket || packet instanceof ServerboundContainerClickPacket
                || packet instanceof ServerboundClientCommandPacket || packet instanceof ServerboundContainerClosePacket) {
            return true;
        }
        if (silenceMode() && packet instanceof ServerboundUseItemOnPacket) {
            // SilenceFix lets block placements through instead of holding them.
            return true;
        }
        if (packet instanceof ServerboundMovePlayerPacket) {
            ServerboundMovePlayerPacket c03 = (ServerboundMovePlayerPacket) packet;
            ++heldMoves;
            if (c03.hasRotation()) {
                lastYaw = xyz.daikirai.compat.LegacyPackets.yaw(c03);
                lastPitch = xyz.daikirai.compat.LegacyPackets.pitch(c03);
            }
        } else if (invalidC03.isToggled()) {
            // With the invalid-C03 mode only the motion packet matters; everything else is dropped.
            return true;
        }
        held.addLast(packet);
        updateProgress();
        return false;
    }

    @Override
    public boolean onReceivePacket(Packet packet, PacketListener handler) {
        if (packet instanceof ClientboundSetEntityMotionPacket && mc().player != null
                && xyz.daikirai.compat.LegacyPackets.id((ClientboundSetEntityMotionPacket) packet) == xyz.daikirai.compat.LegacyPackets.id(mc().player)) {
            needSkip = true;
        }
        return true;
    }

    // ------------------------------------------------------------------ //
    // Eating
    // ------------------------------------------------------------------ //

    private void eat() {
        Minecraft mc = mc();
        if (mc.player == null || mc.getConnection() == null) {
            return;
        }
        int current = mc.player.getInventory().getSelectedSlot();
        eatSlot = slot;
        // Where the hotbar has to end up after this apple: the previous slot, or the slot the user
        // configured for every eat ("After eat: Fixed slot").
        int after = afterEatTarget(current);
        if (slot != current) {
            // The apple has to stay selected until the server finished the 32-tick use: the vanilla
            // slot change clears itemInUse, so switching straight back (like the original did) makes
            // the apple never get consumed. Restore in restoreSlot() once the cooldown expires.
            restoreSlot = after;
            PlayerUtils.setSlot(slot, true);
        } else if (after != current) {
            // The apple was already selected, so only the exit switch is pending.
            restoreSlot = after;
        }
        PacketUtils.sendNoEvent(xyz.daikirai.compat.LegacyPackets.useItem(mc.player.getInventory().getItem(slot)));
        release();
        smartWait = 0;
        eatCooldown = EAT_COOLDOWN;
        lastUse = System.currentTimeMillis();
    }

    /** Hotbar slot the module switches to once an apple finished; 0-based inventory index. */
    private int afterEatTarget(int current) {
        if (!afterEatFixed()) {
            return current;
        }
        int chosen = afterEatSlot == null ? 1 : (int) Math.round(afterEatSlot.getInput());
        return Math.max(0, Math.min(8, chosen - 1));
    }

    /**
     * Returns the hotbar to the configured slot (or to the slot the player was holding before).
     *
     * <p>With "After eat: Fixed slot" the switch is forced: HvH setups park the hotbar on the sword
     * or on the slot the armor-break module keeps selecting, and another module changing the slot
     * while the apple was in use must not cancel the return.</p>
     */
    private void restoreSlot() {
        int target = restoreSlot;
        int apple = eatSlot;
        restoreSlot = -1;
        eatSlot = -1;
        if (target < 0) {
            return;
        }
        Minecraft mc = mc();
        if (mc.player == null || mc.gameMode == null) {
            return;
        }
        if (!afterEatFixed() && apple >= 0 && mc.player.getInventory().getSelectedSlot() != apple) {
            // Restore mode only undoes our own switch: if the player (or another module) moved the
            // hotbar by hand, do not yank it back.
            return;
        }
        PlayerUtils.setSlot(target, true);
        ItemStack heldItem = mc.player.getMainHandItem();
        if (heldItem != null && xyz.daikirai.compat.LegacyItems.isSword(heldItem.getItem())) {
            PacketUtils.sendNoEvent(xyz.daikirai.compat.LegacyPackets.useItem(heldItem));
        }
        // "Delay" is measured from the moment the hotbar is back on the requested slot, so the sword
        // (or the armor-break slot) is really held for that long before the next apple starts.
        lastUse = System.currentTimeMillis();
    }

    private static boolean afterEatFixed() {
        return afterEat != null && (int) Math.round(afterEat.getInput()) == AFTER_EAT_FIXED;
    }

    /**
     * "Smart mode": once the queue is full the use packet waits (bounded) for the hit we are in the
     * middle of to land, so the apple goes down right after the trade instead of during it.
     */
    private boolean deferForTarget() {
        if (!smartMode.isToggled() || silenceMode()) {
            smartWait = 0;
            return false;
        }
        LivingEntity target = auraTarget();
        if (target == null || target.hurtTime == 0) {
            smartWait = 0;
            return false;
        }
        return ++smartWait < SMART_WAIT_LIMIT;
    }

    private int appleSlot() {
        Minecraft mc = mc();
        if (mc.player == null) {
            return -1;
        }
        for (int i = 0; i < 9; ++i) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (stack != null && stack.getItem() == xyz.daikirai.compat.Items.golden_apple) {
                return i;
            }
        }
        if (silenceMode() || autoClose.isToggled()) {
            this.disable();
        }
        return -1;
    }

    private static LivingEntity auraTarget() {
        if (KillAuraModule.target == null) {
            return null;
        }
        return KillAuraModule.target.entity instanceof LivingEntity
                ? (LivingEntity) KillAuraModule.target.entity : null;
    }

    // ------------------------------------------------------------------ //
    // Queue handling
    // ------------------------------------------------------------------ //

    /**
     * Drains everything except the withheld motion packets. Keepalives, transactions and actions
     * keep flowing so a long hold cannot stall the connection, while the C03s stay queued for the
     * burst that precedes the use packet.
     */
    private void releaseNonMotion() {
        if (held.isEmpty()) {
            return;
        }
        Deque<Packet<?>> moves = new ArrayDeque<Packet<?>>();
        while (!held.isEmpty()) {
            Packet<?> packet = held.pollFirst();
            if (packet instanceof ServerboundMovePlayerPacket) {
                moves.addLast(packet);
                continue;
            }
            PacketUtils.sendNoEvent(packet);
        }
        held.addAll(moves);
    }

    /**
     * Drains the queue. With "Send invalid C03" the held motion packets are replaced by one look
     * packet carrying the last rotation and then plain on-ground packets, exactly like the original.
     */
    private void release() {
        Minecraft mc = mc();
        if (mc.getConnection() == null || mc.player == null) {
            held.clear();
            heldMoves = 0;
            progress = 0.0F;
            return;
        }
        int count = 0;
        while (!held.isEmpty()) {
            Packet<?> packet = held.pollFirst();
            if (packet instanceof ServerboundChatPacket || packet instanceof ServerboundPlayerActionPacket
                    || packet instanceof ServerboundContainerClosePacket || packet instanceof ServerboundContainerClickPacket) {
                continue;
            }
            if (invalidC03.isToggled()) {
                if (!(packet instanceof ServerboundMovePlayerPacket)) {
                    continue;
                }
                if (count == 0) {
                    PacketUtils.sendNoEvent(xyz.daikirai.compat.LegacyPackets.moveRot(lastYaw, lastPitch,
                            xyz.daikirai.compat.LegacyPackets.onGround(mc.player)));
                } else {
                    PacketUtils.sendNoEvent(new ServerboundMovePlayerPacket.StatusOnly(xyz.daikirai.compat.LegacyPackets.onGround(mc.player), false));
                }
                ++count;
                continue;
            }
            PacketUtils.sendNoEvent(packet);
        }
        heldMoves = 0;
        progress = 0.0F;
    }

    private void clearProgress() {
        heldMoves = 0;
        progress = 0.0F;
    }

    private void updateProgress() {
        float value = heldMoves / (float) Math.max(1, targetPackets());
        progress = value < 0.0F ? 0.0F : Math.min(value, 1.0F);
    }

    private boolean passed(long ms) {
        return System.currentTimeMillis() - lastUse >= ms;
    }

    private long delayMs() {
        return delay == null ? 50L : (long) delay.getInput();
    }
}
