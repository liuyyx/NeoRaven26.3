package xyz.daikirai.module.render;

import xyz.daikirai.client.Chat;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.util.Render3D;
import xyz.daikirai.util.RenderUtils;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.core.BlockPos;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.SubscribeEvent;

import java.awt.Color;

public class ChestESPModule extends Module {
    private ButtonSetting renderSelf;
    public static SliderSetting red, green, blue;
    public static ButtonSetting rainbow, outline, shade, disableIfOpened;

    public ChestESPModule(int key) {
        super("ChestESP", Category.render, key);
    }

    public void link() {
        renderSelf = (ButtonSetting) ModuleManager.setting(this, "Render self");
        red = (SliderSetting) ModuleManager.setting(this, "Red");
        green = (SliderSetting) ModuleManager.setting(this, "Green");
        blue = (SliderSetting) ModuleManager.setting(this, "Blue");
        rainbow = (ButtonSetting) ModuleManager.setting(this, "Rainbow");
        outline = (ButtonSetting) ModuleManager.setting(this, "Outline");
        shade = (ButtonSetting) ModuleManager.setting(this, "Shade");
        disableIfOpened = (ButtonSetting) ModuleManager.setting(this, "Disable if opened");
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        if (!Chat.inWorld()) {
            return;
        }
        int n = rainbow.isToggled() ? RenderUtils.rainbow(2L) : new Color((int) red.getInput(), (int) green.getInput(), (int) blue.getInput()).getRGB();
        if (Render3D.showSelf(renderSelf)) {
            if (shade.isToggled()) Render3D.entityBox(mc.player, 2, n, e.partialTicks);
            if (outline.isToggled()) Render3D.entityBox(mc.player, 1, n, e.partialTicks);
        }
        int cx = mc.player.chunkPosition().x();
        int cz = mc.player.chunkPosition().z();
        for (int x = cx - 4; x <= cx + 4; x++) {
            for (int z = cz - 4; z <= cz + 4; z++) {
                for (BlockEntity te : mc.level.getChunk(x, z).getBlockEntities().values()) {
                    if (te instanceof ChestBlockEntity chest) {
                        if (disableIfOpened.isToggled() && chest.getOpenNess(1.0F) > 0.0F) continue;
                        this.box(chest.getBlockPos(), n);
                    } else if (te instanceof EnderChestBlockEntity ender) {
                        if (disableIfOpened.isToggled() && ender.getOpenNess(1.0F) > 0.0F) continue;
                        this.box(ender.getBlockPos(), n);
                    }
                }
            }
        }
    }

    private void box(BlockPos pos, int n) {
        Render3D.blockBox(pos.getX(), pos.getY(), pos.getZ(), 0.0625f, 0.0f, 0.0625f, 0.9375f, 0.875f, 0.9375f, n, outline.isToggled(), shade.isToggled());
    }
}
