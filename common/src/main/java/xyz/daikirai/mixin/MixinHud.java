package xyz.daikirai.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import net.minecraft.client.gui.contextualbar.ExperienceBar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.compat.RenderGameOverlayEvent;
import xyz.daikirai.compat.RenderGameOverlayEvent.ElementType;
import xyz.daikirai.module.render.CustomGuiModule;

@Mixin(Hud.class)
abstract class MixinHud {
    @Inject(method = "extractItemHotbar", at = @At("HEAD"), cancellable = true)
    private void neoraven$hotbar(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        if (neoraven$isCanceled(ElementType.HOTBAR, delta)) {
            ci.cancel();
        }
    }

    @Inject(method = "extractEffects", at = @At("HEAD"), cancellable = true)
    private void neoraven$effects(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        if (neoraven$isCanceled(ElementType.POTION_ICONS, delta)) {
            ci.cancel();
        }
    }

    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void neoraven$crosshair(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        if (neoraven$isCanceled(ElementType.CROSSHAIRS, delta)) {
            ci.cancel();
        }
    }

    @Inject(method = "extractChat", at = @At("HEAD"), cancellable = true)
    private void neoraven$chat(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        if (neoraven$isCanceled(ElementType.CHAT, delta)) {
            ci.cancel();
        }
    }

    @Inject(method = "extractScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void neoraven$scoreboard(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        if (CustomGuiModule.replacesScoreboard()) {
            ci.cancel();
        }
    }

    @Inject(method = "extractTabList", at = @At("HEAD"), cancellable = true)
    private void neoraven$tab(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        if (neoraven$isCanceled(ElementType.PLAYER_LIST, delta)) {
            ci.cancel();
        }
    }

    @WrapOperation(method = "extractHotbarAndDecorations", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private void neoraven$barBackground(ContextualBar bar, GuiGraphicsExtractor graphics, DeltaTracker delta,
                                        Operation<Void> original, @Share("hideExperience") LocalBooleanRef hidden) {
        hidden.set(neoraven$isCanceled(ElementType.EXPERIENCE, delta));
        if (!hidden.get() || !(bar instanceof ExperienceBar)) {
            original.call(bar, graphics, delta);
        }
    }

    @WrapOperation(method = "extractHotbarAndDecorations", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private void neoraven$bar(ContextualBar bar, GuiGraphicsExtractor graphics, DeltaTracker delta,
                              Operation<Void> original, @Share("hideExperience") LocalBooleanRef hidden) {
        if (!hidden.get() || !(bar instanceof ExperienceBar)) {
            original.call(bar, graphics, delta);
        }
    }

    @WrapOperation(method = "extractHotbarAndDecorations", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractExperienceLevel(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;I)V"))
    private void neoraven$experienceLevel(GuiGraphicsExtractor graphics, Font font, int level,
                                          Operation<Void> original, @Share("hideExperience") LocalBooleanRef hidden) {
        if (!hidden.get()) {
            original.call(graphics, font, level);
        }
    }

    @Unique
    private static boolean neoraven$isCanceled(ElementType type, DeltaTracker delta) {
        return NeoRaven.mc != null && NeoRaven.EVENT_BUS.post(
                new RenderGameOverlayEvent.Pre(type, delta.getGameTimeDeltaPartialTick(false))).isCanceled();
    }
}
