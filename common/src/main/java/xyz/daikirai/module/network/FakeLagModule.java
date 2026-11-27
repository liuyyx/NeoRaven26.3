package xyz.daikirai.module.network;

import xyz.daikirai.compat.LegacyInteractAction;

import xyz.daikirai.util.PacketQueue;
import xyz.daikirai.util.PacketUtils;
import xyz.daikirai.util.PlayerUtils;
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
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.phys.Vec3;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.SubscribeEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.atomic.AtomicReference;

public class FakeLagModule extends Module {
    public static FakeLagModule instance;
    public static SliderSetting outboundDelay, pulse;
    public static ButtonSetting disableOnAttack, showServerPosition;
    private static final Object lock = new Object();
    private static final ArrayDeque<Delayed> queue = new ArrayDeque<>();
    private static volatile long delay;
    private static volatile long passUntil;
    private static volatile long lastPulse;
    private static volatile boolean caughtUp;
    private static Timer timer;
    private static RemotePlayer ghost;
    private static final AtomicReference<Vec3> serverPos = new AtomicReference<>();

    private static final class Delayed {
        final Packet<?> packet;
        final long time;

        Delayed(Packet<?> packet, long time) {
            this.packet = packet;
            this.time = time;
        }
    }

    public FakeLagModule(int key) {
        super("Fake Lag", Category.network, key);
        instance = this;
    }

    public void link() {
        outboundDelay = (SliderSetting) ModuleManager.setting(this, "Outbound delay");
        pulse = (SliderSetting) ModuleManager.setting(this, "Pulse");
        disableOnAttack = (ButtonSetting) ModuleManager.setting(this, "Disable on attack");
        showServerPosition = (ButtonSetting) ModuleManager.setting(this, "Show server position");
    }

    @Override
    public String getInfo() {
        return delay + "ms";
    }

    @Override
    public void onEnable() {
        delay = (int) outboundDelay.getInput();
        if (showServerPosition.enabled && Chat.inWorld()) {
            spawnGhost();
        } else {
            ghost = null;
        }
        timer = new Timer();
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                if (delay != (long) (int) outboundDelay.getInput()) {
                    instance.disable();
                    return;
                }
                if (pulse.isNotDefault()) {
                    long l = System.currentTimeMillis();
                    if (lastPulse == 0L) {
                        lastPulse = l;
                    } else if (l - lastPulse > (long) (int) pulse.getInput()) {
                        lastPulse = l;
                        release(true);
                        return;
                    }
                }
                release(false);
            }
        }, 0L, 10L);
    }

    @Override
    public void onDisable() {
        ghost = null;
        caughtUp = false;
        passUntil = 0L;
        lastPulse = 0L;
        if (timer != null) {
            timer.cancel();
            timer.purge();
            timer = null;
        }
        release(true);
    }

    @Override
    public void onUpdate() {
        Minecraft mc = Minecraft.getInstance();
        if (ghost != null) {
            ghost.xOld = ghost.getX();
            ghost.yOld = ghost.getY();
            ghost.zOld = ghost.getZ();
            Vec3 v = serverPos.get();
            if (v != null) {
                ghost.setPos(v.x, v.y, v.z);
                caughtUp = Math.abs(ghost.getX() - mc.player.getX()) < 0.05 && Math.abs(ghost.getY() - mc.player.getY()) < 0.05
                        && Math.abs(ghost.getZ() - mc.player.getZ()) < 0.05;
            }
        }
    }

    @Override
    public void guiButtonToggled(ButtonSetting b) {
        if (b == showServerPosition) {
            if (b.enabled && Chat.inWorld()) {
                spawnGhost();
            } else {
                ghost = null;
            }
        }
    }

    private void spawnGhost() {
        Minecraft mc = Minecraft.getInstance();
        caughtUp = true;
        ghost = new RemotePlayer(mc.level, xyz.daikirai.compat.LegacyPlayer.profile(mc.player));
        ghost.setId(-170);
        ghost.copyPosition(mc.player);
        serverPos.set(new Vec3(ghost.getX(), ghost.getY(), ghost.getZ()));
    }

    public static void release(boolean all) {
        if (!Chat.inWorld()) {
            synchronized (lock) {
                queue.clear();
            }
            return;
        }
        ArrayList<Delayed> out = null;
        synchronized (lock) {
            if (queue.isEmpty()) {
                return;
            }
            if (all) {
                out = new ArrayList<>(queue.size());
                while (!queue.isEmpty()) {
                    out.add(queue.removeFirst());
                }
            } else {
                Delayed d;
                long l = System.currentTimeMillis();
                while (!queue.isEmpty() && (d = queue.peekFirst()) != null && d.time <= l) {
                    if (out == null) {
                        out = new ArrayList<>();
                    }
                    out.add(queue.removeFirst());
                }
            }
        }
        if (out != null) {
            for (Delayed d : out) {
                send(d.packet);
            }
        }
    }

    private static void send(Packet<?> p) {
        if (ghost != null && p instanceof ServerboundMovePlayerPacket && ((ServerboundMovePlayerPacket) p).hasPosition()) {
            ServerboundMovePlayerPacket c = (ServerboundMovePlayerPacket) p;
            serverPos.set(new Vec3(c.getX(0.0), c.getY(0.0), c.getZ(0.0)));
        }
        if (PacketQueue.active) {
            PacketQueue.hold(p);
            return;
        }
        PacketUtils.receive(p);
    }

    @Override
    public boolean onSendPacket(Packet<?> p) {
        Minecraft mc = Minecraft.getInstance();
        if (!Chat.inWorld() || mc.isLocalServer()) {
            return true;
        }
        if (!xyz.daikirai.hook.Hooks.finalSendCheck(p)) {
            return false;
        }
        long l = System.currentTimeMillis();
        if (passUntil != 0L) {
            if (l > passUntil) {
                passUntil = 0L;
            } else {
                return true;
            }
        }
        synchronized (lock) {
            queue.addLast(new Delayed(p, l + delay));
        }
        if (p instanceof ServerboundInteractPacket && disableOnAttack.enabled && xyz.daikirai.compat.LegacyPackets.interactAction(p) == LegacyInteractAction.ATTACK) {
            instance.disable();
        }
        return false;
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (ghost == null || BlinkModule.ghost != null || LagRangeModule.ghost != null || !Chat.inWorld() || mc.isLocalServer()) {
            return;
        }
        if (SettingsModule.hideFirstPersonSelfEsp.enabled && xyz.daikirai.compat.LegacyCamera.thirdPersonView(mc.options) == 0) {
            return;
        }
        if (caughtUp && !PlayerUtils.hasPosition()) {
            return;
        }
        Render3D.entityBox(ghost, 2, Theme.defaultTheme.getRGB(0.0), e.partialTicks);
    }
}
