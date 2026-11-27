package xyz.daikirai.module.combat;

import xyz.daikirai.compat.LegacyInteractAction;

import xyz.daikirai.compat.LegacyPackets;
import xyz.daikirai.compat.LegacyKeys;

import xyz.daikirai.client.BotCheck;
import xyz.daikirai.client.Hypixel;
import xyz.daikirai.client.Irc;
import xyz.daikirai.client.Overlay;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.player.AutoBlockinModule;
import xyz.daikirai.module.player.AutoLadderModule;
import xyz.daikirai.module.player.BedAuraModule;
import xyz.daikirai.module.player.ScaffoldModule;
import xyz.daikirai.module.render.DamageTagsModule;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.module.world.AntiBotModule;
import xyz.daikirai.util.Animation;
import xyz.daikirai.util.BlockUtils;
import xyz.daikirai.util.ClickUtils;
import xyz.daikirai.util.ItemUtils;
import xyz.daikirai.util.KeyUtils;
import xyz.daikirai.util.MathUtils;
import xyz.daikirai.util.PacketUtils;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.util.RotationManager;
import xyz.daikirai.util.RotationUtils;
import xyz.daikirai.util.Strings;
import net.minecraft.world.level.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import xyz.daikirai.compat.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import xyz.daikirai.compat.MathHelper;
import xyz.daikirai.compat.MovingObjectPosition;
import net.minecraft.world.phys.Vec3;
import xyz.daikirai.compat.MouseEvent;
import xyz.daikirai.compat.EntityJoinWorldEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.TickEvent;
import xyz.daikirai.compat.lwjgl.Mouse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public class KillAuraModule extends Module {
    public static KillAuraModule instance;
    public static SliderSetting aps, attackOnDamage, autoBlockSetting, autoBlockAps, autoBlockLag, fov, attackRangeSetting, swingRangeSetting,
            blockRangeSetting, rotationSetting, rotationSmoothing, sortSetting, switchDelay, targets;
    public static ButtonSetting aimInvis, attackFireballs, attackMobs, attackPlayers, disableInInventory, disableWhileBlocking, disableWhileMining,
            disableSprintMidair, hitThroughBlocks, ignoreTeammates, manualBlock, prioritizeEnemies, requireMouseDown, silentSwingWhileBlocking,
            weaponOnly;

    public enum AutoBlock {
        Manual(false, false, false), Vanilla(false, false, false), Damage(false, false, false), Fake(false, false, false),
        Interact_A(true, true, true), Interact_B(true, true, true), Interact_C(true, true, true), Interact_D(true, true, true),
        Swap(false, true, true), Dual(true, true, false);

        public final boolean interacts;
        public final boolean packet;
        public final boolean lags;

        AutoBlock(boolean interacts, boolean packet, boolean lags) {
            this.interacts = interacts;
            this.packet = packet;
            this.lags = lags;
        }
    }

    public enum Rotation {
        Silent, Lock_view, None
    }

    public enum Sort {
        Distance, Health, Hurt_time, Yaw
    }

    public static class Target {
        public final Entity entity;
        public final boolean living;

        Target(Entity entity) {
            this.entity = entity;
            this.living = entity instanceof LivingEntity;
        }

        public float maxHealth() {
            return this.living ? ((LivingEntity) this.entity).getMaxHealth() : 20.0f;
        }

        public float health() {
            return this.living ? Strings.health((LivingEntity) this.entity) : 20.0f;
        }

        public boolean exists() {
            return this.entity != null && Minecraft.getInstance().level.getEntity(this.entity.getId()) != null;
        }
    }

    private static class Timer {
        long last = 0L;

        void reset() {
            this.last = System.currentTimeMillis();
        }

        boolean passed(long ms) {
            return System.currentTimeMillis() - this.last >= ms;
        }
    }

    public static AutoBlock autoBlock = AutoBlock.Manual;
    public static Rotation rotation = Rotation.Silent;
    public static Sort sort = Sort.Distance;
    public static Target target;
    private static Target previousTarget;
    public static boolean fakeBlocking;
    public static boolean serverBlocking;
    public static boolean resyncSlot;
    public static boolean slowedThisTick;
    public static boolean disabled = true;
    public static int blockState = -1;
    public static double attackRange, swingRange, blockRange, scanRangeSq;
    public static double currentAps;
    private static final Timer attackTimer = new Timer();
    private static long attackDelay;
    private static boolean attackQueued;
    private static int forcedAttacks;
    private static int noAttackTicks;
    private static int badSwapTicks;
    private static boolean inSwingRange;
    private static float[] rotations;
    private static float[] interactRotations;
    private static boolean skipSmoothing;
    private static boolean returning;
    private static float lastClientYaw, lastClientPitch;
    private static Vec3 aimPoint;
    private static final HashMap<Integer, Vec3> aimPoints = new HashMap<Integer, Vec3>();
    private static final HashMap<UUID, Long> switchTimes = new HashMap<UUID, Long>();
    private static final List<Packet<?>> held = Collections.synchronizedList(new ArrayList<Packet<?>>());
    private static boolean lagging;
    private static int lagAccumulator;
    private static double dualAccumulator;
    private static int dualSwaps;
    private static boolean attackedThisTick;
    private static boolean attacking;
    private static boolean interacting;
    private static boolean releasing;
    private static boolean droppedDig;
    private static boolean passedRightClick;
    private static long damageBlockAt;
    private static int enabledTick;
    private static int unused107101;
    private static boolean unused107108;
    public static boolean bedAuraRotated;

    public KillAuraModule(int key) {
        super("KillAura", Category.combat, key);
        instance = this;
        this.queueAfterDisable = true;
        this.lite = true;
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    public void link() {
        aps = (SliderSetting) ModuleManager.setting(this, "APS");
        attackOnDamage = (SliderSetting) ModuleManager.setting(this, "Attack on damage");
        autoBlockSetting = (SliderSetting) ModuleManager.setting(this, "AutoBlock");
        autoBlockAps = (SliderSetting) ModuleManager.setting(this, "AutoBlock APS");
        autoBlockLag = (SliderSetting) ModuleManager.setting(this, "AutoBlock lag");
        fov = (SliderSetting) ModuleManager.setting(this, "FOV");
        attackRangeSetting = (SliderSetting) ModuleManager.setting(this, "Range (attack)");
        swingRangeSetting = (SliderSetting) ModuleManager.setting(this, "Range (swing)");
        blockRangeSetting = (SliderSetting) ModuleManager.setting(this, "Range (block)");
        rotationSetting = (SliderSetting) ModuleManager.setting(this, "Rotation mode");
        rotationSmoothing = (SliderSetting) ModuleManager.setting(this, "Rotation smoothing");
        sortSetting = (SliderSetting) ModuleManager.setting(this, "Sort mode");
        switchDelay = (SliderSetting) ModuleManager.setting(this, "Switch delay");
        targets = (SliderSetting) ModuleManager.setting(this, "Targets");
        aimInvis = (ButtonSetting) ModuleManager.setting(this, "Aim invis");
        attackFireballs = (ButtonSetting) ModuleManager.setting(this, "Attack fireballs");
        attackMobs = (ButtonSetting) ModuleManager.setting(this, "Attack mobs");
        attackPlayers = (ButtonSetting) ModuleManager.setting(this, "Attack players");
        disableInInventory = (ButtonSetting) ModuleManager.setting(this, "Disable in inventory");
        disableWhileBlocking = (ButtonSetting) ModuleManager.setting(this, "Disable while blocking");
        disableWhileMining = (ButtonSetting) ModuleManager.setting(this, "Disable while mining");
        disableSprintMidair = (ButtonSetting) ModuleManager.setting(this, "Disable sprint midair");
        hitThroughBlocks = (ButtonSetting) ModuleManager.setting(this, "Hit through blocks");
        ignoreTeammates = (ButtonSetting) ModuleManager.setting(this, "Ignore teammates");
        manualBlock = (ButtonSetting) ModuleManager.setting(this, "Manual block");
        prioritizeEnemies = (ButtonSetting) ModuleManager.setting(this, "Prioritize enemies");
        requireMouseDown = (ButtonSetting) ModuleManager.setting(this, "Require mouse down");
        silentSwingWhileBlocking = (ButtonSetting) ModuleManager.setting(this, "Silent swing while blocking");
        weaponOnly = (ButtonSetting) ModuleManager.setting(this, "Weapon only");
        guiUpdate();
    }

    @Override
    public Entity getTarget() {
        return target != null ? target.entity : null;
    }

    @Override
    public boolean isFakeBlocking() {
        return fakeBlocking;
    }

    @Override
    public boolean consumeSlotResync() {
        if (resyncSlot) {
            resyncSlot = false;
            return true;
        }
        return false;
    }

    @Override
    public float[] getRotations(float yaw, float pitch) {
        if (rotation == Rotation.None) {
            return null;
        }
        return takeRotations();
    }

    public static boolean hasTarget() {
        return exists(target);
    }

    private static boolean exists(Target t) {
        return t != null && t.exists();
    }

    private static boolean smoothReturn() {
        Minecraft mc = mc();
        if (!rotationSmoothing.isAtMin() && (xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult) == null || xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).typeOfHit == MovingObjectPosition.MovingObjectType.MISS)
                && !ScaffoldModule.active && !AutoBlockinModule.active && AutoLadderModule.target == null && BedAuraModule.target == null) {
            ItemStack itemStack = mc.player.getMainHandItem();
            Item item = itemStack == null ? null : itemStack.getItem();
            if (item != null) {
                if (item == Items.fishing_rod || item == Items.bow) {
                    return false;
                }
                if (ItemUtils.isThrowable(itemStack)) {
                    return false;
                }
            }
            float lastYaw = RotationManager.lastYaw;
            float lastPitch = RotationManager.lastPitch;
            float yaw = mc.player.getYRot();
            float pitch = mc.player.getXRot();
            float dYaw = Math.abs(MathHelper.wrapAngleTo180_float(yaw - lastClientYaw));
            float dPitch = Math.abs(pitch - lastClientPitch);
            lastClientYaw = yaw;
            lastClientPitch = pitch;
            if (dYaw > 20.0f || dPitch > 8.0f) {
                return false;
            }
            rotations = new float[]{yaw, pitch};
            smooth(rotations, lastYaw, lastPitch, 1.5f);
            boolean still = Math.abs(MathHelper.wrapAngleTo180_float(rotations[0] - mc.player.getYRot())) > 3.0f
                    || Math.abs(rotations[1] - mc.player.getXRot()) > 3.0f;
            rotations = RotationUtils.fixSensitivity(rotations[0], rotations[1], lastYaw, lastPitch);
            return still;
        }
        return false;
    }

    public static void onRenderTick() {
        Minecraft mc = mc();
        if (instance != null && instance.isEnabled() && currentAps > 0.0 && (attackTimer.passed(attackDelay) || previousTarget == null && target != null)) {
            boolean hold = false;
            if (target != null) {
                if (disableSprintMidair.isToggled() && !xyz.daikirai.compat.LegacyPackets.onGround(mc.player) && mc.player.isSprinting()) {
                    hold = true;
                } else if (autoBlock == AutoBlock.Dual && blockAllowed()) {
                    hold = true;
                }
            }
            if (!hold) {
                attackTimer.reset();
                setDelay(false);
                if (target != null) {
                    attackQueued = true;
                }
            }
        }
    }

    private static void release(boolean all) {
        if (held.isEmpty()) {
            return;
        }
        synchronized (held) {
            for (Packet<?> packet : held) {
                if (packet instanceof ServerboundInteractPacket) {
                    if (all) continue;
                    if (ModuleManager.enabled("Hit Select") != null) {
                        HitSelectModule.onUseEntity((ServerboundInteractPacket) packet);
                    }
                } else if (all) {
                    if (packet instanceof ServerboundPunchPacket) continue;
                    if (packet instanceof ServerboundPlayerActionPacket && ((ServerboundPlayerActionPacket) packet).getAction() == ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK) {
                        droppedDig = true;
                        continue;
                    }
                }
                PacketUtils.sendThroughLag(packet);
            }
        }
        held.clear();
    }

    private static void setDelay(boolean now) {
        attackDelay = now ? 0L : (long) (1000.0 / currentAps + (double) MathUtils.randomInt(-4, 4));
    }

    @Override
    public void onPostPlayerInput() {
        if (autoBlock.packet && serverBlocking) {
            boolean slow = true;
            if (autoBlock == AutoBlock.Dual && blockState != -1 && dualAccumulator + currentAps >= 20.0) {
                slow = false;
            }
            if (slow) {
                xyz.daikirai.module.movement.NoSlowModule.slowdown();
            }
        }
        if (slowedThisTick) {
            slowedThisTick = false;
        }
    }

    private static void smooth(float[] rot, float lastYaw, float lastPitch, float extra) {
        float maxYaw = 7.0f;
        float maxPitch = 3.0f;
        float keep = (float) (1.0 - Math.min(9.9, rotationSmoothing.getInput() + (double) extra) / 10.0);
        float dYaw = MathHelper.wrapAngleTo180_float(rot[0] - lastYaw);
        float aYaw = Math.abs(dYaw);
        float dPitch = rot[1] - lastPitch;
        float aPitch = Math.abs(dPitch);
        if (aYaw > maxYaw) {
            dYaw = Math.signum(dYaw) * ((aYaw - maxYaw) * keep + maxYaw);
        }
        if (aPitch > maxPitch) {
            dPitch = Math.signum(dPitch) * ((aPitch - maxPitch) * keep + maxPitch);
        }
        rot[0] = lastYaw + dYaw;
        rot[1] = lastPitch + dPitch;
    }

    public static void setBlocking(boolean block, boolean packet) {
        Minecraft mc = mc();
        if (packet) {
            ItemStack itemStack;
            if ((block || autoBlock != AutoBlock.Interact_C && autoBlock != AutoBlock.Interact_D)
                    && ((itemStack = mc.player.getInventory().getItem(PacketUtils.serverSlot)) == null || !(xyz.daikirai.compat.LegacyItems.isSword(itemStack.getItem())))) {
                return;
            }
        } else if (block && !PlayerUtils.holdingSword()) {
            return;
        }
        if (packet) {
            if (block) {
                PacketUtils.send(xyz.daikirai.compat.LegacyPackets.useItem(mc.player.getMainHandItem()));
            } else {
                releasing = true;
                PacketUtils.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.RELEASE_USE_ITEM, BlockPos.ZERO, Direction.DOWN, 0));
                releasing = false;
            }
            serverBlocking = fakeBlocking = block;
        } else {
            xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyUse), block);
        }
    }

    private static void releaseFlow(int state) {
        Minecraft mc = mc();
        boolean swap = false;
        boolean proceed = true;
        boolean unblock = false;
        if (state == 0 && autoBlock.lags) {
            if (autoBlock == AutoBlock.Interact_B || autoBlock == AutoBlock.Interact_C) {
                swap = true;
            } else {
                proceed = false;
            }
        }
        if ((autoBlock == AutoBlock.Interact_B || autoBlock == AutoBlock.Interact_C) && !PlayerUtils.holdingSword()) {
            if (!swap) {
                unblock = true;
                swap = true;
            }
        }
        boolean inScreen = disableInInventory.isToggled() && mc.gui.screen() != null;
        if (swap) {
            if (inScreen) {
                PlayerUtils.setSlot(PacketUtils.serverSlot, false);
            } else {
                PlayerUtils.sendSlot(mc.player.getInventory().getSelectedSlot());
                if (unblock) {
                    setBlocking(false, true);
                }
            }
        } else if (proceed) {
            if (autoBlock == AutoBlock.Interact_B || autoBlock == AutoBlock.Interact_C) {
                if (inScreen) {
                    setBlocking(false, true);
                } else {
                    PlayerUtils.sendSlot(freeSlot());
                    if (autoBlock == AutoBlock.Interact_C) {
                        setBlocking(false, true);
                    }
                    resyncSlot = true;
                }
            } else {
                if (autoBlock == AutoBlock.Interact_D) {
                    swapAway();
                } else if (autoBlock == AutoBlock.Dual) {
                    int slot = PlayerUtils.currentSlot();
                    if (slot == PacketUtils.serverSlot) {
                        PlayerUtils.setSlot((slot + 1) % 9, true);
                        PlayerUtils.setSlot(slot, false);
                    } else {
                        PlayerUtils.sendSlot(slot);
                    }
                }
                setBlocking(false, true);
            }
        }
        slowedThisTick = true;
    }

    private static boolean dropSetSlot(ClientboundContainerSetSlotPacket p) {
        Minecraft mc = mc();
        return target != null && Hypixel.skywars(2) && !Overlay.screenOpen() && mc.player.getInventory().getSelectedSlot() == p.getSlot() - 36 && PlayerUtils.holdingSword();
    }

    public static void forceAttacks(int n) {
        if (forcedAttacks < n) {
            forcedAttacks = n;
        }
    }

    @Override
    public void afterDisable() {
        if (blockState != -1) {
            releaseFlow(blockState);
        }
        blockState = -1;
        slowedThisTick = false;
        fakeBlocking = false;
        serverBlocking = false;
        disabled = true;
    }

    private static double hurtTime(LivingEntity e) {
        return e.hurtTime;
    }

    @Override
    public void onEnable() {
        disabled = false;
        enabledTick = mc().player.tickCount;
    }

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent e) {
        if (e.entity == mc().player) {
            setTarget(null);
            held.clear();
        }
    }

    public static boolean stopBlocking(boolean blocking) {
        if (blockState != -1) {
            releaseFlow(blockState);
            blockState = -1;
            serverBlocking = fakeBlocking = blocking;
            return true;
        }
        return false;
    }

    @Override
    public void onPostMotion() {
        Minecraft mc = mc();
        if (target != null) {
            if (inSwingRange && rotation == Rotation.Lock_view) {
                RotationUtils.setRotation(RotationManager.serverYaw, RotationManager.serverPitch);
            }
            if (blockAllowed() && !autoBlock.packet) {
                switch (autoBlock) {
                    case Vanilla: {
                        setBlocking(true, false);
                        break;
                    }
                    case Damage: {
                        if (System.currentTimeMillis() - damageBlockAt < 800L) {
                            setBlocking(true, false);
                            break;
                        }
                        if (rightDown()) break;
                        setBlocking(false, false);
                        break;
                    }
                    case Fake: {
                        fakeBlocking = true;
                        break;
                    }
                    default:
                        break;
                }
            }
        }
        if (autoBlock.packet && !passedRightClick && target == null && mc.gui.screen() == null && xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult) != null && PlayerUtils.holdingSword() && rightDown()) {
            boolean pass = xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).entityHit != null && BotCheck.isBot(xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).entityHit);
            BlockPos pos;
            if (!pass && (pos = xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).getBlockPos()) != null && BlockUtils.isInteractable(BlockUtils.getBlock(pos))) {
                pass = true;
            }
            if (pass) {
                int key = xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyUse);
                xyz.daikirai.compat.LegacyKeys.setKeyBindState(key, true);
                xyz.daikirai.compat.LegacyKeys.onTick(key);
                xyz.daikirai.compat.LegacyKeys.setKeyBindState(key, false);
                passedRightClick = true;
            }
        }
        attackedThisTick = false;
    }

    private static void updateRotations() {
        float lastYaw = RotationManager.lastYaw;
        float lastPitch = RotationManager.lastPitch;
        if (interactRotations == null) {
            rotations = aim();
            if (!rotationSmoothing.isAtMin()) {
                if (skipSmoothing) {
                    skipSmoothing = false;
                } else {
                    smooth(rotations, lastYaw, lastPitch, 0.0f);
                }
            }
        } else {
            rotations = interactRotations;
            interactRotations = null;
        }
        rotations = RotationUtils.fixSensitivity(rotations[0], rotations[1], lastYaw, lastPitch);
    }

    private static double yawDifference(LivingEntity e) {
        return RotationUtils.absYawDifference(e, false);
    }

    public static void setTarget(Entity entity) {
        if (entity == null) {
            switchTimes.clear();
            if (target != null) {
                if (autoBlock.packet && (!manualBlock.isToggled() || blockState != -1)) {
                    releaseFlow(blockState);
                }
                fakeBlocking = false;
            } else if (autoBlock != AutoBlock.Manual && !Mouse.isButtonDown(1)) {
                setBlocking(false, false);
            }
            serverBlocking = false;
            inSwingRange = false;
            if (blockState != -1) {
                blockState = -1;
            }
            if (!hitThroughBlocks.isToggled()) {
                aimPoint = null;
                aimPoints.clear();
            }
        } else if (!hitThroughBlocks.isToggled()) {
            aimPoint = aimPoints.get(xyz.daikirai.compat.LegacyPackets.id(entity));
        }
        previousTarget = target;
        if (target != null && target.entity == entity) {
            return;
        }
        target = entity != null ? new Target(entity) : null;
    }

    @Override
    public String getInfo() {
        if (rotation == Rotation.None) {
            return fov.getDisplay(false);
        }
        return rotationSetting.getDisplay(false);
    }

    @Override
    public void onDisable() {
        if (autoBlock != AutoBlock.Manual && !rightDown() && mc().player.isUsingItem()) {
            setBlocking(false, false);
        }
        returning = false;
        attackedThisTick = false;
        droppedDig = false;
        skipSmoothing = false;
        unused107108 = false;
        bedAuraRotated = false;
        passedRightClick = false;
        inSwingRange = false;
        attackQueued = false;
        previousTarget = null;
        target = null;
        interactRotations = null;
        rotations = null;
        aimPoint = null;
        aimPoints.clear();
        switchTimes.clear();
        dualSwaps = 0;
        forcedAttacks = 0;
        unused107101 = 0;
        badSwapTicks = 0;
        noAttackTicks = 0;
        dualAccumulator = 0;
        damageBlockAt = 0L;
        attackDelay = 0L;
        release(true);
    }

    private static void updateAps() {
        double d = blockAllowed() ? autoBlockAps.getInput() : aps.getInput();
        if (target != null && autoBlock == AutoBlock.Dual) {
            if (blockState == -1) {
                dualAccumulator = 20.0 - d;
            }
            if ((dualAccumulator += d) >= 20.0) {
                dualAccumulator -= 20.0;
                attackQueued = true;
            }
        }
        if (currentAps != d) {
            setDelay(true);
            currentAps = d;
        }
    }

    @Override
    public boolean onSendPacket(Packet<?> packet) {
        Minecraft mc = mc();
        if (packet instanceof ServerboundSetCarriedItemPacket) {
            if (autoBlock.packet && !PlayerUtils.sendingSlot) {
                ServerboundSetCarriedItemPacket p = (ServerboundSetCarriedItemPacket) packet;
                if (ItemUtils.isSword(mc.player.getInventory().getItem(p.getSlot()))) {
                    xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyUse), false);
                    badSwapTicks = 1;
                } else if (rightDown() && !ScaffoldModule.active) {
                    ItemStack itemStack = mc.player.getInventory().getItem(PacketUtils.previousServerSlot);
                    if (itemStack != null && xyz.daikirai.compat.LegacyItems.isSword(itemStack.getItem())) {
                        xyz.daikirai.compat.LegacyKeys.setKeyBindState(xyz.daikirai.compat.LegacyKeys.keyCode(mc.options.keyUse), true);
                    }
                }
            }
        } else if (packet instanceof ServerboundUseItemOnPacket) {
            if (badSwapTicks > 0) {
                PacketUtils.lastUse = 3;
                return false;
            }
            ServerboundUseItemOnPacket p = (ServerboundUseItemOnPacket) packet;
            if (ItemUtils.isSword(xyz.daikirai.compat.LegacyPackets.item(p))) {
                if (xyz.daikirai.compat.LegacyPackets.directionValue(p) == 255) {
                    if (target != null && autoBlock == AutoBlock.Manual && target.exists()) {
                        if (PacketUtils.sentAttack) {
                            return false;
                        }
                        Entity entity = target.entity;
                        boolean ok = true;
                        if (AntiKnockbackModule.disableAttackWhileDelay.isToggled() && AntiKnockbackModule.delayUntil.get() != 0L) {
                            ok = false;
                        } else if (HitSelectModule.holdForKillAura(entity)) {
                            ok = false;
                        } else if (!hitThroughBlocks.isToggled() && (aimPoint = RotationUtils.visiblePoint(entity)) == null) {
                            ok = false;
                        }
                        if (ok) {
                            float[] rot = aim();
                            MovingObjectPosition hit = BotCheck.rayTrace(entity, attackRange, mc.player.getX(), mc.player.getY(), mc.player.getZ(), rot[0], rot[1]);
                            if (hit != null) {
                                attackedThisTick = true;
                                attacking = true;
                                PlayerUtils.attack(entity, false);
                                attacking = false;
                                Irc.onKillAuraHit();
                                Vec3 vec3 = new Vec3(hit.hitVec.x - entity.getX(), hit.hitVec.y - entity.getY(), hit.hitVec.z - entity.getZ());
                                interacting = true;
                                PacketUtils.send(xyz.daikirai.compat.LegacyPackets.interactAt(entity, vec3));
                                PacketUtils.send(xyz.daikirai.compat.LegacyPackets.interact(entity, LegacyInteractAction.INTERACT));
                                interacting = false;
                                interactRotations = rot;
                            } else if (PlayerUtils.rayHits(entity, rot[0], rot[1], swingRange)) {
                                PlayerUtils.swing(false, false);
                                ClickUtils.onAttackClick();
                            }
                        }
                    }
                } else {
                    Block block = BlockUtils.getBlock(xyz.daikirai.compat.LegacyPackets.blockPos(p));
                    if (!BlockUtils.isInteractable(block)) {
                        return false;
                    }
                }
            }
        } else if (packet instanceof ServerboundPlayerActionPacket) {
            ServerboundPlayerActionPacket p = (ServerboundPlayerActionPacket) packet;
            if (xyz.daikirai.compat.LegacyPackets.isReleaseUse(p)) {
                if (!releasing && autoBlock.packet && PlayerUtils.holdingSword() && mc.player.tickCount != enabledTick) {
                    PacketUtils.lastUse = 0;
                    return false;
                }
            } else if (droppedDig && (xyz.daikirai.compat.LegacyPackets.isAbortDestroy(p) || xyz.daikirai.compat.LegacyPackets.isStopDestroy(p))) {
                droppedDig = false;
                return false;
            }
        } else if (packet instanceof ServerboundInteractPacket) {
            ServerboundInteractPacket p = (ServerboundInteractPacket) packet;
            if (target == null) {
                if (autoBlock.packet && !interacting && blockState == -1 && badSwapTicks > 0 && xyz.daikirai.compat.LegacyPackets.interactAction(p) != LegacyInteractAction.ATTACK) {
                    return false;
                }
            } else if (autoBlock.packet) {
                if (xyz.daikirai.compat.LegacyPackets.interactAction(p) == LegacyInteractAction.ATTACK) {
                    if (!attacking) {
                        return false;
                    }
                } else if (!autoBlock.interacts) {
                    badSwapTicks = 1;
                    return false;
                }
            } else if (!(autoBlock != AutoBlock.Manual || interacting || xyz.daikirai.compat.LegacyPackets.interactAction(p) != LegacyInteractAction.INTERACT_AT && xyz.daikirai.compat.LegacyPackets.interactAction(p) != LegacyInteractAction.INTERACT)) {
                return false;
            }
        }
        if (!(!autoBlock.lags || mc.isLocalServer() || !lagging && held.isEmpty() || blockState != -1 && packet instanceof ServerboundUseItemOnPacket && packet != PacketUtils.sending)) {
            switch (blockState) {
                case -1: {
                    if (packet instanceof ServerboundMovePlayerPacket) {
                        release(true);
                        lagging = false;
                    } else if (!held.isEmpty()) {
                        held.add(packet);
                        return false;
                    }
                    return true;
                }
                case 1: {
                    held.add(packet);
                    if (packet instanceof ServerboundMovePlayerPacket) {
                        release(false);
                    }
                    return false;
                }
                default:
                    break;
            }
            held.add(packet);
            if (!lagging && packet instanceof ServerboundMovePlayerPacket) {
                release(true);
            }
            return false;
        }
        return true;
    }

    private static void swapAway() {
        PlayerUtils.sendSlot(freeSlot());
        PlayerUtils.sendSlot(PlayerUtils.currentSlot());
    }

    private static float[] aim() {
        if (aimPoint != null) {
            return RotationUtils.toVec(aimPoint);
        }
        return RotationUtils.toEntityBox(target.entity);
    }

    @Override
    public boolean allowHeldItemPacket() {
        return !(autoBlock.packet && PacketUtils.slotChangesPost > 1 && PacketUtils.slotPost == PacketUtils.previousSlotPost);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = mc();
        if (autoBlock.lags && blockState != -1 && (mc.level == null || mc.gui.screen() instanceof DeathScreen)) {
            blockState = -1;
            held.clear();
        }
    }

    private static void findTarget() {
        Minecraft mc = mc();
        if (disableInInventory.isToggled() && (PacketUtils.sentCloseWindow || Overlay.screenOpen())) {
            setTarget(null);
            fakeBlocking = false;
            return;
        }
        if (weaponOnly.isToggled() && !PlayerUtils.holdingWeapon()) {
            setTarget(null);
            fakeBlocking = false;
            return;
        }
        if (requireMouseDown.isToggled() && (!Mouse.isButtonDown(0) || Overlay.ownScreen() || mc.gui.screen() instanceof ChatScreen)
                && !AutoGappleModule.keepsAttacking()) {
            setTarget(null);
            return;
        }
        if (disableWhileMining.isToggled() && Mouse.isButtonDown(0) && xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult) != null && xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            setTarget(null);
            return;
        }
        if (AutoBlockinModule.active || AutoLadderModule.target != null) {
            setTarget(null);
            return;
        }
        if (ScaffoldModule.active && ScaffoldModule.autoSwap.isToggled() && PacketUtils.slotPost != mc.player.getInventory().getSelectedSlot()) {
            setTarget(null);
            return;
        }
        boolean enemiesOnly = false;
        boolean fireballs = attackFireballs.isToggled() && Math.abs(System.currentTimeMillis() - PlayerUtils.lastFireball) > 700L;
        double nearest = -1.0;
        double nearestFireball = -1.0;
        LivingEntity nearestEntity = null;
        List<LivingEntity> list = new ArrayList<LivingEntity>();
        HashSet<UUID> seen = new HashSet<UUID>();
        Entity fireball = null;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity)) {
                double d;
                if (!fireballs || !(entity instanceof LargeFireball) || (d = mc.player.distanceToSqr(entity)) > scanRangeSq) continue;
                if (fov.isNotDefault() && !PlayerUtils.inFov((float) fov.getInput(), entity)) continue;
                if (!PlayerUtils.rayHits(entity, swingRange)) continue;
                if (!RotationUtils.canSee(entity)) continue;
                if (nearestFireball != -1.0 && !(nearestFireball > d)) continue;
                nearestFireball = d;
                fireball = entity;
                continue;
            }
            LivingEntity living = (LivingEntity) entity;
            if (living == mc.player || living.deathTime != 0) continue;
            if (!aimInvis.isToggled() && PlayerUtils.isInvisibleUnarmoured(living)) continue;
            if (AntiBotModule.ignored(living)) continue;
            boolean player = living instanceof Player;
            if (!(player ? attackPlayers.isToggled() : attackMobs.isToggled() && DamageTagsModule.isMob(living) && !Hypixel.sameTeam(living))) continue;
            if (seen.contains(living.getUUID())) continue;
            double d = mc.player.distanceToSqr(living);
            if (d > scanRangeSq) continue;
            if (fov.isNotDefault() && !PlayerUtils.inFov((float) fov.getInput(), living)) continue;
            if (player) {
                Player p = (Player) living;
                if (PlayerUtils.isFriend(p)) continue;
                if (BotCheck.isBot(p)) continue;
                if (ignoreTeammates.isToggled() && Hypixel.sameTeam(p)) continue;
            }
            if (!hitThroughBlocks.isToggled()) {
                Vec3 point = RotationUtils.visiblePoint(living);
                if (point == null) continue;
                aimPoints.put(xyz.daikirai.compat.LegacyPackets.id(living), point);
            }
            seen.add(living.getUUID());
            if (player && prioritizeEnemies.isToggled()) {
                if (PlayerUtils.isEnemy((Player) living)) {
                    if (!enemiesOnly) {
                        enemiesOnly = true;
                        list.clear();
                    }
                } else if (enemiesOnly) continue;
            }
            if (nearest == -1.0 || nearest > d) {
                nearest = d;
                nearestEntity = living;
            }
            list.add(living);
        }
        List<LivingEntity> inRange = null;
        boolean sameRange = swingRange == attackRange;
        Iterator<LivingEntity> it = list.iterator();
        while (it.hasNext()) {
            LivingEntity e = it.next();
            if (inRange == null) {
                if (!PlayerUtils.rayHits(e, swingRange)) {
                    it.remove();
                    continue;
                }
                if (!sameRange && !PlayerUtils.rayHits(e, attackRange)) continue;
                inRange = new ArrayList<LivingEntity>();
                inRange.add(e);
                continue;
            }
            if (!PlayerUtils.rayHits(e, attackRange)) continue;
            inRange.add(e);
        }
        if (inRange != null) {
            list = inRange;
        }
        if (list.isEmpty()) {
            if (fireballs && fireball != null) {
                inSwingRange = true;
                setTarget(fireball);
            } else if (nearestEntity != null && blockRange > swingRange && PlayerUtils.rayHits(nearestEntity, blockRange)) {
                inSwingRange = false;
                setTarget(nearestEntity);
            } else {
                setTarget(null);
            }
        } else {
            Comparator<LivingEntity> comparator = null;
            switch (sort) {
                case Distance: {
                    comparator = Comparator.comparingDouble(KillAuraModule::distanceSq);
                    break;
                }
                case Health: {
                    comparator = Comparator.comparingDouble(LivingEntity::getHealth);
                    break;
                }
                case Hurt_time: {
                    comparator = Comparator.comparingDouble(KillAuraModule::hurtTime);
                    break;
                }
                case Yaw: {
                    comparator = Comparator.comparingDouble(KillAuraModule::yawDifference);
                }
            }
            list.sort(comparator);
            long delay = switchDelay.getInput() < 100.0 && noAttackTicks > 0 ? 100L : (long) switchDelay.getInput();
            long now = System.currentTimeMillis();
            long cycle = (long) Math.min((double) list.size(), targets.getInput()) * delay;
            Entity chosen = null;
            Iterator<LivingEntity> it2 = list.iterator();
            while (it2.hasNext()) {
                LivingEntity e = it2.next();
                UUID uuid = e.getUUID();
                Long l = switchTimes.get(uuid);
                if (l == null) continue;
                if (l > 0L) {
                    if (Math.abs(now - l) < delay) {
                        chosen = e;
                        break;
                    }
                    if (cycle != delay) {
                        switchTimes.put(uuid, -l.longValue());
                        continue;
                    }
                    switchTimes.remove(uuid);
                    continue;
                }
                if (Math.abs(now - -l.longValue()) < cycle) continue;
                switchTimes.remove(uuid);
            }
            if (chosen == null) {
                it2 = list.iterator();
                while (it2.hasNext()) {
                    LivingEntity e = it2.next();
                    if (switchTimes.get(e.getUUID()) != null) continue;
                    switchTimes.put(e.getUUID(), now);
                    chosen = e;
                    break;
                }
                if (chosen == null && exists(previousTarget)) {
                    chosen = previousTarget.entity;
                }
            }
            inSwingRange = true;
            setTarget(chosen);
        }
    }

    private static boolean slotFree(boolean attack) {
        return ScaffoldModule.pauseForKillAura() && BedAuraModule.allowsKillAura(attack);
    }

    private static boolean dropWindowItems(ClientboundContainerSetContentPacket p) {
        Minecraft mc = mc();
        return target != null && Hypixel.skywars(2) && !Overlay.screenOpen() && p.items().size() == 45 && PlayerUtils.holdingSword()
                && ItemUtils.sameItem(p.items().get(Math.min(p.items().size() - 1, mc.player.getInventory().getSelectedSlot() + 36)), mc.player.getMainHandItem());
    }

    @Override
    public boolean onReceivePacket(Packet packet, PacketListener handler) {
        if (packet instanceof ClientboundContainerSetSlotPacket) {
            return !dropSetSlot((ClientboundContainerSetSlotPacket) packet);
        }
        if (packet instanceof ClientboundContainerSetContentPacket) {
            return !dropWindowItems((ClientboundContainerSetContentPacket) packet);
        }
        return true;
    }

    @Override
    public void onPreUpdate() {
        Minecraft mc = mc();
        if (interactRotations != null) {
            updateRotations();
            return;
        }
        findTarget();
        updateAps();
        boolean canAttack = true;
        if (noAttackTicks > 0) {
            --noAttackTicks;
        }
        if (badSwapTicks > 0) {
            --badSwapTicks;
        }
        if (!exists(target)) {
            canAttack = false;
        } else if (disableInInventory.isToggled() && (PacketUtils.sentCloseWindow || Overlay.screenOpen())) {
            canAttack = false;
        }
        if (target != null) {
            if (inSwingRange) {
                updateRotations();
                if (!rotationSmoothing.isAtMin()) {
                    lastClientYaw = mc.player.getYRot();
                    lastClientPitch = mc.player.getXRot();
                    returning = true;
                }
            }
            if (autoBlock.packet) {
                if (!blockAllowed() || !PlayerUtils.holdingSword()) {
                    if (blockState != -1) {
                        releaseFlow(blockState);
                        blockState = -1;
                        fakeBlocking = false;
                        serverBlocking = false;
                        canAttack = false;
                    }
                } else {
                    if (blockState == 0) {
                        setBlocking(false, false);
                    }
                    switch (autoBlock) {
                        case Swap: {
                            if (slotFree(false)) {
                                switch (blockState) {
                                    case 0: {
                                        setBlocking(true, true);
                                        ++blockState;
                                        break;
                                    }
                                    case -1:
                                    case 1: {
                                        if (blockState == -1 || currentAps >= 10.0) {
                                            attackQueued = true;
                                        }
                                        rollLag();
                                        blockState = 0;
                                        swapAway();
                                        serverBlocking = false;
                                        if (lagging) break;
                                        fakeBlocking = false;
                                    }
                                }
                                break;
                            }
                            if (BedAuraModule.allowKillAura.isToggled()) {
                                canAttack = false;
                            }
                            blockState = -1;
                            break;
                        }
                        case Dual: {
                            boolean free = slotFree(false);
                            boolean noSecond = false;
                            if (free) {
                                int best = -1;
                                int second = -1;
                                double bestDamage = -1.0;
                                double secondDamage = -1.0;
                                for (int i = 0; i < 9; ++i) {
                                    ItemStack itemStack = mc.player.getInventory().getItem(i);
                                    if (!ItemUtils.isSword(itemStack)) continue;
                                    double damage = ItemUtils.attackDamage(itemStack);
                                    if (damage > bestDamage) {
                                        secondDamage = bestDamage;
                                        second = best;
                                        bestDamage = damage;
                                        best = i;
                                        continue;
                                    }
                                    if (!(damage > secondDamage)) continue;
                                    secondDamage = damage;
                                    second = i;
                                }
                                noSecond = second == -1;
                                if (noSecond) {
                                    free = false;
                                    if (PacketUtils.lastUse == 1) {
                                        setBlocking(false, true);
                                        setBlocking(false, false);
                                    }
                                } else if (attackQueued) {
                                    blockState = 1;
                                    int slot = (dualSwaps++ & 1) == 0 ? best : second;
                                    if (slot == PacketUtils.serverSlot) {
                                        slot = slot == best ? second : best;
                                    }
                                    PlayerUtils.sendSlot(slot);
                                } else {
                                    blockState = 0;
                                }
                            }
                            if (free) break;
                            if (BedAuraModule.allowKillAura.isToggled()) {
                                canAttack = false;
                            }
                            blockState = noSecond ? -2 : -1;
                            break;
                        }
                        case Interact_A:
                        case Interact_B:
                        case Interact_C:
                        case Interact_D: {
                            if (slotFree(false)) {
                                switch (blockState) {
                                    case 0: {
                                        if (currentAps >= 10.0) {
                                            attackQueued = true;
                                        }
                                        if (!attackQueued) break;
                                        ++blockState;
                                        if (autoBlock != AutoBlock.Interact_B && autoBlock != AutoBlock.Interact_C || PacketUtils.lastUse == -1) break;
                                        PlayerUtils.sendSlot(mc.player.getInventory().getSelectedSlot());
                                        break;
                                    }
                                    case -1:
                                    case 1: {
                                        rollLag();
                                        if (blockState == 1 || PacketUtils.lastUse == 1) {
                                            if (autoBlock == AutoBlock.Interact_B || autoBlock == AutoBlock.Interact_C) {
                                                PlayerUtils.sendSlot(freeSlot());
                                                if (autoBlock == AutoBlock.Interact_C) {
                                                    setBlocking(false, true);
                                                    if (lagging) {
                                                        fakeBlocking = true;
                                                    }
                                                } else {
                                                    serverBlocking = false;
                                                    if (!lagging) {
                                                        fakeBlocking = false;
                                                    }
                                                }
                                            } else if (serverBlocking || PacketUtils.lastUse == 1) {
                                                if (autoBlock == AutoBlock.Interact_D) {
                                                    swapAway();
                                                }
                                                setBlocking(false, true);
                                                if (lagging) {
                                                    fakeBlocking = true;
                                                }
                                            }
                                        }
                                        blockState = 0;
                                        canAttack = false;
                                    }
                                }
                                break;
                            }
                            if (BedAuraModule.allowKillAura.isToggled()) {
                                canAttack = false;
                            }
                            blockState = -1;
                            break;
                        }
                        default:
                            break;
                    }
                }
            }
        }
        if (!inSwingRange && returning) {
            returning = smoothReturn();
        }
        if (!slotFree(true)) {
            canAttack = false;
        }
        boolean forced = false;
        if (forcedAttacks > 0) {
            --forcedAttacks;
            if (autoBlock != AutoBlock.Dual || blockState == -1 || blockState == -2) {
                forced = true;
                attackQueued = true;
            }
        }
        if (attackQueued && PacketUtils.noAttackPlaceOrDig()) {
            attackQueued = false;
            if (canAttack) {
                Entity entity = target.entity;
                boolean swinging = inSwingRange;
                boolean inReach = false;
                if (swinging) {
                    boolean sameRange = attackRange == swingRange;
                    inReach = sameRange && rotationSmoothing.isAtMin() || PlayerUtils.rayHits(entity, rotations[0], rotations[1], attackRange);
                }
                if (swinging) {
                    boolean attack = true;
                    boolean swing = true;
                    boolean silent = silentSwingWhileBlocking.isToggled() && PlayerUtils.isBlocking();
                    if (noAttackTicks > 0) {
                        attack = false;
                    } else if (!inReach) {
                        attack = false;
                    }
                    if (disableWhileBlocking.isToggled() && PlayerUtils.isBlocking()) {
                        swing = false;
                        attack = false;
                    } else if (AntiKnockbackModule.disableAttackWhileDelay.isToggled() && AntiKnockbackModule.delayUntil.get() != 0L) {
                        swing = false;
                        attack = false;
                    } else if (!forced && HitSelectModule.holdForKillAura(entity)) {
                        swing = false;
                        attack = false;
                    } else if (ModuleManager.enabled("Displace") != null && DisplaceModule.killAura.isToggled()) {
                        if (DisplaceModule.queued) {
                            attack = false;
                        } else if (DisplaceModule.lastAt > 0L && Math.abs(System.currentTimeMillis() - DisplaceModule.lastAt) < 60L) {
                            DisplaceModule.rearm();
                        } else if (!forced) {
                            if (DisplaceModule.holding) {
                                swing = false;
                                attack = false;
                            } else if (DisplaceModule.overrideAttacks.isToggled() && DisplaceModule.canDisplace(entity, false, false)) {
                                swing = false;
                                attack = false;
                            }
                        }
                    }
                    if (attack) {
                        attackedThisTick = true;
                        attacking = true;
                        PlayerUtils.attack(entity, silent);
                        attacking = false;
                        Irc.onKillAuraHit();
                    } else if (swing) {
                        PlayerUtils.swing(silent, false);
                        ClickUtils.onAttackClick();
                    } else {
                        setDelay(true);
                    }
                }
                if (blockAllowed() && blockState == 1 && autoBlock.interacts) {
                    boolean interact = true;
                    boolean block = true;
                    if (disableWhileBlocking.isToggled() && PlayerUtils.isBlocking()) {
                        interact = false;
                    }
                    if (inReach && interact) {
                        MovingObjectPosition hit = BotCheck.rayTrace(entity, attackRange + 0.3, mc.player.getX(), mc.player.getY(), mc.player.getZ(), rotations[0], rotations[1]);
                        if (hit != null) {
                            Vec3 vec3 = new Vec3(hit.hitVec.x - entity.getX(), hit.hitVec.y - entity.getY(), hit.hitVec.z - entity.getZ());
                            PacketUtils.send(xyz.daikirai.compat.LegacyPackets.interactAt(entity, vec3));
                            PacketUtils.send(xyz.daikirai.compat.LegacyPackets.interact(entity, LegacyInteractAction.INTERACT));
                        } else {
                            block = false;
                        }
                    }
                    if (!ItemUtils.isSword(mc.player.getInventory().getItem(PacketUtils.serverSlot))) {
                        block = false;
                    }
                    if (block) {
                        setBlocking(true, true);
                    }
                }
            }
        }
    }

    private static boolean rightDown() {
        return Mouse.isButtonDown(1);
    }

    private static void rollLag() {
        if ((lagAccumulator += (int) autoBlockLag.getInput()) >= 100) {
            lagAccumulator -= 100;
            lagging = true;
        } else {
            lagging = false;
        }
    }

    @Override
    public void onKnockback(ClientboundSetEntityMotionPacket packet, long now) {
        if (!attackOnDamage.isAtMin() && now - PacketUtils.lastVelocity > 250L) {
            forceAttacks((int) attackOnDamage.getInput());
        }
    }

    private static double distanceSq(LivingEntity e) {
        return mc().player.distanceToSqr(e);
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        Minecraft mc = mc();
        if (e.button == 0) {
            if (e.buttonstate && target != null) {
                if (xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult) != null && xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).entityHit != null) {
                    e.setCanceled(true);
                } else if (autoBlock.packet && blockAllowed()) {
                    e.setCanceled(true);
                }
            }
        } else if (e.button == 1) {
            if (!e.buttonstate) {
                passedRightClick = false;
            }
            if (autoBlock.packet) {
                if (PlayerUtils.holdingSword()) {
                    int n;
                    if (target != null && manualBlock.isToggled() && blockState == -1 && (n = KeyUtils.heldHotbarKey()) != -1
                            && !ItemUtils.isSword(mc.player.getInventory().getItem(n))) {
                        return;
                    }
                    if (target == null && xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult) != null) {
                        if (xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).entityHit != null) {
                            if (BotCheck.isBot(xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).entityHit)) {
                                fakeBlocking = false;
                                return;
                            }
                        }
                        BlockPos pos = xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).getBlockPos();
                        if (pos != null && BlockUtils.isInteractable(BlockUtils.getBlock(pos))) {
                            fakeBlocking = false;
                            return;
                        }
                    }
                    if (autoBlock == AutoBlock.Dual) {
                        if (e.buttonstate) {
                            if (target == null) {
                                fakeBlocking = true;
                            }
                        } else {
                            fakeBlocking = false;
                        }
                    } else if (e.buttonstate) {
                        fakeBlocking = true;
                    } else if (target == null) {
                        fakeBlocking = false;
                    }
                    e.setCanceled(true);
                }
            } else if (autoBlock == AutoBlock.Manual && e.buttonstate && target != null && !weaponOnly.isToggled() && !PlayerUtils.holdingSword()
                    && xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).entityHit == null) {
                e.setCanceled(true);
            }
        }
    }

    public static boolean blockAllowed() {
        return !manualBlock.isToggled() || rightDown();
    }

    @Override
    public void guiUpdate() {
        SliderSetting.order(attackRangeSetting, swingRangeSetting);
        SliderSetting.order(swingRangeSetting, blockRangeSetting);
        attackRange = attackRangeSetting.getInput();
        swingRange = swingRangeSetting.getInput();
        blockRange = blockRangeSetting.getInput();
        double d = Math.max(Math.max(attackRange, swingRange), blockRange) + 1.2;
        scanRangeSq = d * d;
        autoBlock = AutoBlock.values()[(int) autoBlockSetting.getInput()];
        rotation = Rotation.values()[(int) rotationSetting.getInput()];
        sort = Sort.values()[(int) sortSetting.getInput()];
    }

    private static int freeSlot() {
        int current = PlayerUtils.currentSlot();
        Inventory inventory = mc().player.getInventory();
        for (int i = 0; i < 9; ++i) {
            if (i == current) continue;
            if (inventory.getItem(i) != null) continue;
            return i;
        }
        for (int i = 0; i < 9; ++i) {
            if (i == current) continue;
            Item item = inventory.getItem(i).getItem();
            if (item == FREE_SKIP[0] || item == FREE_SKIP[1] || item == FREE_SKIP[2]) continue;
            return i;
        }
        return (current + 1) % 9;
    }

    private static float[] takeRotations() {
        float[] rot = rotations;
        rotations = null;
        if (DisplaceModule.queued) {
            DisplaceModule.queued = false;
            if (!(rot == null || target == null || attackedThisTick || disableWhileBlocking.isToggled() && PlayerUtils.isBlocking()
                    || !PlayerUtils.rayHits(target.entity, rot[0], rot[1], attackRange))) {
                rot[0] = rot[0] + DisplaceModule.offset();
                ++forcedAttacks;
                skipSmoothing = true;
                DisplaceModule.startBlink();
            } else {
                DisplaceModule.clear();
            }
        }
        return rot;
    }

    @Override
    public void guiButtonToggled(ButtonSetting b) {
        if (b == hitThroughBlocks && hitThroughBlocks.isToggled()) {
            aimPoint = null;
            aimPoints.clear();
        }
    }

    private static final Item[] FREE_SKIP = {Items.compass, Items.skull, Items.snowball};
}
