package xyz.daikirai.client;

import xyz.daikirai.compat.LegacyText;

import xyz.daikirai.gui.Console;
import xyz.daikirai.module.render.BedESPModule;
import xyz.daikirai.module.render.FallViewModule;
import xyz.daikirai.module.render.NametagsModule;
import xyz.daikirai.module.render.PlayerESPModule;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.util.Render3D;
import xyz.daikirai.util.Strings;
import xyz.daikirai.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import xyz.daikirai.compat.RenderLivingEvent;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.EventPriority;
import xyz.daikirai.compat.TickEvent;

public final class RenderDispatcher {
    private static final Minecraft mc = Minecraft.getInstance();

    public static boolean playerEsp() {
        return PlayerESPModule.instance != null && PlayerESPModule.instance.isEnabled()
                && (!PlayerESPModule.disableInLobby.isToggled() || Hypixel.state != Hypixel.State.LOBBY);
    }

    public static boolean nametags() {
        return NametagsModule.instance != null && NametagsModule.instance.isEnabled()
                && (!NametagsModule.instance.disableInLobby() || Hypixel.state != Hypixel.State.LOBBY);
    }

    public static boolean visible(LivingEntity e, boolean showInvis) {
        if (!showInvis && e.isInvisible()) {
            return false;
        }
        return !BotCheck.aboveSpawn(e) && Render3D.isVisible(e) && !BotCheck.isBot(e);
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        if (!Chat.inWorld()) {
            return;
        }
        float pt = e.partialTicks;
        boolean esp = playerEsp();
        boolean tags = nametags();
        boolean murder = xyz.daikirai.module.minigames.MurderMysteryModule.inGame;
        boolean track = ChatCommands.tracking != null;
        boolean beds = BedESPModule.active;
        if (tags || beds) {
            Render3D.updateCameraPos();
        }
        if (beds) {
            BedESPModule.render(pt);
        }
        if (esp && PlayerESPModule.isShader()) {
            PlayerESPModule.renderShader(pt);
        }
        if (esp || tags || murder || track) {
            Player self = null;
            for (Player p : mc.level.players()) {
                if (p == mc.player) {
                    self = p;
                    continue;
                }
                if (p.deathTime != 0) continue;
                if (esp && visible(p, PlayerESPModule.showInvis.isToggled())) {
                    PlayerESPModule.render(p, pt);
                }
                if (murder) {
                    xyz.daikirai.module.minigames.MurderMysteryModule.render(p, pt);
                }
                if (!track || !p.getName().equals(ChatCommands.tracking)) continue;
                Render3D.entityBox((Entity) p, 2, Theme.defaultTheme.getRGB(0.0), pt);
                if (esp || murder) continue;
                break;
            }
            if (self != null && xyz.daikirai.compat.LegacyCamera.thirdPersonView(mc.options) != 0 && !self.isSleeping()) {
                if (esp && PlayerESPModule.renderSelf.isToggled()) {
                    PlayerESPModule.render(self, pt);
                }
            }
        }
        BotCheck.renderWatchdog(pt);
        xyz.daikirai.module.player.ScaffoldModule.renderPlaced();
    }

    /**
     * The 3D lyrics are the only text drawn in world space, so they run after every world
     * post-process (Fog Blur composites at {@code HIGHEST}, the rest of this dispatcher at
     * {@code NORMAL}). Drawn earlier, the fog pass blurred and re-tinted the glyphs - with the fog
     * distance pulled in, they washed out to black.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderWorldLast(RenderWorldLastEvent e) {
        if (!Chat.inWorld()) {
            return;
        }
        xyz.daikirai.music.WorldLyrics.render(e.partialTicks);
    }

    @SubscribeEvent
    public void onSpecials(RenderLivingEvent.Specials.Pre<?> e) {
        if (PlayerESPModule.shaderPass || e.x == 0.0 && e.y == 0.0 && e.z == 0.0) {
            e.setCanceled(true);
        } else if (nametags() && Chat.inWorld()
                && visible(e.entity, NametagsModule.instance != null && NametagsModule.instance.showInvis())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        if (e.phase == TickEvent.Phase.START) {
            Irc.countFrame();
            Render3D.updateFrustum(e.renderTickTime);
        } else if (Chat.inWorld()) {
            xyz.daikirai.module.combat.KillAuraModule.onRenderTick();
            xyz.daikirai.module.minigames.SpeedBuildersModule.render();
            boolean visible = Overlay.canRender();
            if (visible) {
                xyz.daikirai.module.player.ScaffoldModule.renderCount();
                xyz.daikirai.module.player.Scaffold2Module.renderCount();
                xyz.daikirai.module.player.FastPlaceModule.renderCount();
                xyz.daikirai.module.player.AutoPlaceModule.renderCount();
                xyz.daikirai.module.network.BlinkModule.updateDisplayState();
                xyz.daikirai.module.network.FreezeModule.render();
                FallViewModule.render();
                if (Console.bps) {
                    xyz.daikirai.compat.LegacyText.drawString(Minecraft.getInstance().font, bps(mc.player, 2) + "bps", 20.0f, 20.0f, -1, true);
                }
            }
            InfoHud.render(visible);
        }
    }

    public static double bps(Entity e, int places) {
        double dx = e.getX() - e.xOld;
        double dz = e.getZ() - e.zOld;
        double d = Math.sqrt(dx * dx + dz * dz) * 20.0;
        return Strings.round(d, places);
    }
}
