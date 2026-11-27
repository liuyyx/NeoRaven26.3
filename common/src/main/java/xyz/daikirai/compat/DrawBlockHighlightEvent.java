package xyz.daikirai.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;

public final class DrawBlockHighlightEvent extends Event {
    public final HitResult target;
    public final Player player;
    public final float partialTicks;

    public DrawBlockHighlightEvent(HitResult target, Player player, float partialTicks) {
        super(true);
        this.target = target;
        this.player = player;
        this.partialTicks = partialTicks;
    }
}
