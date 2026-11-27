package xyz.daikirai.compat;

import net.minecraft.world.entity.player.Player;

public abstract class RenderPlayerEvent extends Event {
    public final Player entity;
    public final Player entityPlayer;

    protected RenderPlayerEvent(Player player) {
        this.entity = player;
        this.entityPlayer = player;
    }

    public static final class Pre extends RenderPlayerEvent {
        public Pre(Player player) {
            super(player);
        }
    }

    public static final class Post extends RenderPlayerEvent {
        public Post(Player player) {
            super(player);
        }
    }
}
