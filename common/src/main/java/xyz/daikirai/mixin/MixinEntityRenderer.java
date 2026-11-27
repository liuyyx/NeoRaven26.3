package xyz.daikirai.mixin;

import xyz.daikirai.module.render.CameraModule;
import xyz.daikirai.module.render.CameraModules;
import xyz.daikirai.module.render.FreelookModule;
import xyz.daikirai.module.render.ZoomModule;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import xyz.daikirai.gui.onyx.render.GuiOpenAnimation;
import xyz.daikirai.compat.NeoRavenScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import xyz.daikirai.compat.MovingObjectPosition;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class MixinEntityRenderer {
    @Redirect(method = "updateCameraAndRender", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/entity/LocalPlayer;setAngles(FF)V"))
    private void onyx$mouse(LocalPlayer player, float yaw, float pitch) {
        FreelookModule module = FreelookModule.instance;
        if (module == null || !module.isEnabled() || !module.mouse(yaw, pitch)) { player.setYRot(yaw); player.setXRot(pitch); }
    }

    @Inject(method = "orientCamera", at = @At("HEAD"))
    private void onyx$prepareCamera(float partialTicks, CallbackInfo ci) {
        if (FreelookModule.instance != null && FreelookModule.instance.isEnabled())
            FreelookModule.instance.prepareCamera();
    }

    @Redirect(method = "orientCamera", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;rotationYaw:F", opcode = 180))
    private float onyx$cameraYaw(Entity entity) {
        return CameraModule.cameraAngle(entity, entity.getYRot(), false, false);
    }

    @Redirect(method = "orientCamera", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;prevRotationYaw:F", opcode = 180))
    private float onyx$previousCameraYaw(Entity entity) {
        return CameraModule.cameraAngle(entity, entity.yRotO, false, true);
    }

    @Redirect(method = "orientCamera", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;rotationPitch:F", opcode = 180))
    private float onyx$cameraPitch(Entity entity) {
        return CameraModule.cameraAngle(entity, entity.getXRot(), true, false);
    }

    @Redirect(method = "orientCamera", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;prevRotationPitch:F", opcode = 180))
    private float onyx$previousCameraPitch(Entity entity) {
        return CameraModule.cameraAngle(entity, entity.xRotO, true, true);
    }

    @Redirect(method = "updateCameraAndRender", at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/client/ForgeHooksClient;drawScreen(Lnet/minecraft/client/gui/NeoRavenScreen;IIF)V", remap = false))
    private void onyx$drawScreen(NeoRavenScreen screen, int mouseX, int mouseY, float partialTicks) {
        GuiOpenAnimation.drawScreen(screen, mouseX, mouseY, partialTicks);
    }

    /**
     * One custom-font scope per rendered frame. {@code updateCameraAndRender} contains the RenderTick
     * events (where the HUD modules draw), the world, the screen and the chat, so every vanilla
     * {@code Font} call inside it - chat lines, tab-list header/footer, F3, tooltips - gets
     * the ported font. Loading screens draw text outside this method and keep the bitmap font.
     */
    @Inject(method = "updateCameraAndRender", at = @At("HEAD"))
    private void onyx$fontScopeBegin(float partialTicks, long nanoTime, CallbackInfo ci) {
        xyz.daikirai.gui.onyx.render.GuiFont.begin();
    }

    @Inject(method = "updateCameraAndRender", at = @At("RETURN"))
    private void onyx$fontScopeEnd(float partialTicks, long nanoTime, CallbackInfo ci) {
        xyz.daikirai.gui.onyx.render.GuiFont.end();
    }

    @ModifyConstant(method = "hurtCameraEffect", constant = @Constant(floatValue = 14.0F))
    private float clickgui$hurtCam(float f) {
        return CameraModules.hurtCam();
    }

    /** Frame boundary for the smooth zoom: one camera setup per frame, and it keeps ticking after the module is released. */
    @Inject(method = "setupCameraTransform", at = @At("HEAD"))
    private void clickgui$zoomFrame(float partialTicks, int pass, CallbackInfo ci) {
        ZoomModule.tickStatic();
    }

    @Inject(method = "getFOVModifier", at = @At("RETURN"), cancellable = true)
    private void clickgui$zoomFov(float partialTicks, boolean useFOVSetting, CallbackInfoReturnable<Float> cir) {
        // Only the world camera zooms: the hand pass asks for the FOV with useFOVSetting = false.
        if (!useFOVSetting) {
            return;
        }
        cir.setReturnValue(ZoomModule.applyStatic(cir.getReturnValueF()));
    }

    @Redirect(method = "orientCamera", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;rayTraceBlocks(Lnet/minecraft/util/Vec3;Lnet/minecraft/util/Vec3;)Lnet/minecraft/util/MovingObjectPosition;"))
    private MovingObjectPosition clickgui$clip(ClientLevel world, Vec3 from, Vec3 to) {
        return CameraModules.shouldCameraClip() ? xyz.daikirai.compat.LegacyWorld.rayTraceBlocks(world, from, to, false, false, false) : null;
    }
    /**
     * Onyx Camera: the trailing third-person position. 1.8.9 keeps the third-person distance in
     * {@code thirdPersonDistance} rather than a literal, so the distance itself is written by the
     * module; what is left here is the camera-space translate that lets the lens follow behind.
     */
    @Inject(method = "orientCamera", at = @At("RETURN"))
    private void clickgui$cameraTrail(float partialTicks, CallbackInfo ci) {
        CameraModule.applyTrail(partialTicks);
    }
}
