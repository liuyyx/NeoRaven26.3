package xyz.daikirai.mixin;

import com.mojang.blaze3d.platform.FramerateLimitTracker;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.gui.onyx.menu.AnimatedMenu;

@Mixin(FramerateLimitTracker.class)
abstract class MixinFramerateLimitTracker {
    @Inject(method = "getFramerateLimit", at = @At("RETURN"), cancellable = true)
    private void neoraven$limitAnimatedMenu(CallbackInfoReturnable<Integer> result) {
        Minecraft mc = NeoRaven.mc;
        if (mc == null) {
            return;
        }
        if (!xyz.daikirai.compat.LegacyRender.isVisible()) {
            result.setReturnValue(20);
            return;
        }
        int limit = result.getReturnValueI();
        if (mc.level == null || mc.gui.screen() != null) {
            limit = Math.min(limit, 120);
        }
        if (mc.gui.screen() instanceof AnimatedMenu) {
            limit = Math.min(limit, AnimatedMenu.MAX_FPS);
        }
        result.setReturnValue(limit);
    }
}
