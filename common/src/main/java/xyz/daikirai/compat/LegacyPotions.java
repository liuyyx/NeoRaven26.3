package xyz.daikirai.compat;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

public final class LegacyPotions {
    private LegacyPotions() {
    }

    public static boolean has(LivingEntity entity, Potion effect) {
        return entity != null && effect != null && entity.hasEffect(effect.holder());
    }

    public static MobEffectInstance get(LivingEntity entity, Potion effect) {
        return entity == null || effect == null ? null : entity.getEffect(effect.holder());
    }

    public static int id(MobEffectInstance effect) {
        if (effect == null) return -1;
        return net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getId(effect.getEffect().value());
    }

    public static int id(net.minecraft.world.effect.MobEffect effect) {
        return effect == null ? -1 : net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getId(effect);
    }
}
