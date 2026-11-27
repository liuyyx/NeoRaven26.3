package xyz.daikirai.module.player;

import xyz.daikirai.compat.LegacyPlayer;
import xyz.daikirai.compat.LegacyPotions;
import xyz.daikirai.compat.LegacyInput;

import net.minecraft.core.BlockPos;

import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import xyz.daikirai.compat.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import xyz.daikirai.compat.Potion;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.core.Direction;
import xyz.daikirai.compat.MovingObjectPosition;

public class WaterBucketModule extends Module {
    public static WaterBucketModule instance;
    public static SliderSetting minimumFallDistance;
    public static ButtonSetting pickupWater, silentAim, switchToItem;
    private static long stage;
    private static long placedAt;
    private static float aimPitch;

    public WaterBucketModule(int key) {
        super("Water Bucket", Category.player, key);
        instance = this;
    }

    public void link() {
        minimumFallDistance = (SliderSetting) ModuleManager.setting(this, "Minimum fall distance");
        pickupWater = (ButtonSetting) ModuleManager.setting(this, "Pickup water");
        silentAim = (ButtonSetting) ModuleManager.setting(this, "Silent aim");
        switchToItem = (ButtonSetting) ModuleManager.setting(this, "Switch to item");
    }

    private static boolean holding(Item item) {
        ItemStack s = Minecraft.getInstance().player.getMainHandItem();
        return s != null && s.getItem() == item;
    }

    private static MovingObjectPosition target() {
        Minecraft mc = Minecraft.getInstance();
        MovingObjectPosition m = xyz.daikirai.compat.LegacyPlayer.reach(PlayerUtils.rayTraceBlocks(mc.player), mc.player.getYRot(),
                silentAim.enabled ? aimPitch : mc.player.getXRot());
        if (m != null && m.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK && m.sideHit == Direction.UP) {
            return m;
        }
        return null;
    }

    private static void use(MovingObjectPosition m) {
        Minecraft mc = Minecraft.getInstance();
        xyz.daikirai.compat.LegacyPlayer.rightClick(mc.gameMode, mc.player, mc.level, mc.player.getMainHandItem(), m.getBlockPos(), m.sideHit, m.hitVec);
        mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    private static double minFall() {
        MobEffectInstance e = xyz.daikirai.compat.LegacyPotions.get(Minecraft.getInstance().player, Potion.jump);
        return minimumFallDistance.getInput() - 1.5 + (double) (e == null ? 0 : e.getAmplifier() + 1);
    }

    @Override
    public void onPreUpdate() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) {
            return;
        }
        if (stage == 1L) {
            boolean reset = false;
            if (!xyz.daikirai.compat.LegacyPackets.onGround(mc.player)) {
                if (Math.abs(System.currentTimeMillis() - placedAt) > 500L) {
                    reset = true;
                }
            } else {
                if (pickupWater.enabled && holding(Items.bucket)) {
                    MovingObjectPosition m = target();
                    if (m != null) {
                        use(m);
                        stage = !silentAim.enabled ? 0L : 2L;
                    }
                }
                if (stage != 2L) {
                    reset = true;
                }
            }
            if (reset) {
                stage = 0L;
                aimPitch = 0.0f;
            }
            return;
        }
        if (stage == 2L) {
            stage = 0L;
            aimPitch = 0.0f;
            return;
        }
        if (stage == 0L && aimPitch != 0.0f && PlayerUtils.inLiquid()) {
            aimPitch = 0.0f;
            return;
        }
        if (!mc.player.getAbilities().flying && !mc.player.getAbilities().instabuild && !xyz.daikirai.compat.LegacyPackets.onGround(mc.player)
                && !((double) mc.player.fallDistance < minFall())) {
            int slot = waterSlot();
            if (slot != -1) {
                if (!silentAim.enabled) {
                    if (mc.player.getXRot() < 77.0f) {
                        return;
                    }
                } else if (aimPitch == 0.0f) {
                    if (PlayerUtils.heightAboveGround() > 1.0) {
                        aimPitch = xyz.daikirai.compat.LegacyInput.forward(mc.player) != 1.0f ? 90.0f : (float) (81 + (int) (3.0 * Math.random()));
                    }
                    return;
                }
                long now = System.currentTimeMillis();
                if (Math.abs(now - placedAt) >= 500L) {
                    MovingObjectPosition m = target();
                    if (m == null) {
                        return;
                    }
                    if (holding(Items.water_bucket) || switchToItem.enabled && select(slot)) {
                        placedAt = now;
                        use(m);
                        stage = 1L;
                        return;
                    }
                    aimPitch = 0.0f;
                }
                return;
            }
        }
        if (aimPitch != 0.0f) {
            stage = 0L;
            aimPitch = 0.0f;
        }
    }

    @Override
    public void onDisable() {
        stage = 0L;
        placedAt = 0L;
        aimPitch = 0.0f;
    }

    @Override
    public float[] getRotations(float yaw, float pitch) {
        if (aimPitch != 0.0f) {
            return new float[]{Minecraft.getInstance().player.getYRot(), aimPitch};
        }
        return null;
    }

    private static int waterSlot() {
        Minecraft mc = Minecraft.getInstance();
        for (int i = 0; i < 9; ++i) {
            ItemStack s = mc.player.getInventory().getItem(i);
            if (s == null || s.getItem() != Items.water_bucket) continue;
            return i;
        }
        return -1;
    }

    private static boolean select(int n) {
        if (n != -1) {
            Minecraft.getInstance().player.getInventory().setSelectedSlot(n);
            return true;
        }
        return false;
    }
}
