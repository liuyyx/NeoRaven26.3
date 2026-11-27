package xyz.daikirai.module.other;

import xyz.daikirai.compat.LegacyRegistry;

import xyz.daikirai.client.BotCheck;
import xyz.daikirai.client.Chat;
import xyz.daikirai.client.ChatCommands;
import xyz.daikirai.client.Friends;
import xyz.daikirai.client.Hypixel;
import xyz.daikirai.client.Overlay;
import xyz.daikirai.event.MotionEvent;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.script.ScriptEvents;
import xyz.daikirai.script.ScriptManager;
import xyz.daikirai.util.BlockUtils;
import xyz.daikirai.util.ItemUtils;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.util.Strings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import xyz.daikirai.compat.Blocks;
import xyz.daikirai.compat.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import xyz.daikirai.compat.MathHelper;
import net.minecraft.world.phys.Vec3;
import xyz.daikirai.compat.EntityJoinWorldEvent;
import xyz.daikirai.compat.SubscribeEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.UUID;

public class AntiCheatModule extends Module {
    public static SliderSetting flagInterval;
    public static ButtonSetting addCheatersAsEnemy, autoReport, disableOutsideMinigames, hideChatAlerts, ignoreTeammates, sendPartyChat, shouldPing;

    public enum Check {
        AutoBlock("AutoBlock", false), LegitScaffold("Legit Scaffold", false), NoSlow("NoSlow", false), Nuker("Nuker", false),
        BedNuker("Bed Nuker", false), Scaffold("Scaffold", false), AimAssist("AimAssist", true), AutoClicker("AutoClicker", true),
        Blink("Blink", true), FastMine("FastMine", true), NoFall("NoFall", true), Protocol("Protocol", true);

        public final String displayName;
        public final boolean experimental;
        ButtonSetting button;

        Check(String displayName, boolean experimental) {
            this.displayName = displayName;
            this.experimental = experimental;
        }

        public boolean enabled() {
            return this.button.isToggled();
        }
    }

    static class Tracker {
        Block belowBlock;
        int quickSwings, lastPitchTick, lastSwing, lastMoveTick, yawTicks, restTicks, sprintTicks, lastRestTicks, lastSprintTicks, lastStopUsingTick,
                lastFallingTicks, lastDeltaYTick, stillTicks, lastBreakAnim = -1, lastSneakTick, swingBlockTicks, useSprintTicks, lastHorizontalMoveTick,
                perfectSneaks, fallingTicks, scaffoldTicks, horizontalTicks;
        boolean wasUsing, wasSneaking;
        double maxHorizontal;
        final double[] motionX = new double[1], motionY = new double[1], motionZ = new double[1];
        Vec3 fallStart;

