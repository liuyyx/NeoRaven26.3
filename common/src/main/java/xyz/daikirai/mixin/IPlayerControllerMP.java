package xyz.daikirai.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MultiPlayerGameMode.class)
public interface IPlayerControllerMP {
    /** 1.8's {@code syncCurrentPlayItem}; 26.3 keeps the same state in the carried-item sync. */
    @Invoker("ensureHasSentCarriedItem")
    void invokeSyncCurrentPlayItem();
}
