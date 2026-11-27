package xyz.daikirai.mixin;

import xyz.daikirai.compat.LegacyWorld;

import net.minecraft.network.protocol.Packet;

import xyz.daikirai.hook.Hooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import xyz.daikirai.compat.NeoRavenScreen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import xyz.daikirai.compat.MovingObjectPosition;
import xyz.daikirai.compat.MovingObjectPosition.MovingObjectType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.daikirai.compat.Display;
import xyz.daikirai.gui.onyx.render.GuiFont;
import xyz.daikirai.gui.onyx.render.GuiOpenAnimation;
import xyz.daikirai.via.ViaOffhand;
import xyz.daikirai.via.ViaCompatibility;

import java.io.IOException;

@Mixin(Minecraft.class)
public class MixinMinecraft {
    /** Frame rate used while the window is unfocused or minimized. */
    private static final int HIDDEN_FPS = 20;


    @Inject(method = "runTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;updateEntities()V"))
    private void onyx$pollOffhandSwap(CallbackInfo ci) {
        ViaOffhand.pollSwap((Minecraft) (Object) this);
    }

    @Inject(method = "clickMouse", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;attackEntity(Lnet/minecraft/entity/player/Player;Lnet/minecraft/entity/Entity;)V",
            shift = At.Shift.AFTER))
    private void onyx$flushViaAttackSwing(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        ViaCompatibility.flushAttackSwing(mc.player.connection.getConnection());
    }

    @Inject(method = "rightClickMouse", at = @At("TAIL"))
    private void onyx$useOffhand(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        MovingObjectPosition hit = xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult);
        boolean untargeted = hit == null || hit.typeOfHit == MovingObjectType.MISS
                || (hit.typeOfHit == MovingObjectType.BLOCK && LegacyWorld.isAir(mc.level, hit.getBlockPos()));
        if (untargeted && mc.player.getMainHandItem() == null) {
            ViaOffhand.useFallback(mc);
        }
    }

    @Redirect(method = "rightClickMouse", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;sendUseItem(Lnet/minecraft/entity/player/Player;Lnet/minecraft/world/Level;Lnet/minecraft/item/ItemStack;)Z"))
    private boolean onyx$useItemAfterTarget(MultiPlayerGameMode controller, Player player, Level world, ItemStack main) {
        if (player instanceof LocalPlayer && ViaOffhand.supports((LocalPlayer) player) && !controller.isSpectator()) {
            Minecraft mc = (Minecraft) (Object) this;
            if (ViaOffhand.hasLocalSwordPose((LocalPlayer) player, main)) {
                if (ViaOffhand.useFallback(mc)) {
                    ViaOffhand.clearSwordPose();
                } else {
                    ViaOffhand.beginSwordPose((LocalPlayer) player, main);
                }
                return false;
            }
            if (main.getItem() instanceof BlockItem && ViaOffhand.useFallback(mc)) {
                return false;
            }
        }
        return controller.useItem(player, net.minecraft.world.InteractionHand.MAIN_HAND).consumesAction();
    }

    @Redirect(method = "rightClickMouse", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;onPlayerRightClick(Lnet/minecraft/client/entity/LocalPlayer;Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/item/ItemStack;Lnet/minecraft/util/BlockPos;Lnet/minecraft/util/Direction;Lnet/minecraft/util/Vec3;)Z"))
    private boolean onyx$useOffhandOnBlock(MultiPlayerGameMode controller, LocalPlayer player, ClientLevel world,
                                          ItemStack main, BlockPos pos, Direction face, Vec3 hit) {
        Minecraft mc = (Minecraft) (Object) this;
        if (main == null && player.isShiftKeyDown() && ViaOffhand.useFallback(mc)) {
            // Sneaking with an occupied offhand bypasses block activation on the modern server.
            return false;
        }
        boolean used = xyz.daikirai.compat.LegacyPlayer.rightClick(controller, player, world, main, pos, face, hit);
        // The legacy block interaction returns early when the main hand is empty.
        if (!used && main == null) {
            ViaOffhand.useFallback(mc);
        }
        if (used) {
            ViaOffhand.clearSwordPose();
        }
        return used;
    }

    @Redirect(method = "rightClickMouse", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;isPlayerRightClickingOnEntity(Lnet/minecraft/entity/player/Player;Lnet/minecraft/entity/Entity;Lnet/minecraft/util/MovingObjectPosition;)Z"))
    private boolean onyx$interactAtEntity(MultiPlayerGameMode controller, Player player, Entity target,
                                          MovingObjectPosition hit) {
        boolean used = controller.interact(player, target, new net.minecraft.world.phys.EntityHitResult(target, hit.hitVec), net.minecraft.world.InteractionHand.MAIN_HAND).consumesAction();
        if (used) {
            ViaOffhand.clearSwordPose();
        }
        return used;
    }

    @Redirect(method = "rightClickMouse", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;interactWithEntitySendPacket(Lnet/minecraft/entity/player/Player;Lnet/minecraft/entity/Entity;)Z"))
    private boolean onyx$useOffhandOnEntity(MultiPlayerGameMode controller, Player player, Entity target) {
        boolean used = controller.interact(player, target, new net.minecraft.world.phys.EntityHitResult(target, target.position()), net.minecraft.world.InteractionHand.MAIN_HAND).consumesAction();
        if (used) {
            ViaOffhand.clearSwordPose();
        } else if (player.getMainHandItem() == null) {
            ViaOffhand.useFallback((Minecraft) (Object) this);
        }
        return used;
    }

    @Inject(method = "displayGuiScreen", at = @At("RETURN"))
    private void onyx$screenOpened(NeoRavenScreen requested, CallbackInfo ci) {
        ViaOffhand.clearSwordPose();
        if (Minecraft.getInstance().gui.screen() instanceof NeoRavenScreen neo) GuiOpenAnimation.opened(neo);
    }

    /** Replaces the vanilla Mojang splash with the animated NeoRaven loading screen. */
    @Inject(method = "drawSplashScreen", at = @At("HEAD"), cancellable = true)
    private void neoraven$earlySplash(net.minecraft.client.renderer.texture.TextureManager textures,
                                      CallbackInfo ci) {
        xyz.daikirai.gui.onyx.menu.EarlySplash.draw(textures);
        ci.cancel();
    }

    /** Prepares the loading screen as soon as the display exists, before Forge's splash worker. */
    @Inject(method = "createDisplay", at = @At("RETURN"))
    private void neoraven$splashPrepare(CallbackInfo ci) {
        xyz.daikirai.gui.onyx.menu.StartupAnimation.prepare();
    }

    @Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/NeoRavenScreen;handleInput()V"))
    private void onyx$screenInput(NeoRavenScreen screen) throws IOException {
        GuiFont.begin();
        try {
            if (screen instanceof NeoRavenScreen neo) neo.handleMouseInput();
        } finally {
            GuiFont.end();
        }
    }

    @Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/NeoRavenScreen;handleMouseInput()V"))
    private void onyx$mouseInput(NeoRavenScreen screen) throws IOException {
        GuiFont.begin();
        try {
            screen.handleMouseInput();
        } finally {
            GuiFont.end();
        }
    }

    @Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/NeoRavenScreen;updateScreen()V"))
    private void onyx$screenTick(NeoRavenScreen screen) {
        GuiFont.begin();
        try {
            screen.updateScreen();
        } finally {
            GuiFont.end();
        }
    }

    @Redirect(method = {"displayGuiScreen", "resize"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/NeoRavenScreen;setWorldAndResolution(Lnet/minecraft/client/Minecraft;II)V"))
    private void onyx$screenInit(NeoRavenScreen screen, Minecraft mc, int width, int height) {
        GuiFont.begin();
        try {
            screen.setWorldAndResolution(mc, width, height);
        } finally {
            GuiFont.end();
        }
    }

    @Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;getMouseOver(F)V"))
    private void clickgui$getMouseOver(GameRenderer renderer, float partialTicks) {
        Hooks.getMouseOver();
    }

    /** Caps animated menus at 120 FPS, respecting lower player limits. */
    @Inject(method = "getLimitFramerate", at = @At("HEAD"), cancellable = true)
    private void onyx$menuFramerate(CallbackInfoReturnable<Integer> cir) {
        Minecraft minecraft = (Minecraft) (Object) this;
        if (!xyz.daikirai.compat.LegacyRender.isVisible()) {
            cir.setReturnValue(Integer.valueOf(HIDDEN_FPS));
            return;
        }
        int limit = minecraft.options == null ? 120 : minecraft.options.framerateLimit().get();
        // The title screen and GUI overlays must not run an unlimited glass/animation loop.
        if (minecraft.level == null || minecraft.gui.screen() != null) {
            limit = Math.min(limit, 120);
        }
        cir.setReturnValue(Integer.valueOf(limit));
    }
}