        void update(Player p) {
            int n = p.tickCount;
            this.updateMotion(p);
            below.set(MathHelper.floor_double(p.getX()), MathHelper.floor_double(p.getY() - 1.0), MathHelper.floor_double(p.getZ()));
            this.belowBlock = BlockUtils.getBlock(below);
            this.maxHorizontal = Math.max(Math.abs(this.motionX[0]), Math.abs(this.motionZ[0]));
            if (this.maxHorizontal == 0.0 && this.motionY[0] == 0.0) {
                ++this.restTicks;
            } else {
                this.restTicks = 0;
                this.lastMoveTick = n;
            }
            if (this.maxHorizontal >= 0.07) {
                ++this.horizontalTicks;
                this.lastHorizontalMoveTick = n;
            } else {
                this.horizontalTicks = 0;
            }
            if (Math.abs(this.motionY[0]) >= 0.1) {
                this.lastDeltaYTick = n;
            }
            this.fallingTicks = this.motionY[0] < 0.0 && this.belowBlock == Blocks.air ? ++this.fallingTicks : 0;
            if (p.isShiftKeyDown()) {
                this.lastSneakTick = n;
            }
            if (p.getXRot() != p.xRotO) {
                this.lastPitchTick = n;
            }
            if (!p.isUsingItem() && this.wasUsing) {
                this.lastStopUsingTick = n;
            }
            this.yawTicks = Math.abs(p.getYRot() - p.yRotO) >= 1.0f ? ++this.yawTicks : 0;
            this.swingBlockTicks = p.isSwinging() && p.isBlocking() ? ++this.swingBlockTicks : 0;
            this.sprintTicks = p.isSprinting() ? ++this.sprintTicks : 0;
            this.useSprintTicks = p.isSprinting() && p.isUsingItem() && !p.isPassenger() && !p.isInWater() ? ++this.useSprintTicks : 0;
            if (p.isSwinging() && p.getXRot() >= 65.0f && ItemUtils.isBlock(p.getMainHandItem())) {
                this.scaffoldTicks = this.horizontalTicks >= 15 ? ++this.scaffoldTicks : 0;
                if (xyz.daikirai.compat.LegacyEntity.swingProgress(p) == 1) {
                    this.perfectSneaks = !this.wasSneaking && p.isShiftKeyDown() ? ++this.perfectSneaks : 0;
                }
            } else {
                this.perfectSneaks = 0;
                this.scaffoldTicks = 0;
            }
            if (p.isSwinging() && (this.lastBreakAnim == -1 || this.lastBreakAnim == 255)) {
                if (xyz.daikirai.compat.LegacyEntity.swingProgress(p) == 0) {
                    this.quickSwings = this.lastSwing == 3 ? ++this.quickSwings : 0;
                }
            } else {
                this.quickSwings = 0;
            }
            this.stillTicks = !p.isShiftKeyDown() && !p.isSwinging() && this.maxHorizontal == 0.0 && this.motionY[0] == 0.0
                    && p.getYRot() == p.yRotO && p.getXRot() == p.xRotO ? ++this.stillTicks : 0;
        }

        void endTick(Player p) {
            this.lastRestTicks = this.restTicks;
            this.lastSprintTicks = this.sprintTicks;
            this.lastFallingTicks = this.fallingTicks;
            this.wasSneaking = p.isShiftKeyDown();
            this.lastSwing = xyz.daikirai.compat.LegacyEntity.swingProgress(p);
            this.wasUsing = p.isUsingItem();
        }

        void onBreakAnim(Player p, ClientboundBlockDestructionPacket anim) {
            this.lastBreakAnim = anim.getProgress();
            if (Check.FastMine.enabled()) {
                ClientboundBlockDestructionPacket previous = breakingPlayers.get(p.getUUID());
                if (previous != null && anim.getProgress() == 255) {
                    breakingBlocks.put(xyz.daikirai.compat.LegacyPackets.blockPos(anim), previous);
                }
                breakingPlayers.put(p.getUUID(), anim);
            }
        }

        void updateMotion(Player p) {
            this.motionX[0] = p.getX() - p.xOld;
            this.motionY[0] = p.getY() - p.yOld;
            this.motionZ[0] = p.getZ() - p.zOld;
        }
    }

    private static final BlockPos.MutableBlockPos below = new BlockPos.MutableBlockPos();
    private static final HashMap<UUID, Tracker> trackers = new HashMap<UUID, Tracker>();
    private static final HashMap<UUID, HashMap<Check, Long>> lastFlags = new HashMap<UUID, HashMap<Check, Long>>();
    private static final HashMap<UUID, ClientboundBlockDestructionPacket> breakingPlayers = new HashMap<UUID, ClientboundBlockDestructionPacket>();
    private static final HashMap<BlockPos, ClientboundBlockDestructionPacket> breakingBlocks = new HashMap<BlockPos, ClientboundBlockDestructionPacket>();
    private static final HashSet<String> reported = new HashSet<String>();
    private static String partyMessage, reportName;
    private static long lastPing;

