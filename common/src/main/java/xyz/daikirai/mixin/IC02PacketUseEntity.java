package xyz.daikirai.mixin;

import net.minecraft.network.protocol.Packet;

import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerboundInteractPacket.class)
public interface IC02PacketUseEntity {
    @Accessor("hitVec")
    void setHitVec(Vec3 hitVec);
}
