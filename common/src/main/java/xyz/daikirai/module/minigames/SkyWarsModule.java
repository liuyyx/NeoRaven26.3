package xyz.daikirai.module.minigames;

import xyz.daikirai.compat.LegacyRender;
import xyz.daikirai.compat.LegacyText;

import xyz.daikirai.client.BotCheck;
import xyz.daikirai.client.Chat;
import xyz.daikirai.client.ChatCommands;
import xyz.daikirai.client.Hypixel;
import xyz.daikirai.client.InfoHud;
import xyz.daikirai.client.Overlay;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.util.Render3D;
import xyz.daikirai.util.RenderUtils;
import xyz.daikirai.util.Strings;
import xyz.daikirai.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.multiplayer.PlayerInfo;
import xyz.daikirai.compat.gl.LegacyGL;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import xyz.daikirai.compat.ClientChatReceivedEvent;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.EntityJoinWorldEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.TickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class SkyWarsModule extends Module {
    public static SliderSetting closestEnemy;
    public static ButtonSetting strengthIndicator, timeWarpPearl;

    private static boolean inGame;
    private static List<InfoHud.Line> enemies;
    public static final HashMap<String, Long> strength = new HashMap<String, Long>();
    private static final HashMap<RemotePlayer, Long> ghosts = new HashMap<RemotePlayer, Long>();
    public static long pearlAt;
    private static long countdownAt;
    private static final String TIME_WARP = "§b§l";

    public SkyWarsModule(int key) {
        super("Sky Wars", Category.minigames, key);
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    public void link() {
        closestEnemy = (SliderSetting) ModuleManager.setting(this, "Closest enemy");
        strengthIndicator = (ButtonSetting) ModuleManager.setting(this, "Strength indicator");
        timeWarpPearl = (ButtonSetting) ModuleManager.setting(this, "Time warp pearl");
    }

    @Override
    public void onDisable() {
        reset();
        enemies = null;
    }

    @Override
    public void onEnable() {
        enemies = new ArrayList<InfoHud.Line>((int) closestEnemy.getMax());
    }

    private static int byDistance(Player a, Player b) {
        return Double.compare(a.distanceToSqr(mc().player), b.distanceToSqr(mc().player));
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        Minecraft mc = mc();
        if (!Chat.inWorld()) {
            return;
        }
        if (strengthIndicator.isToggled() && !strength.isEmpty()) {
            for (Player p : mc.level.players()) {
                if (p == mc.player || p.deathTime != 0) continue;
                Long until = strength.get(p.getName());
                if (until == null) continue;
                long left = until - System.currentTimeMillis();
                if (left <= 0L) {
                    strength.remove(p.getName());
                    continue;
                }
                int alpha = left > 150L ? 112 : (int) ((double) left / 150.0 * 112.0);
                Render3D.shadedBox(p, RenderUtils.withAlpha(Theme.FLARE.first.getRGB(), alpha), e.partialTicks);
            }
        }
        if (timeWarpPearl.isToggled() && !ghosts.isEmpty()) {
            Iterator<Map.Entry<RemotePlayer, Long>> it = ghosts.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<RemotePlayer, Long> entry = it.next();
                long until = entry.getValue();
                long left = until - System.currentTimeMillis();
                if (left <= 0L) {
                    it.remove();
                    continue;
                }
                double d = left > 150L ? 1.0 : (double) left / 150.0;
                int alpha = (int) (112.0 * d);
                int textAlpha = (int) (255.0 * d);
                RemotePlayer ghost = entry.getKey();
                Render3D.shadedBox(ghost, RenderUtils.withAlpha(13082111, alpha), e.partialTicks);
                this.renderTimer(ghost, until, RenderUtils.withAlpha(-1, RenderUtils.clampAlpha(textAlpha)), e.partialTicks);
            }
        }
    }

    private static void reset() {
        strength.clear();
        countdownAt = 0L;
        pearlAt = 0L;
        ghosts.clear();
        if (enemies != null) {
            enemies.clear();
        }
    }

    public static void onSetback() {
        if (System.currentTimeMillis() - pearlAt < 7000L) {
            addGhost(mc().player);
            countdownAt = System.currentTimeMillis();
        }
        pearlAt = 0L;
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        Minecraft mc = mc();
        if (!inGame || e.phase == TickEvent.Phase.START || !Overlay.canRender()) {
            return;
        }
        if (enemies != null) {
            for (InfoHud.Line line : enemies) {
                InfoHud.add(line);
            }
        }
        if (countdownAt != 0L) {
            long now = System.currentTimeMillis();
            long elapsed = now - countdownAt;
            long left = 3000L - elapsed;
            if (left <= 0L) {
                countdownAt = 0L;
                return;
            }
            int alpha = elapsed < 125L ? (int) ((float) elapsed / 125.0f * 240.0f) : (left < 125L ? (int) ((float) left / 125.0f * 240.0f) : 240);
            if (alpha <= 0) {
                return;
            }
            String s = Strings.round((double) left / 1000.0, 1) + "s";
            float half = (float) xyz.daikirai.compat.LegacyText.getStringWidth(Minecraft.getInstance().font, s) / 2.0f - 0.5f;
            float x = (float) RenderUtils.scaledWidth / 2.0f - half;
            float y = (float) RenderUtils.scaledHeight / 2.0f - 11.0f;
            LegacyGL.enableBlend();
            LegacyGL.tryBlendFuncSeparate(770, 771, 1, 0);
            xyz.daikirai.compat.LegacyText.drawString(Minecraft.getInstance().font, s, x, y, RenderUtils.withAlpha(13082111, RenderUtils.clampAlpha(alpha)), true);
            LegacyGL.disableBlend();
        }
    }

    @Override
    public void onChat(ClientChatReceivedEvent e, String s) {
        if (!inGame) {
            return;
        }
        if (s.endsWith(".")) {
            HashSet<String> names = new HashSet<String>();
            for (PlayerInfo info : tabList()) {
                names.add(xyz.daikirai.compat.LegacyProfile.name(info.getProfile()));
            }
            String[] words = s.split(" ");
            if (words.length > 2) {
                for (int i = words.length - 1; i >= 1; --i) {
                    String w = words[i];
                    if (w.endsWith(".")) {
                        w = w.replace(".", "");
                    } else if (w.endsWith("'s")) {
                        w = w.replace("'s", "");
                    }
                    if (!names.contains(w)) continue;
                    long l = Hypixel.skywars(3) ? 5000L : 2000L;
                    strength.put(w, System.currentTimeMillis() + l);
                    break;
                }
            }
        }
    }

    private static List<PlayerInfo> tabList() {
        Minecraft mc = mc();
        if (mc.getConnection() == null) {
            return new ArrayList<PlayerInfo>();
        }
        ArrayList<PlayerInfo> list = new ArrayList<PlayerInfo>(mc.getConnection().getOnlinePlayers());
        HashSet<PlayerInfo> set = new HashSet<PlayerInfo>(list);
        list.clear();
        list.addAll(set);
        list.remove(mc.getConnection().getPlayerInfo(mc.player.getUUID()));
        return list;
    }

    @Override
    public void onPearlThrown(ItemStack stack) {
        if (timeWarpPearl.isToggled() && stack.getDisplayName().getString().startsWith(TIME_WARP)) {
            pearlAt = System.currentTimeMillis();
        }
    }

    private static void addGhost(Player p) {
        RemotePlayer ghost = new RemotePlayer(mc().level, p.getGameProfile());
        ghost.setId(-170);
        ghost.copyPosition(p);
        ghosts.put(ghost, System.currentTimeMillis() + 3000L);
    }

    @Override
    public void onUpdate() {
        Minecraft mc = mc();
        inGame = Hypixel.skywars(2);
        if (!inGame) {
            return;
        }
        if (mc.player.tickCount % 3 == 0) {
            HashSet<Integer> ids = new HashSet<Integer>();
            ArrayList<Player> list = new ArrayList<Player>();
            for (Player p : mc.level.players()) {
                if (p == mc.player || p.deathTime != 0 || Hypixel.info(p) == null) continue;
                if (!ids.add(xyz.daikirai.compat.LegacyPackets.id(p))) continue;
                if (Hypixel.sameTeam(p)) continue;
                if (BotCheck.isBot(p, false)) continue;
                list.add(p);
            }
            enemies.clear();
            if (!list.isEmpty()) {
                list.sort(SkyWarsModule::byDistance);
                int n = Math.min((int) closestEnemy.getInput(), list.size());
                for (int i = 0; i < n; ++i) {
                    Player p = list.get(i);
                    double d = p.distanceTo(mc.player);
                    enemies.add(InfoHud.line(p.getDisplayName().getString(), ChatCommands.distance(d, false), p.getMainHandItem()));
                }
            }
        }
    }

    private void renderTimer(RemotePlayer ghost, long until, int color, float partialTicks) {
        Minecraft mc = mc();
        long left = until - System.currentTimeMillis();
        double d = Math.max(0.0, (double) left / 1000.0);
        String s = Strings.round(d, 1) + "s";
        EntityRenderDispatcher rm = mc.getEntityRenderDispatcher();
        double x = ghost.xOld + (ghost.getX() - ghost.xOld) * (double) partialTicks - xyz.daikirai.compat.LegacyRender.viewX(rm);
        double y = ghost.yOld + (ghost.getY() - ghost.yOld) * (double) partialTicks + (double) ghost.getBbHeight() * 0.6 - xyz.daikirai.compat.LegacyRender.viewY(rm);
        double z = ghost.zOld + (ghost.getZ() - ghost.zOld) * (double) partialTicks - xyz.daikirai.compat.LegacyRender.viewZ(rm);
        LegacyGL.pushMatrix();
        LegacyGL.translate(x, y, z);
        LegacyGL.rotate(-xyz.daikirai.compat.LegacyRender.viewYaw(rm), 0.0f, 1.0f, 0.0f);
        LegacyGL.rotate(xyz.daikirai.compat.LegacyRender.viewPitch(rm), 1.0f, 0.0f, 0.0f);
        double dist = mc.player.distanceToSqr(ghost);
        float scale = (float) Math.min(0.025 * (1.0 + dist / 500.0), 0.1);
        LegacyGL.scale(-scale, -scale, scale);
        LegacyGL.depthMask(false);
        LegacyGL.disableDepth();
        LegacyGL.enableBlend();
        LegacyGL.blendFunc(770, 771);
        int w = xyz.daikirai.compat.LegacyText.getStringWidth(Minecraft.getInstance().font, s);
        xyz.daikirai.compat.LegacyText.drawString(Minecraft.getInstance().font, s, (float) (-w / 2), -4.0f, color, true);
        LegacyGL.disableBlend();
        LegacyGL.enableDepth();
        LegacyGL.depthMask(true);
        RenderUtils.resetColor();
        LegacyGL.popMatrix();
    }

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent e) {
        if (e.entity == mc().player) {
            reset();
        }
    }
}
