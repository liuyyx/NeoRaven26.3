package xyz.daikirai.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import xyz.daikirai.compat.AxisAlignedBB;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.module.player.antivoid.AntiVoidVulcan;

import java.util.List;

/**
 * Rise's {@code BlockAABBEvent} hook, used by AntiVoid's {@code Vulcan} mode: every air block under
 * a void-falling player gets a large collision slab so the client "lands" on the void floor. Only
 * the local player's own collision query is touched; every other entity (and every other module)
 * sees vanilla boxes.
 */
@Mixin(Block.class)
public abstract class MixinBlock {
    @Inject(method = "addCollisionBoxesToList", at = @At("HEAD"), cancellable = true)
    private void clickgui$antiVoidVulcanFloor(Level world, BlockPos pos, BlockState state, AxisAlignedBB mask,
                                              List<AxisAlignedBB> list, Entity entity, CallbackInfo ci) {
        if (entity == null || entity != Minecraft.getInstance().player) {
            return;
        }
        if (AntiVoidVulcan.mixinCollision(state, pos, mask, list)) {
            ci.cancel();
        }
    }
}
