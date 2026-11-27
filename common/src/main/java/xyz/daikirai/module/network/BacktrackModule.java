package xyz.daikirai.module.network;

import xyz.daikirai.compat.LegacyRender;

import xyz.daikirai.client.BotCheck;
import xyz.daikirai.client.Chat;
import xyz.daikirai.client.Hypixel;
import xyz.daikirai.client.Overlay;
import xyz.daikirai.hook.Hooks;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.SettingsModule;
import xyz.daikirai.module.combat.AimAssistModule;
import xyz.daikirai.module.combat.AntiKnockbackModule;
import xyz.daikirai.module.combat.KillAuraModule;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.module.world.AntiBotModule;
import xyz.daikirai.util.MathUtils;
import xyz.daikirai.util.PacketUtils;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.util.Render3D;
import xyz.daikirai.util.RenderUtils;
import xyz.daikirai.util.RotationUtils;
import xyz.daikirai.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import xyz.daikirai.compat.AxisAlignedBB;
import net.minecraft.world.phys.Vec3;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.gl.GL11;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class BacktrackModule extends Module {
    public static BacktrackModule instance;
    public static SliderSetting delay, distanceMin, distanceMax, cooldown, fov;
    public static ButtonSetting disableAdventure, disableWhileChasing, flushOnDamage, ignoreTeammates, showServerPosition, onlyHittable, onlyMovement,
            weaponOnly;

    private static final TreeMap<Integer, List<Packet<?>>> held = new TreeMap<Integer, List<Packet<?>>>();
    private static final Object LOCK = new Object();
    private static int tick;
    private static volatile int delayTicks;
    public static volatile boolean holding;
    private static volatile boolean ready;
    public static volatile LivingEntity target;
    private static volatile Vec3 serverPos;
    public static volatile LivingEntity ghost;
    private static volatile Packet<?> processing;
    private static volatile long lastFlush;
    private static double minRange, maxRange, maxRangeSq, scanRangeSq;

    public BacktrackModule(int key) {
        super("Backtrack", Category.network, key);
        instance = this;
        this.lite = true;
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    public void link() {
        delay = (SliderSetting) ModuleManager.setting(this, "Delay");
        distanceMin = (SliderSetting) ModuleManager.setting(this, "Distance (min)");
        distanceMax = (SliderSetting) ModuleManager.setting(this, "Distance (max)");
        cooldown = (SliderSetting) ModuleManager.setting(this, "Cooldown");
        fov = (SliderSetting) ModuleManager.setting(this, "FOV");
        disableAdventure = (ButtonSetting) ModuleManager.setting(this, "Disable adventure");
        disableWhileChasing = (ButtonSetting) ModuleManager.setting(this, "Disable while chasing");
        flushOnDamage = (ButtonSetting) ModuleManager.setting(this, "Flush on damage");
        ignoreTeammates = (ButtonSetting) ModuleManager.setting(this, "Ignore teammates");
        showServerPosition = (ButtonSetting) ModuleManager.setting(this, "Show server position");
        onlyHittable = (ButtonSetting) ModuleManager.setting(this, "Only hittable");
        onlyMovement = (ButtonSetting) ModuleManager.setting(this, "Only movement");
        weaponOnly = (ButtonSetting) ModuleManager.setting(this, "Weapon only");
        guiUpdate();
    }

    @Override
    public Entity getTarget() {
        return target;
    }

    private static boolean canStart() {
        if (FreezeModule.frozen || AntiKnockbackModule.delayUntil.get() != 0L) {
            return false;
        }
        return !cooldown.isNotDefault() || (double) Math.abs(System.currentTimeMillis() - lastFlush) > cooldown.getInput() * 1000.0 - 20.0;
    }

    private static void start() {
        delayTicks = Math.max(1, (int) delay.getInput() / 50);
        updateServerPos();
        holding = true;
        if (showServerPosition.isToggled()) {
            makeGhost(target);
        }
    }

    @Override
    public void onDisable() {
        flush();
    }

    @Override
    public String getInfo() {
        return delay.getDisplay(false);
    }

    private static boolean passesThrough(Packet<?> packet) {
        return packet instanceof ClientboundSystemChatPacket || packet instanceof ClientboundSetHealthPacket || packet instanceof ClientboundMoveEntityPacket.Rot
                || packet instanceof ClientboundEntityEventPacket || packet instanceof ClientboundSectionBlocksUpdatePacket || packet instanceof ClientboundBlockUpdatePacket
                || packet instanceof ClientboundSoundPacket || packet instanceof ClientboundLevelParticlesPacket || packet instanceof ClientboundSetObjectivePacket
                || packet instanceof ClientboundSetScorePacket || packet instanceof ClientboundSetDisplayObjectivePacket || packet instanceof ClientboundSetPlayerTeamPacket;
    }

    public static void flush() {
        ArrayList<Packet<?>> list = null;
        synchronized (LOCK) {
            if (!held.isEmpty()) {
                int n = held.size();
                for (List<Packet<?>> packets : held.values()) {
                    if (packets.isEmpty()) continue;
                    if (list == null) {
                        list = new ArrayList<Packet<?>>();
                    }
                    list.addAll(packets);
                    packets.clear();
                }
                if (held.size() > n) {
                    Chat.print(MathUtils.timeDigits() + " &cbacktrack e1 t=" + tick + " s1=" + n + " s2= " + held.size());
                }
                for (Map.Entry<Integer, List<Packet<?>>> entry : held.entrySet()) {
                    List<Packet<?>> packets = entry.getValue();
                    if (packets.isEmpty()) continue;
                    Packet<?> packet = packets.get(0);
                    Chat.print(MathUtils.timeDigits() + " &cbacktrack e2 t=" + tick + " s=" + held.size() + " p=" + packets.size() + " f=" + packet.getClass().getSimpleName());
                }
                held.clear();
            }
            reset();
        }
        if (list != null) {
            process(list);
        }
    }

    private static boolean valid(LivingEntity e) {
        if (onlyHittable.isToggled() && (double) e.hurtTime > SettingsModule.hittableHurtTime.getInput()) {
            return false;
        }
        return !disableWhileChasing.isToggled() || !PlayerUtils.awayFromPlayer(e);
    }

    @Override
    public void guiUpdate() {
        SliderSetting.order(distanceMin, distanceMax);
        minRange = distanceMin.getInput();
        maxRange = distanceMax.getInput();
        double d = maxRange + 1.2;
        double d2 = maxRange + 2.5;
        maxRangeSq = d * d;
        scanRangeSq = d2 * d2;
    }

    private static void reset() {
        ready = false;
        holding = false;
        ghost = null;
        target = null;
        tick = 0;
        lastFlush = System.currentTimeMillis();
    }

    private static boolean targetValid() {
        Minecraft mc = mc();
        if (!Chat.inWorld() || mc.isLocalServer()) {
            return false;
        }
        if (!(target != null && mc.level.getEntity(target.getId()) != null) || target.deathTime != 0) {
            return false;
        }
        if (mc.gui.screen() != null && !Overlay.ownScreen()) {
            return false;
        }
        if (mc.player.getAbilities().mayfly || disableAdventure.isToggled() && PlayerUtils.isAdventure()) {
            return false;
        }
        return !weaponOnly.isToggled() || PlayerUtils.holdingWeapon();
    }

    private static void updateServerPos() {
        serverPos = target.position();
    }

    @Override
    public boolean onReceivePacket(Packet packet, PacketListener handler) {
        Minecraft mc = mc();
        try {
            if (packet == processing || packet == PacketUtils.reprocessing) {
                return true;
            }
            if (!(handler instanceof ClientGamePacketListener) || !Chat.inWorld()) {
                if (holding) {
                    synchronized (LOCK) {
                        held.clear();
                        reset();
                    }
                }
                return true;
            }
            check:
            {
                if (holding) {
                    boolean flush = packet instanceof ClientboundPlayerPositionPacket || packet instanceof ClientboundDisconnectPacket;
                    if (!flush && flushOnDamage.isToggled() && packet instanceof ClientboundSetEntityMotionPacket
                            && xyz.daikirai.compat.LegacyPackets.id((ClientboundSetEntityMotionPacket) packet) == xyz.daikirai.compat.LegacyPackets.id(mc.player)) {
                        flush = true;
                    }
                    if (!flush) break check;
                    flush();
                    return true;
                }
                if (!ready) {
                    return true;
                }
            }
            Vec3 pos = serverPos;
            double x = pos.x;
            double y = pos.y;
            double z = pos.z;
            boolean moves = false;
            boolean teleport = false;
            if (packet instanceof ClientboundMoveEntityPacket.Pos || packet instanceof ClientboundMoveEntityPacket.PosRot) {
                ClientboundMoveEntityPacket p = (ClientboundMoveEntityPacket) packet;
                Entity entity = p.getEntity(mc.level);
                if (entity != null && target != null && xyz.daikirai.compat.LegacyPackets.id(entity) == xyz.daikirai.compat.LegacyPackets.id(target)) {
                    moves = true;
                    x = entity.getX();
                    y = entity.getY();
                    z = entity.getZ();
                }
            } else if (packet instanceof ClientboundTeleportEntityPacket) {
                ClientboundTeleportEntityPacket p = (ClientboundTeleportEntityPacket) packet;
                if (target != null && xyz.daikirai.compat.LegacyPackets.id(p) == xyz.daikirai.compat.LegacyPackets.id(target)) {
                    teleport = true;
                    moves = true;
                    x = p.change().position().x;
                    y = p.change().position().y;
                    z = p.change().position().z;
                }
            }
            if (moves) {
                boolean flush = true;
                double distSq = mc.player.distanceToSqr(x, y, z);
                AxisAlignedBB box;
                AxisAlignedBB newBox;
                float[] rot;
                if (distSq <= maxRangeSq && !PlayerUtils.rayHits(target, newBox = (box = AxisAlignedBB.from(target.getBoundingBox())).offset(x - target.getX(), y - target.getY(), z - target.getZ()),
                        (rot = RotationUtils.toBox(target, newBox))[0], rot[1], minRange)) {
                    boolean inRange = PlayerUtils.rayHits(target, newBox, rot[0], rot[1], maxRange);
                    if (inRange) {
                        AxisAlignedBB oldBox = box.offset(pos.x - target.getX(), pos.y - target.getY(), pos.z - target.getZ());
                        float[] oldRot = RotationUtils.toBox(target, oldBox);
                        double newDist = PlayerUtils.rayDistanceSq(target, newBox, rot[0], rot[1], maxRange);
                        double oldDist = PlayerUtils.rayDistanceSq(target, oldBox, oldRot[0], oldRot[1], maxRange + 2.0);
                        if (oldDist >= 0.0 && newDist > oldDist && (!teleport || newDist - oldDist < 64.0)) {
                            if (!holding && canStart()) {
                                start();
                            }
                            serverPos = new Vec3(x, y, z);
                            LivingEntity g = ghost;
                            if (g instanceof RemotePlayer) {
                                g.setPos(x, y, z);g.setYRot(0.0f);g.setXRot(0.0f);
                            }
                            flush = false;
                        }
                    }
                }
                if (holding && flush) {
                    flush();
                    return true;
                }
            }
            if (holding && !(onlyMovement.isToggled() ? !moves : passesThrough(packet))) {
                hold(packet);
                return false;
            }
            return true;
        } catch (Throwable throwable) {
            Chat.print(MathUtils.timeDigits() + " &cbacktrack e3 " + throwable.getClass().getSimpleName());
            return true;
        }
    }

    private static void hold(Packet<?> packet) {
        synchronized (LOCK) {
            int n = tick + delayTicks;
            List<Packet<?>> list = held.computeIfAbsent(n, k -> new ArrayList<Packet<?>>());
            list.add(packet);
        }
    }

    private static void process(List<Packet<?>> list) {
        if (list.isEmpty()) {
            return;
        }
        for (Packet<?> packet : list) {
            try {
                processing = packet;
                PacketUtils.reprocessing = processing;
                Hooks.onReceive(packet, xyz.daikirai.compat.LegacyPackets.networkManager(mc().getConnection()));
            } catch (Throwable throwable) {
                Chat.print(MathUtils.timeDigits() + " &cbacktrack e4 " + packet.getClass().getSimpleName() + " " + throwable.getClass().getSimpleName());
            } finally {
                processing = null;
                PacketUtils.reprocessing = null;
            }
        }
    }

    private static void releaseDue() {
        ArrayList<Packet<?>> list = null;
        synchronized (LOCK) {
            if (!held.isEmpty()) {
                Map.Entry<Integer, List<Packet<?>>> entry;
                Iterator<Map.Entry<Integer, List<Packet<?>>>> it = held.entrySet().iterator();
                while (it.hasNext() && tick >= (entry = it.next()).getKey()) {
                    List<Packet<?>> packets = entry.getValue();
                    if (!packets.isEmpty()) {
                        if (list == null) {
                            list = new ArrayList<Packet<?>>();
                        }
                        list.addAll(packets);
                        packets.clear();
                    }
                    it.remove();
                }
            }
            ++tick;
        }
        if (list != null) {
            process(list);
        }
    }

    @Override
    public void guiButtonToggled(ButtonSetting b) {
        if (b == onlyMovement) {
            flush();
        } else if (b == showServerPosition) {
            if (!b.isToggled()) {
                ghost = null;
            } else if (holding) {
                makeGhost(target);
            }
        }
    }

    private static void renderGhost(LivingEntity e, float partialTicks) {
        EntityRenderDispatcher rm = mc().getEntityRenderDispatcher();
        double lx = e.xOld;
        double ly = e.yOld;
        double lz = e.zOld;
        double x = lx + (e.getX() - lx) * (double) partialTicks - xyz.daikirai.compat.LegacyRender.viewX(rm);
        double y = ly + (e.getY() - ly) * (double) partialTicks - xyz.daikirai.compat.LegacyRender.viewY(rm);
        double z = lz + (e.getZ() - lz) * (double) partialTicks - xyz.daikirai.compat.LegacyRender.viewZ(rm);
        AxisAlignedBB bb = xyz.daikirai.compat.AxisAlignedBB.from(e.getBoundingBox().inflate(0.1, 0.1, 0.1));
        AxisAlignedBB box = new AxisAlignedBB(bb.minX - e.getX() + x, bb.minY - e.getY() + y, bb.minZ - e.getZ() + z, bb.maxX - e.getX() + x, bb.maxY - e.getY() + y, bb.maxZ - e.getZ() + z);
        GL11.glBlendFunc(770, 771);
        GL11.glEnable(3042);
        GL11.glDisable(3553);
        int n = Theme.defaultTheme.getRGB(0.0);
        float r = (float) (n >> 16 & 0xFF) / 255.0f;
        float g = (float) (n >> 8 & 0xFF) / 255.0f;
        float b = (float) (n & 0xFF) / 255.0f;
        Render3D.filledBox(box, r, g, b, 0.37f);
        RenderUtils.resetColor();
        GL11.glEnable(3553);
        GL11.glDisable(3042);
    }

    private static LivingEntity findTarget() {
        Minecraft mc = mc();
        if (KillAuraModule.hasTarget() && KillAuraModule.target.living && valid((LivingEntity) KillAuraModule.target.entity)) {
            return (LivingEntity) KillAuraModule.target.entity;
        }
        if (AimAssistModule.target != null && valid(AimAssistModule.target)) {
            return AimAssistModule.target;
        }
        double half = fov.getInput() / 2.0;
        double best = 999.0;
        Player found = null;
        for (Player p : mc.level.players()) {
            if (p == mc.player || p.deathTime != 0) continue;
            if (!valid(p)) continue;
            if (AntiBotModule.ignored(p)) continue;
            double d = mc.player.distanceToSqr(p);
            if (d > scanRangeSq) continue;
            double yaw = RotationUtils.absYawDifference(p, false);
            if (yaw > half) continue;
            if (PlayerUtils.isFriend(p)) continue;
            if (BotCheck.isBot(p)) continue;
            if (ignoreTeammates.isToggled() && Hypixel.sameTeam(p)) continue;
            if (best != 999.0 && !(yaw < best)) continue;
            best = yaw;
            found = p;
        }
        return found;
    }

    private static void makeGhost(LivingEntity e) {
        Minecraft mc = mc();
        RemotePlayer copy = new RemotePlayer(mc.level, xyz.daikirai.compat.LegacyPlayer.profile(mc.player));
        copy.copyPosition(e);
        Vec3 pos = serverPos;
        copy.setPos(pos.x, pos.y, pos.z);
        copy.setPos(pos.x, pos.y, pos.z);copy.setYRot(e.getYRot());copy.setXRot(e.getXRot());
        ghost = copy;
    }

    @Override
    public void onUpdate() {
        LivingEntity e = findTarget();
        if (holding) {
            if (e != target || !targetValid()) {
                flush();
                return;
            }
            LivingEntity g = ghost;
            if (g instanceof RemotePlayer) {
                g.xOld = g.xOld = g.getX();
                g.yOld = g.yOld = g.getY();
                g.zOld = g.zOld = g.getZ();
                g.tick();
            }
            releaseDue();
        } else {
            if (e != null) {
                target = e;
                updateServerPos();
            }
            ready = target != null && targetValid();
        }
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        if (!Chat.inWorld()) {
            return;
        }
        LivingEntity g = ghost;
        if (g == null) {
            return;
        }
        renderGhost(g, e.partialTicks);
    }
}
