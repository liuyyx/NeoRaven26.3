package xyz.daikirai.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.gui.onyx.hud.TabListData;
import xyz.daikirai.module.render.WatermarkModule;

@Mixin(PlayerTabOverlay.class)
public class MixinGuiPlayerTabOverlay implements TabListData {
    @Shadow private Component header;
    @Shadow private Component footer;

    @Override
    public Component onyx$header() {
        return header;
    }

    @Override
    public Component onyx$footer() {
        return footer;
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void onyx$replacePlayerList(GuiGraphicsExtractor graphics, int width, Scoreboard scoreboard,
                                        Objective objective, CallbackInfo ci) {
        if (WatermarkModule.replacesTablist()) {
            ci.cancel();
        }
    }
}
