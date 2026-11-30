package xyz.daikirai.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.daikirai.module.render.CameraModule;
import xyz.daikirai.module.render.CameraModules;
import xyz.daikirai.module.render.ZoomModule;

/** 26.3 camera hooks replacing the removed GameRenderer.orientCamera/setupCameraTransform path. */
@Mixin(Camera.class)
public abstract class MixinCamera {
    @Shadow private Entity entity;
    @Shadow protected abstract void setRotation(float yRot, float xRot);
    @Shadow protected abstract void move(float x, float y, float z);

    @Inject(method = "update", at = @At("HEAD"))
    private void neoraven$zoomTick(DeltaTracker delta, CallbackInfo ci) {
        ZoomModule.tickStatic();
    }

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void neoraven$cameraAngles(float partialTicks, CallbackInfo ci) {
        if (entity == null) {
            return;
        }
        float yaw = CameraModule.cameraAngle(entity, entity.getViewYRot(partialTicks), false, false);
        float pitch = CameraModule.cameraAngle(entity, entity.getViewXRot(partialTicks), true, false);
        setRotation(yaw, pitch);
        float[] trail = CameraModule.trailOffset(partialTicks);
        if (trail != null) {
            move(-trail[0], -trail[1], -trail[2]);
        }
    }

    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void neoraven$zoomFov(float partialTicks, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(ZoomModule.applyStatic(cir.getReturnValueF()));
    }

    @Inject(method = "getMaxZoom", at = @At("HEAD"), cancellable = true)
    private void neoraven$cameraClip(float cameraDist, CallbackInfoReturnable<Float> cir) {
        if (!CameraModules.shouldCameraClip()) {
            cir.setReturnValue(cameraDist);
        }
    }
}
