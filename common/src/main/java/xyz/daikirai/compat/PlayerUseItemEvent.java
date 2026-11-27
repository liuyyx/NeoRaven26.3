package xyz.daikirai.compat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public abstract class PlayerUseItemEvent extends Event {
    public final LivingEntity entity;
    public final ItemStack item;
    public final int duration;

    protected PlayerUseItemEvent(LivingEntity entity, ItemStack item, int duration) {
        this.entity = entity;
        this.item = item;
        this.duration = duration;
    }

    public static final class Finish extends PlayerUseItemEvent {
        public final ItemStack result;

        public Finish(LivingEntity entity, ItemStack item, int duration, ItemStack result) {
            super(entity, item, duration);
            this.result = result;
        }
    }
}
