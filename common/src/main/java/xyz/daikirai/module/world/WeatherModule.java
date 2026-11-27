package xyz.daikirai.module.world;

import java.util.Random;

import net.minecraft.network.protocol.Packet;

import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public class WeatherModule extends Module {
    public static WeatherModule instance;
    public static SliderSetting time;
    public static SliderSetting lightning;
    public static ButtonSetting rain;
    public static Lightning mode = Lightning.Disabled;
    public static long savedTime = -9L;
    public static long savedRain = -1L;
    public static long lastThunder;

    private static final Random RANDOM = new Random();

    public enum Lightning {
        Disabled, Vanilla, Uncommon, Common, Frequent, Intense, Chaotic;

        public boolean shouldStrike() {
            if (this == Vanilla) {
                return RANDOM.nextInt(100000) == 0;
            }
            double d = Math.random();
            switch (this) {
                case Uncommon: return d > 0.9999;
                case Common: return d > 0.999;
                case Frequent: return d > 0.99;
                case Intense: return d > 0.9;
                case Chaotic: return d > 0.3;
                default: return false;
            }
        }
    }

    public WeatherModule(int key) {
        super("Weather", Category.world, key);
        instance = this;
        this.queueAfterDisable = true;
    }

    public void link() {
        time = (SliderSetting) ModuleManager.setting(this, "Time");
        lightning = (SliderSetting) ModuleManager.setting(this, "Lightning");
        rain = (ButtonSetting) ModuleManager.setting(this, "Rain");
    }

    public void guiUpdate() {
        mode = Lightning.values()[(int) lightning.getInput()];
    }

    public void onUpdate() {
        this.updateTime();
        this.updateRain();
        this.strike();
    }

    public void afterDisable() {
        if (!this.isEnabled()) {
            this.updateTime();
            this.updateRain();
        }
    }

    private void updateTime() {
        Minecraft mc = Minecraft.getInstance();
        if (this.isEnabled() && time.isNotDefault()) {
            if (savedTime == -9L) {
                savedTime = mc.level.getOverworldClockTime();
            }
            // 26.3 clock state is server authoritative; the display override is kept by the packet hook.
        } else if (savedTime != -9L) {
            savedTime = -9L;
        }
    }

    private void updateRain() {
        Minecraft mc = Minecraft.getInstance();
        if (this.isEnabled() && rain.isToggled()) {
            if (savedRain == -1L) {
                savedRain = mc.level.isRaining() ? 1L : 0L;
            }
            this.setRaining(true);
        } else if (savedRain != -1L) {
            this.setRaining(savedRain == 1L);
            savedRain = -1L;
        }
    }

    private void setRaining(boolean raining) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) mc.level.setRainLevel(raining ? 1.0F : 0.0F);
    }

    @SuppressWarnings("unchecked")
    private void strike() {
        Minecraft mc = Minecraft.getInstance();
        if (!lightning.isNotDefault() || mc.isPaused() || mc.player == null) {
            return;
        }
        if (!mode.shouldStrike()) return;
        long now = System.currentTimeMillis();
        if (now - lastThunder < 250L) return;
        double angle = RANDOM.nextDouble() * Math.PI * 2.0D;
        double radius = 8.0D + RANDOM.nextDouble() * 24.0D;
        double x = mc.player.getX() + Math.cos(angle) * radius;
        double z = mc.player.getZ() + Math.sin(angle) * radius;
        BlockPos pos = mc.level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(x, mc.player.getY(), z));
        if (!mc.level.canSeeSky(pos)) return;
        net.minecraft.world.entity.LightningBolt bolt = net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT.create(mc.level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
                if (bolt != null) bolt.setPos(pos.getX(), pos.getY(), pos.getZ());
        mc.level.addFreshEntity(bolt);
        lastThunder = now;
        mc.level.playLocalSound(pos.getX(), pos.getY(), pos.getZ(), net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_THUNDER,
                net.minecraft.sounds.SoundSource.WEATHER, 10.0F, 0.8F + RANDOM.nextFloat() * 0.2F, false);
    }

    @Override
    public boolean onReceivePacket(net.minecraft.network.protocol.Packet packet, net.minecraft.network.PacketListener handler) {
        if (time.isNotDefault()) {
            savedTime = ((ClientboundSetTimePacket) packet).gameTime();
            return false;
        }
        return true;
    }
}
