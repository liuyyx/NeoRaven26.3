package xyz.daikirai.module.combat;

import xyz.daikirai.compat.LegacyPackets;

import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Direction;

import xyz.daikirai.client.Chat;
import xyz.daikirai.client.Hypixel;
import xyz.daikirai.hook.Hooks;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.movement.LongJumpModule;
import xyz.daikirai.module.network.BacktrackModule;
import xyz.daikirai.module.player.NoRotateModule;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.util.MathUtils;
import xyz.daikirai.util.MoveUtils;
import xyz.daikirai.util.PacketUtils;
import xyz.daikirai.util.PlayerUtils;
import net.minecraft.client.Minecraft;
import xyz.daikirai.compat.Items;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;
import xyz.daikirai.compat.EntityJoinWorldEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.ReflectionHelper;
import xyz.daikirai.compat.lwjgl.Mouse;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public class AntiKnockbackModule extends Module {
    public static AntiKnockbackModule instance;
    public static SliderSetting horizontal, vertical, cancelInterval, damageBoost, delay;
    public static ButtonSetting disableInLobby, onlyWhileMoving, cancelBurning, cancelExplosion, cancelGround, cancelOffGround, cancelWhileFalling,
            boostWithLmb, delayIfLanding, delayOnlyMidair, delayOnlyTargeting, delaySimultaneously, delayUntilGround, disableAttackWhileDelay;

    public static final TreeMap<Long, List<Packet<?>>> delayed = new TreeMap<Long, List<Packet<?>>>();
    private static final Object LOCK = new Object();
    private static final Map<Integer, Long> delayedVelocities = new ConcurrentHashMap<Integer, Long>();
    private static final AtomicLong tick = new AtomicLong();
    public static final AtomicLong delayUntil = new AtomicLong();
    private static final AtomicLong delayTicks = new AtomicLong();
    private static final AtomicBoolean startedMidair = new AtomicBoolean();
    private static volatile Packet<?> processing;
    private static long boostStage;
    private static long cancelCount;
    private static long explosionAt;
    private static long fireballStage;
    private static long fireballAt;

    public AntiKnockbackModule(int key) {
        super("AntiKnockback", Category.combat, key);
        instance = this;
        this.lite = true;
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    public void link() {
        horizontal = (SliderSetting) ModuleManager.setting(this, "Horizontal");
        vertical = (SliderSetting) ModuleManager.setting(this, "Vertical");
        disableInLobby = (ButtonSetting) ModuleManager.setting(this, "Disable in lobby");
        onlyWhileMoving = (ButtonSetting) ModuleManager.setting(this, "Only while moving");
        cancelBurning = (ButtonSetting) ModuleManager.setting(this, "Cancel burning");
        cancelExplosion = (ButtonSetting) ModuleManager.setting(this, "Cancel explosion");
        cancelGround = (ButtonSetting) ModuleManager.setting(this, "Cancel ground");
        cancelOffGround = (ButtonSetting) ModuleManager.setting(this, "Cancel off ground");
        cancelWhileFalling = (ButtonSetting) ModuleManager.setting(this, "Cancel while falling");
        cancelInterval = (SliderSetting) ModuleManager.setting(this, "Cancel interval");
        damageBoost = (SliderSetting) ModuleManager.setting(this, "Damage boost");
        boostWithLmb = (ButtonSetting) ModuleManager.setting(this, "Boost with LMB");
        delay = (SliderSetting) ModuleManager.setting(this, "Delay");
        delayIfLanding = (ButtonSetting) ModuleManager.setting(this, "Delay if landing");
        delayOnlyMidair = (ButtonSetting) ModuleManager.setting(this, "Delay only midair");
        delayOnlyTargeting = (ButtonSetting) ModuleManager.setting(this, "Delay only targeting");
        delaySimultaneously = (ButtonSetting) ModuleManager.setting(this, "Delay simultaneously");
        delayUntilGround = (ButtonSetting) ModuleManager.setting(this, "Delay until ground");
        disableAttackWhileDelay = (ButtonSetting) ModuleManager.setting(this, "Disable attack while delay");
    }

    private static boolean hasVelocity(List<Packet<?>> list) {
        for (Packet<?> packet : list) {
            if (packet instanceof ClientboundSetEntityMotionPacket && isOwnVelocity((ClientboundSetEntityMotionPacket) packet)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isOwnVelocity(ClientboundSetEntityMotionPacket p) {
        return xyz.daikirai.compat.LegacyPackets.id(p) == xyz.daikirai.compat.LegacyPackets.id(mc().player) && p.movement().y != -627 && p.movement().y < 4500 && System.currentTimeMillis() != PacketUtils.lastExplosion;
    }

    @Override
    public boolean onReceivePacket(Packet packet, PacketListener handler) {
        Minecraft mc = mc();
        if (packet == processing) {
            return true;
        }
        if (packet == PacketUtils.reprocessing) {
            return filter(packet);
        }
        if (delayTicks.get() != 0L) {
            if (handler instanceof ClientGamePacketListener && !mc.isLocalServer() && active()) {
                List<Packet<?>> list = null;
                synchronized (LOCK) {
                    if (delayUntil.get() == 0L && packet instanceof ClientboundSetEntityMotionPacket && isOwnVelocity((ClientboundSetEntityMotionPacket) packet)) {
                        boolean start = true;
                        if (delayOnlyMidair.isToggled() && xyz.daikirai.compat.LegacyPackets.onGround(mc.player) || delayOnlyTargeting.isToggled() && !PlayerUtils.targetMatches(1)
                                || delayIfLanding.isToggled() && !PlayerUtils.landsWithin(delayTicks.intValue())) {
                            start = false;
                        }
                        if (start) {
                            if (BacktrackModule.holding) {
                                BacktrackModule.flush();
                            }
                            delayUntil.set(tick.get());
                            startedMidair.set(!xyz.daikirai.compat.LegacyPackets.onGround(mc.player));
                        }
                    }
                    if (delayUntil.get() != 0L && !passesThrough(packet)) {
                        boolean hold = true;
                        if (!delaySimultaneously.isToggled() && packet instanceof ClientboundSetEntityMotionPacket && isOwnVelocity((ClientboundSetEntityMotionPacket) packet) && anyVelocityDelayed()) {
                            list = drain();
                            delayedVelocities.clear();
                            delayUntil.set(0L);
                            hold = false;
                        }
                        if (hold) {
                            delay(packet);
                            return false;
                        }
                    }
                }
                if (list != null) {
                    process(list);
                }
            } else if (delayUntil.get() != 0L) {
                synchronized (LOCK) {
                    delayed.clear();
                    delayedVelocities.clear();
                    delayUntil.set(0L);
                }
            }
        }
        return filter(packet);
    }

    private static boolean process(List<Packet<?>> list) {
        if (list.isEmpty()) {
            return false;
        }
        boolean velocity = false;
        for (Packet<?> packet : list) {
            if (!velocity && packet instanceof ClientboundSetEntityMotionPacket && isOwnVelocity((ClientboundSetEntityMotionPacket) packet)) {
                velocity = true;
            }
            if (!filter(packet)) continue;
            try {
                processing = packet;
                PacketUtils.reprocessing = processing;
                Hooks.onReceive(packet, xyz.daikirai.compat.LegacyPackets.networkManager(mc().getConnection()));
            } catch (Throwable throwable) {
                Chat.print(MathUtils.timeDigits() + " &cdelay kb e4 " + packet.getClass().getSimpleName() + " " + throwable.getClass().getSimpleName());
            } finally {
                processing = null;
                PacketUtils.reprocessing = null;
            }
        }
        return velocity;
    }

    @Override
    public String getDisplayName() {
        return this.displayName("Velocity");
    }

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent e) {
        if (e.entity == mc().player) {
            tick.set(0L);
            boostStage = 0L;
        }
    }

    public static void reset() {
        release(true);
        delayUntil.set(0L);
        startedMidair.set(false);
        delayedVelocities.clear();
    }

    @Override
    public void onEnable() {
        delayTicks.set((int) delay.getInput() / 50);
    }

    public static void release(boolean all) {
        List<Packet<?>> list = null;
        synchronized (LOCK) {
            if (delayed.isEmpty()) {
                return;
            }
            if (!Chat.inWorld()) {
                delayed.clear();
                delayedVelocities.clear();
                delayUntil.set(0L);
                return;
            }
            if (all) {
                list = drain();
                delayUntil.set(0L);
            } else {
                boolean velocity = false;
                java.util.Iterator<Map.Entry<Long, List<Packet<?>>>> it = delayed.entrySet().iterator();
                Map.Entry<Long, List<Packet<?>>> entry;
                while (it.hasNext() && (entry = it.next()).getKey() <= tick.get()) {
                    List<Packet<?>> packets = entry.getValue();
                    if (!packets.isEmpty()) {
                        if (!velocity && hasVelocity(packets)) {
                            velocity = true;
                        }
                        if (list == null) {
                            list = new ArrayList<Packet<?>>();
                        }
                        list.addAll(packets);
                        packets.clear();
                    }
                    it.remove();
                }
                if (velocity && !anyVelocityDelayed()) {
                    List<Packet<?>> rest = drain();
                    delayUntil.set(0L);
                    if (rest != null && !rest.isEmpty()) {
                        list.addAll(rest);
                    }
                }
            }
        }
        if (list != null) {
            process(list);
        }
    }

    private static List<Packet<?>> drain() {
        ArrayList<Packet<?>> list = null;
        if (!delayed.isEmpty()) {
            for (List<Packet<?>> packets : delayed.values()) {
                if (packets.isEmpty()) continue;
                if (list == null) {
                    list = new ArrayList<Packet<?>>();
                }
                list.addAll(packets);
                packets.clear();
            }
            delayed.clear();
        }
        return list;
    }

    private static boolean canBoost() {
        Minecraft mc = mc();
        return (!xyz.daikirai.compat.LegacyPackets.onGround(mc.player) || !PlayerUtils.isMoving() || mc.player.isOnFire() || PlayerUtils.inLiquid() || mc.gui.screen() != null || NoRotateModule.sinceSetback(3000L));
    }

    @Override
    public void onDisable() {
        boostStage = 0L;
        cancelCount = 0L;
        explosionAt = 0L;
        resetFireball();
        reset();
    }

    private static void resetFireball() {
        fireballStage = 0L;
        fireballAt = 0L;
    }

    private static boolean anyVelocityDelayed() {
        for (List<Packet<?>> list : delayed.values()) {
            if (list.isEmpty() || !hasVelocity(list)) continue;
            return true;
        }
        return false;
    }

    @Override
    public String getInfo() {
        if (delay.isNotDefault() && !horizontal.isNotDefault() && !vertical.isNotDefault()) {
            return delay.getDisplay(false);
        }
        return horizontal.getDisplay(false) + " " + vertical.getDisplay(false);
    }

    private static boolean passesThrough(Packet<?> packet) {
        return packet instanceof ClientboundSystemChatPacket || packet instanceof ClientboundSetHealthPacket || packet instanceof ClientboundMoveEntityPacket || packet instanceof ClientboundEntityEventPacket
                || packet instanceof ClientboundSectionBlocksUpdatePacket || packet instanceof ClientboundBlockUpdatePacket || packet instanceof ClientboundSoundPacket
                || packet instanceof ClientboundLevelParticlesPacket || packet instanceof ClientboundSetObjectivePacket || packet instanceof ClientboundSetScorePacket
                || packet instanceof ClientboundSetDisplayObjectivePacket || packet instanceof ClientboundSetPlayerTeamPacket;
    }

    public static boolean delayable(Packet<?> packet) {
        return !passesThrough(packet);
    }

    @Override
    public boolean onSendPacket(Packet<?> packet) {
        if (!(packet instanceof ServerboundUseItemOnPacket)) {
            return true;
        }
        ServerboundUseItemOnPacket p = (ServerboundUseItemOnPacket) packet;
        if (xyz.daikirai.compat.LegacyPackets.directionValue(p) == 255) {
            return true;
        }
        if (xyz.daikirai.compat.LegacyPackets.item(p) == null || xyz.daikirai.compat.LegacyPackets.item(p).getItem() != Items.fire_charge) {
            return true;
        }
        if (ModuleManager.enabled("Long Jump") != null && LongJumpModule.fireballAt > 0L) {
            return true;
        }
        fireballAt = System.currentTimeMillis();
        fireballStage = 1L;
        return true;
    }

    @Override
    public void onUpdate() {
        Minecraft mc = mc();
        int n = (int) delay.getInput() / 50;
        if (delayTicks.get() != (long) n && delayUntil.get() != 0L) {
            release(true);
        }
        delayTicks.set(n);
        if (fireballStage > 0L && Math.abs(System.currentTimeMillis() - fireballAt) > 750L) {
            resetFireball();
        }
        if (boostStage > 0L) {
            double d = MoveUtils.speed();
            if (boostStage == 1L) {
                double d2 = d * damageBoost.getInput();
                d2 = Math.max(d2, 0.35);
                MoveUtils.strafe(d2 -= MathUtils.randomTimes(0.001));
            } else if (boostStage == 2L) {
                MoveUtils.strafe(0.35 - MathUtils.randomTimes(0.001));
            }
            boostStage = 0L;
        }
        if (delayUntil.get() != 0L) {
            if (delayUntilGround.isToggled() && startedMidair.get() && xyz.daikirai.compat.LegacyPackets.onGround(mc.player)) {
                release(true);
            } else {
                release(false);
            }
        }
        tick.incrementAndGet();
    }

    private static void delay(Packet<?> packet) {
        long l = tick.get() + delayTicks.get();
        if (packet instanceof ClientboundSetEntityMotionPacket && isOwnVelocity((ClientboundSetEntityMotionPacket) packet)) {
            delayedVelocities.put(packet.hashCode(), System.currentTimeMillis());
        }
        List<Packet<?>> list = delayed.computeIfAbsent(l, k -> new ArrayList<Packet<?>>());
        list.add(packet);
    }

    private static boolean scale(ClientboundSetEntityMotionPacket p) {
        double h = horizontal.getInput();
        double v = vertical.getInput();
        if (h == 0.0 && v == 0.0) {
            return false;
        }
        net.minecraft.world.phys.Vec3 motion = p.movement();
        double x = motion.x * (h == 0.0 ? 0.0 : h / 100.0);
        double y = motion.y * (v / 100.0);
        double z = motion.z * (h == 0.0 ? 0.0 : h / 100.0);
        mc().player.setDeltaMovement(x, y, z);
        return false;
    }

    private static boolean filter(Packet<?> packet) {
        Minecraft mc = mc();
        if (active()) {
            if (packet instanceof ClientboundSetEntityMotionPacket) {
                ClientboundSetEntityMotionPacket p = (ClientboundSetEntityMotionPacket) packet;
                if (xyz.daikirai.compat.LegacyPackets.id(p) != xyz.daikirai.compat.LegacyPackets.id(mc.player)) {
                    return true;
                }
                if (fireballStage == 2L) {
                    resetFireball();
                    return true;
                }
                if (ModuleManager.enabled("Long Jump") != null && LongJumpModule.stage == 0) {
                    return true;
                }
                if (explosionAt > 0L) {
                    if (Math.abs(System.currentTimeMillis() - explosionAt) < 10L) {
                        explosionAt = 0L;
                        return false;
                    }
                    explosionAt = 0L;
                }
                if (!xyz.daikirai.compat.LegacyPackets.onGround(mc.player)) {
                    if (damageBoost.isNotDefault() && (!boostWithLmb.isToggled() || Mouse.isButtonDown(0)) && canBoost()) {
                        boostStage = 1L;
                        return true;
                    }
                    if (cancelOffGround.isToggled()) {
                        return false;
                    }
                    if (cancelWhileFalling.isToggled() && (mc.player.getDeltaMovement().y < -0.55 || mc.player.getDeltaMovement().y < -0.08 && PlayerUtils.heightAboveGround() > 5.0)) {
                        return false;
                    }
                } else if (cancelGround.isToggled()) {
                    return false;
                }
                if (cancelBurning.isToggled() && mc.player.isOnFire() && Math.abs(p.movement().x) < 2010 && Math.abs(p.movement().z) < 2010) {
                    return false;
                }
                if (cancelInterval.isNotDefault() && (double) (++cancelCount) >= cancelInterval.getInput() && !xyz.daikirai.compat.LegacyPackets.onGround(mc.player)) {
                    cancelCount = 0L;
                    return false;
                }
                return scale(p);
            }
            if (packet instanceof ClientboundExplodePacket) {
                ClientboundExplodePacket p = (ClientboundExplodePacket) packet;
                double d = mc.player.distanceToSqr(p.center().x, p.center().y, p.center().z);
                if (fireballStage == 1L && d <= 6.0) {
                    fireballAt = System.currentTimeMillis();
                    fireballStage = 2L;
                    return true;
                }
                if (cancelExplosion.isToggled() && d <= 25.0) {
                    explosionAt = System.currentTimeMillis();
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean active() {
        if (Chat.inWorld()) {
            if (onlyWhileMoving.isToggled() && !PlayerUtils.isMoving()) {
                return false;
            }
            return !disableInLobby.isToggled() || Hypixel.state != Hypixel.State.LOBBY;
        }
        return false;
    }
}
