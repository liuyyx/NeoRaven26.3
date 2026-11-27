package xyz.daikirai.fabric.mixins;

import net.minecraft.client.Minecraft;
import net.minecraft.client.main.GameConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.daikirai.NeoRaven;

@Mixin(Minecraft.class)
abstract class MixinMinecraftFabric {
    @Inject(method = "<init>", at = @At("TAIL"))
    private void neoraven$init(GameConfig config, CallbackInfo ci) {
        NeoRaven.init();
    }
}
