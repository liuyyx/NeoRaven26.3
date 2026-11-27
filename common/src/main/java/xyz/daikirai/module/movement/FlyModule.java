package xyz.daikirai.module.movement;

import xyz.daikirai.compat.LegacyText;

import net.minecraft.world.phys.Vec3;

import xyz.daikirai.util.MoveUtils;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.client.Overlay;
import xyz.daikirai.client.RenderDispatcher;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.render.WatermarkModule;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.util.RenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.TickEvent;

import java.awt.Color;

public class FlyModule extends Module {
    public static FlyModule instance;
    public static SliderSetting mode, horizontalSpeed, verticalSpeed;
    public static ButtonSetting showBps, stopMotion;

    public enum Mode {
        VANILLA, FAST
    }

    public static Mode current = Mode.VANILLA;
    private boolean wasFlying;
    private final float baseSpeed = 0.05f;

    public FlyModule(int key) {
        super("Fly", Category.movement, key);
        instance = this;
    }

    public void link() {
        mode = (SliderSetting) ModuleManager.setting(this, "Fly");
        horizontalSpeed = (SliderSetting) ModuleManager.setting(this, "Horizontal speed");
        verticalSpeed = (SliderSetting) ModuleManager.setting(this, "Vertical speed");
        showBps = (ButtonSetting) ModuleManager.setting(this, "Show BPS");
        stopMotion = (ButtonSetting) ModuleManager.setting(this, "Stop motion");
    }

    @Override
    public void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        mc.player.getAbilities().flying = mc.player.getAbilities().mayfly ? this.wasFlying : false;
        this.wasFlying = false;
        if (current == Mode.VANILLA) {
            mc.player.getAbilities().setFlyingSpeed(this.baseSpeed);
        }
        if (stopMotion.enabled) {
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, 0.0));
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, 0.0, mc.player.getDeltaMovement().z));
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(0.0, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        if (!showBps.enabled || e.phase != TickEvent.Phase.END || !Overlay.canRender()) {
            return;
        }
        // The watermark island shows the same number while it is on; drawing both looked like a
        // duplicate. With Watermark off (or its "Fly bps" switch off) the crosshair readout stays.
        if (WatermarkModule.islandOwnsFlyBps()) {
            return;
        }
        drawBps();
    }

    public boolean showBps() {
        return showBps != null && showBps.isToggled();
    }

    public static void drawBps() {
        Minecraft mc = Minecraft.getInstance();
        double d = RenderDispatcher.bps(xyz.daikirai.module.player.FreecamModule.camera == null ? mc.player : xyz.daikirai.module.player.FreecamModule.camera, 2);
        int color;
        if (d < 10.0) {
            color = Color.green.getRGB();
        } else if (d < 30.0) {
            color = Color.yellow.getRGB();
        } else if (d < 60.0) {
            color = Color.orange.getRGB();
        } else if (d < 160.0) {
            color = Color.red.getRGB();
        } else {
            color = Color.black.getRGB();
        }
        String s = d + "bps";
        int x = RenderUtils.scaledWidth / 2 - xyz.daikirai.compat.LegacyText.getStringWidth(Minecraft.getInstance().font, s) / 2;
        int y = RenderUtils.scaledHeight / 2 + 12;
        xyz.daikirai.compat.LegacyText.drawString(Minecraft.getInstance().font, s, (float) x, (float) y, color, false);
    }

    @Override
    public void onEnable() {
        if (xyz.daikirai.module.player.FreecamModule.camera != null) {
            xyz.daikirai.client.Chat.print("&cCannot enable while using Freecam!");
            this.disable();
            return;
        }
        this.wasFlying = Minecraft.getInstance().player.getAbilities().flying;
    }

    @Override
    public void guiUpdate() {
        current = Mode.values()[(int) mode.getInput()];
    }

    @Override
    public void onUpdate() {
        Minecraft mc = Minecraft.getInstance();
        switch (current) {
            case VANILLA:
                mc.player.getAbilities().setFlyingSpeed((float) ((double) this.baseSpeed * horizontalSpeed.getInput()));
                mc.player.getAbilities().flying = true;
                break;
            case FAST:
                mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, 0.0, mc.player.getDeltaMovement().z));
                if (mc.options.keyJump.isDown()) {
                    mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y + (0.5 * verticalSpeed.getInput()), mc.player.getDeltaMovement().z));
                }
                if (mc.options.keyShift.isDown()) {
                    mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y - (0.5 * verticalSpeed.getInput()), mc.player.getDeltaMovement().z));
                }
                if (PlayerUtils.isMoving()) {
                    MoveUtils.strafe(0.7 * horizontalSpeed.getInput());
                    break;
                }
                mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, 0.0));
                mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(0.0, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
        }
    }
}
