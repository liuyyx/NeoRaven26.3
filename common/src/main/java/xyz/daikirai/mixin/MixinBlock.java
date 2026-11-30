package xyz.daikirai.mixin;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;


import net.minecraft.core.BlockPos;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import xyz.daikirai.module.player.antivoid.AntiVoidVulcan;



/**
 * Rise's {@code BlockAABBEvent} hook, used by AntiVoid's {@code Vulcan} mode: every air block under
 * a void-falling player gets a large collision slab so the client "lands" on the void floor. Only
 * the local player's own collision query is touched; every other entity (and every other module)
 * sees vanilla boxes.
 */
@Mixin(BlockBehaviour.class)
public abstract class MixinBlock {
    @Inject(method = "getCollisionShape", at = @At("HEAD"), cancellable = true)
    private void clickgui$antiVoidVulcanFloor(BlockState state, BlockGetter level, BlockPos pos,
                                              CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
        VoxelShape shape = AntiVoidVulcan.mixinCollision(state, pos, context);
        if (shape != null) {
            cir.setReturnValue(shape);
        }
    }
}
