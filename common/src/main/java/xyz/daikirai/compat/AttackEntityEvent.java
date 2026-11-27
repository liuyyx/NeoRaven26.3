package xyz.daikirai.compat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class AttackEntityEvent extends Event {
    public final Player entityPlayer;
    public final Player player;
    public final Entity target;

    public AttackEntityEvent(Player player, Entity target) {
        super(true);
        this.entityPlayer = player;
        this.player = player;
        this.target = target;
    }
}
