package xyz.daikirai.module.player;

import xyz.daikirai.compat.LegacyInput;

import xyz.daikirai.client.Chat;
import xyz.daikirai.event.MotionEvent;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.util.PacketUtils;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.util.Render3D;
import xyz.daikirai.util.Theme;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.Options;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import xyz.daikirai.compat.ServerboundContainerAckPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.TickEvent;

import java.util.ArrayList;
import java.util.List;

public class FreecamModule extends Module {
    public static SliderSetting modeSetting, speed;
    public static ButtonSetting allowChatting, allowDigging, allowInteracting, allowPlacing, disableOnDamage, showArm;

    public enum Mode {
        Spoof, Freeze
    }

    public static Mode mode = Mode.Spoof;
    public static RemotePlayer camera, body;
    private static final List<ServerboundKeepAlivePacket> keepAlives = new ArrayList<ServerboundKeepAlivePacket>();
    private static final List<ServerboundContainerAckPacket> transactions = new ArrayList<ServerboundContainerAckPacket>();
    private boolean wasInvisible;
    private final double[] chunk = new double[2];

    public FreecamModule(int key) {
        super("Freecam", Category.player, key);
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    public void link() {
        modeSetting = (SliderSetting) ModuleManager.setting(this, "Mode");
        speed = (SliderSetting) ModuleManager.setting(this, "Speed");
        allowChatting = (ButtonSetting) ModuleManager.setting(this, "Allow chatting");
        allowDigging = (ButtonSetting) ModuleManager.setting(this, "Allow digging");
        allowInteracting = (ButtonSetting) ModuleManager.setting(this, "Allow interacting");
        allowPlacing = (ButtonSetting) ModuleManager.setting(this, "Allow placing");
        disableOnDamage = (ButtonSetting) ModuleManager.setting(this, "Disable on damage");
        showArm = (ButtonSetting) ModuleManager.setting(this, "Show arm");
    }

    @Override
    public void onEnable() {
        Minecraft mc = mc();
        this.wasInvisible = mc.player.isInvisible();
        mc.player.setInvisible(true);
        camera = new RemotePlayer(mc.level, xyz.daikirai.compat.LegacyPlayer.profile(mc.player));
        camera.copyPosition(mc.player);
        camera.setInvisible(true);
        body = new RemotePlayer(mc.level, xyz.daikirai.compat.LegacyPlayer.profile(mc.player));
        body.copyPosition(mc.player);
        body.setYHeadRot(mc.player.getYHeadRot());
        mc.level.addFreshEntity(camera);
        mc.level.addFreshEntity(body);
        mc.setCameraEntity(camera);
    }

    @Override
    public void onDisable() {
        Minecraft mc = mc();
        if (mc.player != null) {
            mc.player.setInvisible(this.wasInvisible);
        }
        if (camera != null) {
            mc.setCameraEntity(mc.player);
            if (mc.level != null) {
                camera.discard();
                for (int i = -1; i <= 1; ++i) {
                    for (int j = -1; j <= 1; ++j) {
                        int x = mc.player.chunkPosition().x() + i;
                        int z = mc.player.chunkPosition().z() + j;
                        
                    }
                }
            }
            camera = null;
        }
        if (body != null) {
            if (mc.player != null) {
                mc.player.setYRot(body.getYRot());
                mc.player.setXRot(body.getXRot());
            }
            if (mc.level != null) {
                body.discard();
            }
            body = null;
        }
        if (Chat.inWorld() && mode == Mode.Freeze) {
            for (ServerboundKeepAlivePacket p : keepAlives) {
                PacketUtils.sendThroughLag(p);
            }
            for (ServerboundContainerAckPacket p : transactions) {
                PacketUtils.sendThroughLag(p);
            }
        }
        keepAlives.clear();
        transactions.clear();
    }

    @Override
    public void guiUpdate() {
        mode = Mode.values()[(int) modeSetting.getInput()];
    }

    @Override
    public boolean isFreecamActive() {
        return body != null && mode == Mode.Spoof;
    }

    @Override
    public float[] getRotations(float yaw, float pitch) {
        if (!isFreecamActive()) {
            return null;
        }
        return new float[]{body.getYRot(), body.getXRot()};
    }

    @Override
    public void onPostPlayerInput() {
        if (mode == Mode.Freeze) {
            xyz.daikirai.compat.LegacyInput.setSneak(mc().player, false);
        }
    }

    @Override
    public void onPreMotion(MotionEvent e) {
        if (mode == Mode.Spoof) {
            e.sprinting = false;
            e.sneaking = false;
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = mc();
        if (e.phase != TickEvent.Phase.END || camera == null) {
            return;
        }
        if (mc.level == null || mc.gui.screen() instanceof DeathScreen) {
            this.disable();
            return;
        }
        if (disableOnDamage.isToggled() && mc.player.hurtTime > 0) {
            this.disable();
            return;
        }
        mc.player.setInvisible(true);
        
        
        double d = 0.215 * speed.getInput();
        if (!(mc.gui.screen() instanceof ChatScreen)) {
            double a;
            if (mc.options.keyUp.isDown()) {
                a = camera.getYRot() * ((float) Math.PI / 180);
                camera.setPos(camera.getX() + (-1.0 * Math.sin(a) * d), camera.getY(), camera.getZ());
                camera.setPos(camera.getX(), camera.getY(), camera.getZ() + (Math.cos(a) * d));
            }
            if (mc.options.keyDown.isDown()) {
                a = camera.getYRot() * ((float) Math.PI / 180);
                camera.setPos(camera.getX() - (-1.0 * Math.sin(a) * d), camera.getY(), camera.getZ());
                camera.setPos(camera.getX(), camera.getY(), camera.getZ() - (Math.cos(a) * d));
            }
            if (mc.options.keyLeft.isDown()) {
                a = (camera.getYRot() - 90.0f) * ((float) Math.PI / 180);
                camera.setPos(camera.getX() + (-1.0 * Math.sin(a) * d), camera.getY(), camera.getZ());
                camera.setPos(camera.getX(), camera.getY(), camera.getZ() + (Math.cos(a) * d));
            }
            if (mc.options.keyRight.isDown()) {
                a = (camera.getYRot() + 90.0f) * ((float) Math.PI / 180);
                camera.setPos(camera.getX() + (-1.0 * Math.sin(a) * d), camera.getY(), camera.getZ());
                camera.setPos(camera.getX(), camera.getY(), camera.getZ() + (Math.cos(a) * d));
            }
            if (PlayerUtils.jumpKeyDown()) {
                camera.setPos(camera.getX(), camera.getY() + (0.8 * d), camera.getZ());
            }
            if (mc.options.keyShift.isDown()) {
                camera.setPos(camera.getX(), camera.getY() - (0.8 * d), camera.getZ());
            }
        }
        int x = camera.chunkPosition().x();
        int z = camera.chunkPosition().z();
        if (this.chunk[0] != (double) x || this.chunk[1] != (double) z) {
            
        }
        this.chunk[0] = x;
        this.chunk[1] = z;
    }

    @Override
    public boolean onSendPacket(Packet<?> packet) {
        if (mode == Mode.Freeze) {
            if (packet instanceof ServerboundPlayerCommandPacket || packet instanceof ServerboundSetCarriedItemPacket || packet instanceof ServerboundClientCommandPacket
                    || packet instanceof ServerboundContainerClickPacket || packet instanceof ServerboundContainerClosePacket) {
                return false;
            }
            if (packet instanceof ServerboundKeepAlivePacket) {
                keepAlives.add((ServerboundKeepAlivePacket) packet);
                return false;
            }
            if (packet instanceof ServerboundContainerAckPacket) {
                transactions.add((ServerboundContainerAckPacket) packet);
                return false;
            }
        }
        if (packet instanceof ServerboundChatPacket && !allowChatting.isToggled()) {
            Chat.print("&cCannot send messages while using freecam!");
            return false;
        }
        if (packet instanceof ServerboundPlayerActionPacket && !allowDigging.isToggled()) {
            return false;
        }
        if (packet instanceof ServerboundInteractPacket && !allowInteracting.isToggled()) {
            return false;
        }
        if (packet instanceof ServerboundUseItemOnPacket && !allowPlacing.isToggled()) {
            return false;
        }
        return !(packet instanceof ServerboundPunchPacket) || allowDigging.isToggled() || allowInteracting.isToggled();
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        Minecraft mc = mc();
        if (!Chat.inWorld()) {
            return;
        }
        if (camera != null) {
            camera.setYRot(mc.player.getYRot());
            camera.yRotO = mc.player.yRotO;
            camera.xRotO = mc.player.xRotO;
            camera.setXRot(mc.player.getXRot());
            if (showArm.isToggled()) {
                
                
            } else {
                
                
            }
        }
        if (body != null) {
            Render3D.entityBox(body, 2, Theme.defaultTheme.getRGB(0.0), e.partialTicks);
        }
    }
}
