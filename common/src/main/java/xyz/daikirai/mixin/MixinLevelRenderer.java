// Ported from Epsilon by NekoyaHouse (GPL-3.0); see NOTICE.md.
package xyz.daikirai.mixin;

import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.phys.BlockHitResult;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.compat.DrawBlockHighlightEvent;
import xyz.daikirai.compat.RenderWorldLastEvent;

@Mixin(LevelRenderer.class)
abstract class MixinLevelRenderer {
    @Inject(method = "render", at = @At("RETURN"))
    private void neoraven$afterLevel(GraphicsResourceAllocator allocator, boolean renderOutline,
                                     CameraRenderState camera, GpuBufferSlice terrainFog, Vector4f fogColor,
                                     boolean renderSky, boolean consistentDepth, CallbackInfo ci) {
        Minecraft mc = NeoRaven.mc;
        if (mc != null) {
            PoseStack pose = new PoseStack();
            pose.mulPose(camera.viewRotationMatrix);
            float partialTicks = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            try (xyz.daikirai.render.WorldOverlayScope ignored =
                         xyz.daikirai.render.WorldOverlayScope.begin(camera.projectionMatrix, camera.viewRotationMatrix)) {
                NeoRaven.EVENT_BUS.post(new RenderWorldLastEvent(partialTicks, pose));
            }
        }
    }

    @Inject(method = "submitBlockOutline", at = @At("HEAD"), cancellable = true)
    private void neoraven$beforeOutline(PoseStack pose, SubmitNodeCollector collector,
                                        LevelRenderState level, CallbackInfo ci) {
        Minecraft mc = NeoRaven.mc;
        if (mc == null || mc.player == null || level.blockOutlineRenderState == null
                || !(mc.hitResult instanceof BlockHitResult hit)) {
            return;
        }
        float partialTicks = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        if (NeoRaven.EVENT_BUS.post(new DrawBlockHighlightEvent(hit, mc.player, partialTicks)).isCanceled()) {
            ci.cancel();
        }
    }
}
