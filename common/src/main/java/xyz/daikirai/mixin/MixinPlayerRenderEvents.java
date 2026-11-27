package xyz.daikirai.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.compat.RenderPlayerEvent;

@Mixin(LivingEntityRenderer.class)
abstract class MixinPlayerRenderEvents {
    @WrapMethod(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V")
    private void neoraven$submitPlayer(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                                       CameraRenderState camera, Operation<Void> original) {
        Minecraft mc = NeoRaven.mc;
        if (mc == null || mc.level == null || !((Object) this instanceof AvatarRenderer<?>)
                || !(state instanceof AvatarRenderState avatar) || !(mc.level.getEntity(avatar.id) instanceof Player player)) {
            original.call(state, pose, collector, camera);
            return;
        }
        NeoRaven.EVENT_BUS.post(new RenderPlayerEvent.Pre(player));
        try {
            original.call(state, pose, collector, camera);
        } finally {
            NeoRaven.EVENT_BUS.post(new RenderPlayerEvent.Post(player));
        }
    }
}