    public AntiCheatModule(int key) {
        super("AntiCheat", Category.other, key);
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    public void link() {
        flagInterval = (SliderSetting) ModuleManager.setting(this, "Flag interval");
        addCheatersAsEnemy = (ButtonSetting) ModuleManager.setting(this, "Add cheaters as enemy");
        autoReport = (ButtonSetting) ModuleManager.setting(this, "Auto report");
        disableOutsideMinigames = (ButtonSetting) ModuleManager.setting(this, "Disable outside minigames");
        hideChatAlerts = (ButtonSetting) ModuleManager.setting(this, "Hide chat alerts");
        ignoreTeammates = (ButtonSetting) ModuleManager.setting(this, "Ignore teammates");
        sendPartyChat = (ButtonSetting) ModuleManager.setting(this, "Send party chat");
        shouldPing = (ButtonSetting) ModuleManager.setting(this, "Should ping");
        for (Check c : Check.values()) {
            if (c != Check.BedNuker) {
                c.button = (ButtonSetting) ModuleManager.setting(this, c.displayName);
            }
        }
    }

    private static void check(Player p, Tracker t) {
        Minecraft mc = mc();
        ItemStack held;
        int n = p.tickCount;
        boolean adventure = PlayerUtils.isAdventure();
        if (Check.AimAssist.enabled() && p.getXRot() > -80.0f && p.getXRot() < 80.0f && t.yawTicks >= 25 && n - t.lastPitchTick >= 25) {
            flag(p, Check.AimAssist, "&b" + t.yawTicks + " " + (n - t.lastPitchTick));
            return;
        }
        if (Check.AutoClicker.enabled() && !adventure && t.quickSwings >= 10 && mc.player.distanceToSqr(p) < 700.0
                && ((held = p.getMainHandItem()) == null || held.getItem() != Items.fishing_rod)) {
            flag(p, Check.AutoClicker, "&b" + t.quickSwings);
            return;
        }
        if (Check.AutoBlock.enabled() && t.swingBlockTicks >= 15) {
            flag(p, Check.AutoBlock, "&b" + t.swingBlockTicks);
            return;
        }
        if (Check.Blink.enabled() && !adventure && t.lastSprintTicks >= 2 && t.lastRestTicks >= 6 && t.maxHorizontal > 0.5 && t.maxHorizontal < 3.0
                && System.currentTimeMillis() - LatencyAlertsModule.lastPacket < 100L) {
            flag(p, Check.Blink, "&b" + t.lastSprintTicks + " " + t.lastRestTicks + " " + t.maxHorizontal);
            return;
        }
        if (Check.LegitScaffold.enabled() && t.perfectSneaks >= 3) {
            flag(p, Check.LegitScaffold, "&b" + t.perfectSneaks);
            return;
        }
        if (Check.NoFall.enabled()) {
            if (t.stillTicks == 10 && t.belowBlock == Blocks.air) {
                t.fallStart = new Vec3(p.getX(), p.getY(), p.getZ());
            }
            if (t.fallStart != null) {
                if (p.hurtTime != 0) {
                    t.fallStart = null;
                } else if (t.lastFallingTicks > 0 && t.lastFallingTicks < 6 && t.belowBlock != Blocks.air
                        && !ItemUtils.is(p.getMainHandItem(), Blocks.ladder.asItem())) {
                    double dx = p.getX() - t.fallStart.x;
                    double dz = p.getZ() - t.fallStart.z;
                    double h = dx * dx + dz * dz;
                    double dy = p.getY() - t.fallStart.y;
                    t.fallStart = null;
                    if (h < 144.0 && dy <= -5.0 && Hypixel.state != Hypixel.State.LOBBY && Hypixel.state != Hypixel.State.PIT
                            && Hypixel.state != Hypixel.State.REPLAY && !Hypixel.skywars(0) && Hypixel.buildBattle() == 0) {
                        flag(p, Check.NoFall, "&b" + dy + "m");
                        return;
                    }
                }
            }
        }
        if (Check.NoSlow.enabled() && t.useSprintTicks >= 11 && t.maxHorizontal >= 0.08 && n - t.lastStopUsingTick >= 35) {
            flag(p, Check.NoSlow, "&b" + t.useSprintTicks + " " + (n - t.lastStopUsingTick));
            return;
        }
        if (Check.Scaffold.enabled() && t.scaffoldTicks > 0 && n - t.lastSneakTick >= 25 && (n - t.lastDeltaYTick >= 20 || t.scaffoldTicks > 25)
                && Hypixel.buildBattle() == 0) {
            boolean air = true;
            BlockPos pos = xyz.daikirai.compat.LegacyPackets.blockPos(p).below(2);
            for (int i = 0; i < 4; ++i) {
                if (!(BlockUtils.getBlock(pos) instanceof AirBlock)) {
                    air = false;
                    break;
                }
                pos = pos.below();
            }
            if (air) {
                flag(p, Check.Scaffold, "&b" + t.scaffoldTicks + " " + (n - t.lastSneakTick));
                return;
            }
        }
        if (Check.Protocol.enabled() && Math.abs(p.getXRot()) >= 92.0f) {
            flag(p, Check.Protocol, "&bp:" + p.getXRot());
        }
    }

    @Override
    public void onPreMotion(MotionEvent e) {
        Minecraft mc = mc();
        if (!active()) {
            return;
        }
        if (partyMessage != null) {
            PlayerUtils.sendChatMessage("/pc " + partyMessage);
            partyMessage = null;
        } else if (reportName != null) {
            PlayerUtils.sendChatMessage("/report " + reportName + " cheating");
            reportName = null;
        }
        for (Player p : mc.level.players()) {
            if (ignored(p)) continue;
            Tracker t = trackers.get(p.getUUID());
            if (t == null) {
                t = new Tracker();
            }
            t.update(p);
            check(p, t);
            t.endTick(p);
            trackers.put(p.getUUID(), t);
        }
    }

    @Override
    public void onDisable() {
        trackers.clear();
        lastFlags.clear();
        breakingPlayers.clear();
        breakingBlocks.clear();
        reported.clear();
        partyMessage = null;
        reportName = null;
        lastPing = 0L;
    }

    private static boolean ignored(Player p) {
        return p == mc().player || p.deathTime != 0 || BotCheck.isBot(p, false);
    }

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent e) {
        if (e.entity == mc().player) {
            this.onDisable();
        }
    }

