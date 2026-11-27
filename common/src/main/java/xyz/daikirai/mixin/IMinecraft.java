package xyz.daikirai.mixin;

import net.minecraft.client.Minecraft;
import xyz.daikirai.compat.Timer;
import net.minecraft.client.User;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface IMinecraft {
    @Accessor("user")
    void setSession(User session);

    @Invoker("startAttack")
    boolean invokeClickMouse();

    @Invoker("startUseItem")
    void invokeRightClickMouse();

    @Accessor("rightClickDelay")
    void setRightClickDelayTimer(int value);

    @Accessor("rightClickDelay")
    int getRightClickDelayTimer();
}
