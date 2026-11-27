package xyz.daikirai.compat;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** 1.8 potion registry entries mapped to 26.3 effect holders. */
public final class Potion {
    public static final Potion moveSpeed = new Potion(MobEffects.SPEED);
    public static final Potion moveSlowdown = new Potion(MobEffects.SLOWNESS);
    public static final Potion digSpeed = new Potion(MobEffects.HASTE);
    public static final Potion digSlowdown = new Potion(MobEffects.MINING_FATIGUE);
    public static final Potion damageBoost = new Potion(MobEffects.STRENGTH);
    public static final Potion jump = new Potion(MobEffects.JUMP_BOOST);
    public static final Potion confusion = new Potion(MobEffects.NAUSEA);
    public static final Potion regeneration = new Potion(MobEffects.REGENERATION);
    public static final Potion resistance = new Potion(MobEffects.RESISTANCE);
    public static final Potion fireResistance = new Potion(MobEffects.FIRE_RESISTANCE);
    public static final Potion blindness = new Potion(MobEffects.BLINDNESS);
    public static final Potion[] potionTypes = {
            moveSpeed, moveSlowdown, digSpeed, digSlowdown, damageBoost, jump,
            confusion, regeneration, resistance, fireResistance, blindness
    };

    private final Holder<MobEffect> effect;
    public final int id;

    private Potion(Holder<MobEffect> effect) {
        this.effect = effect;
        this.id = BuiltInRegistries.MOB_EFFECT.getId(effect.value());
    }

    public Holder<MobEffect> holder() {
        return effect;
    }

    public int getId() {
        return BuiltInRegistries.MOB_EFFECT.getId(effect.value());
    }

    public String getName() {
        return effect.value().getDescriptionId();
    }

    public int getLiquidColor() {
        return effect.value().getColor();
    }

    public boolean hasStatusIcon() {
        return true;
    }

    public int getStatusIconIndex() {
        return getId();
    }

    public boolean isInstant() {
        return false;
    }

    public static String getDurationString(MobEffectInstance effect) {
        if (effect == null) return "";
        int seconds = effect.getDuration() / 20;
        int minutes = seconds / 60;
        int remainder = seconds % 60;
        return String.format(java.util.Locale.ROOT, "%d:%02d", minutes, remainder);
    }
}