    private static boolean active() {
        return Chat.inWorld() && !mc().isLocalServer() && (!disableOutsideMinigames.isToggled() || Hypixel.onHypixel() && Hypixel.state != Hypixel.State.LOBBY);
    }

    @Override
    public boolean onReceivePacket(Packet packet, PacketListener handler) {
        Minecraft mc = mc();
        if (!active()) {
            return true;
        }
        Entity entity;
        if (packet instanceof ClientboundBlockDestructionPacket && (Check.AutoClicker.enabled() || Check.FastMine.enabled())
                && (entity = mc.level.getEntity(((ClientboundBlockDestructionPacket) packet).getId())) instanceof Player) {
            Tracker t = trackers.get(entity.getUUID());
            if (t != null) {
                t.onBreakAnim((Player) entity, (ClientboundBlockDestructionPacket) packet);
            }
        }
        if (packet instanceof ClientboundBlockUpdatePacket) {
            ClientboundBlockUpdatePacket p = (ClientboundBlockUpdatePacket) packet;
            if (p.getBlockState().getBlock() instanceof AirBlock) {
                BlockPos pos = xyz.daikirai.compat.LegacyPackets.blockPos(p);
                Block block = BlockUtils.getBlock(pos);
                if (block == Blocks.air || block == Blocks.bed || block == Blocks.ladder || block instanceof BushBlock || block instanceof LeavesBlock) {
                    return true;
                }
                Player breaker = null;
                ClientboundBlockDestructionPacket anim = breakingBlocks.get(pos);
                if (anim != null) {
                    Entity e = mc.level.getEntity(anim.getId());
                    if (e instanceof Player) {
                        breaker = (Player) e;
                        if (anim.getProgress() > 4 && anim.getProgress() < 10) {
                            flag(breaker, Check.FastMine, "&b" + anim.getProgress());
                        }
                    }
                    breakingBlocks.remove(anim);
                }
                if (Check.Nuker.enabled()) {
                    if (BlockUtils.exposed(pos)) {
                        return true;
                    }
                    double d = -1.0;
                    if (!(breaker != null || ModuleManager.enabled("BedAura") != null && mc.player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) <= 36.0)) {
                        for (Player other : mc.level.players()) {
                            if (ignored(other)) continue;
                            double d2 = other.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos));
                            if (d != -1.0 && !(d2 < d)) continue;
                            d = d2;
                            breaker = other;
                        }
                    }
                    if (breaker != null) {
                        flag(breaker, Check.Nuker, "&b" + xyz.daikirai.compat.LegacyRegistry.name(block) + " " + pos.getX() + "," + pos.getY() + "," + pos.getZ() + "," + Strings.round(d, 3));
                    }
                }
            }
        } else if (packet instanceof ClientboundSectionBlocksUpdatePacket && Check.Nuker.enabled()) {
            ClientboundSectionBlocksUpdatePacket p = (ClientboundSectionBlocksUpdatePacket) packet;
            java.util.List<BlockPos> changed = new java.util.ArrayList<>();
            p.runUpdates((pos, state) -> changed.add(pos));
            if (changed.size() != 2) {
                return true;
            }
            BlockPos a = changed.get(0);
            BlockPos b = changed.get(1);
            if (BlockUtils.exposed(a) || BlockUtils.exposed(b)) {
                return true;
            }
            Player breaker = null;
            for (Player other : mc.level.players()) {
                if (other == mc.player && ModuleManager.enabled("BedAura") != null && (other.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(a)) <= 36.0 || other.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(b)) <= 36.0)) {
                    break;
                }
                if (ignored(other) || other.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(a)) > 36.0 && other.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(b)) > 36.0) continue;
                breaker = other;
                break;
            }
            if (breaker != null) {
                flag(breaker, Check.BedNuker, "");
            }
        }
        return true;
    }

    private static void flag(Player p, Check check, String info) {
        Minecraft mc = mc();
        if (PlayerUtils.isFriend(p) || ignoreTeammates.isToggled() && Hypixel.sameTeam(p)) {
            return;
        }
        if (addCheatersAsEnemy.isToggled()) {
            Friends.addEnemy(p.getName().getString());
        }
        long now = System.currentTimeMillis();
        if (flagInterval.getInput() > 0.0) {
            HashMap<Check, Long> flags = lastFlags.get(p.getUUID());
            if (flags == null) {
                flags = new HashMap<Check, Long>();
            } else {
                Long last = flags.get(check);
                if (last != null && (double) Math.abs(now - last) <= flagInterval.getInput() * 1000.0) {
                    return;
                }
            }
            flags.put(check, now);
            lastFlags.put(p.getUUID(), flags);
        }
        boolean hypixel = Hypixel.onHypixel();
        String name = p.getName().getString();
        if (hypixel) {
            if (name.endsWith("§r")) {
                name = Chat.strip(p.getDisplayName().getString()).trim();
            }
            if (autoReport.isToggled() && !reported.contains(name) && !Overlay.screenOpen()) {
                reportName = name;
                reported.add(reportName);
            }
        }
        double d = mc.player.distanceTo(p);
        String s = p.getDisplayName().getString() + " &7detected for &d" + check.displayName + " " + ChatCommands.distance(d, true);
        Component text = Component.literal(Chat.color(Chat.prefix() + s));
        if (hypixel && sendPartyChat.isToggled()) {
            partyMessage = Chat.strip(text.getString());
        }
        if (!hideChatAlerts.isToggled()) {
            if (hypixel) {
                Style style = Style.EMPTY
                        .withHoverEvent(new HoverEvent.ShowText(Component.literal(Chat.color("&7/report &c" + name + " &7cheating"))))
                        .withClickEvent(new ClickEvent.RunCommand("/report " + name + " cheating"));
                text = text.copy().append(Component.literal(Chat.color(" &7[&cWDR&7]")).withStyle(style));
            }
            mc.gui.hud.getChat().addClientSystemMessage((Component) text);
        }
        if (shouldPing.isToggled() && now - lastPing > 1500L) {
            PlayerUtils.ping();
            lastPing = now;
        }
        if (ScriptManager.events != null) {
            ScriptEvents.antiCheatFlag(check.displayName, p);
        }
    }
}
