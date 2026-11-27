package xyz.daikirai.compat;

import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

public final class LegacyPlayer {
    private LegacyPlayer() {
    }

    public static com.mojang.authlib.GameProfile profile(Object value) {
        if (value instanceof net.minecraft.world.entity.player.Player player) return player.getGameProfile();
        if (value instanceof net.minecraft.client.multiplayer.PlayerInfo info) return info.getProfile();
        return null;
    }

    public static void removeEffect(net.minecraft.world.entity.player.Player player, int id) {
        if (player == null) return;
        net.minecraft.world.effect.MobEffect effect = net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.byId(id);
        if (effect != null) player.removeEffect(net.minecraft.core.Holder.direct(effect));
    }

    public static void playSound(net.minecraft.world.entity.player.Player player, String sound, float volume, float pitch) {
        if (player == null || sound == null) return;
        net.minecraft.sounds.SoundEvent event = net.minecraft.sounds.SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.parse(sound));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), event, net.minecraft.sounds.SoundSource.PLAYERS, volume, pitch);
    }

    public static void jump(net.minecraft.world.entity.player.Player player) {
        if (player == null) return;
        net.minecraft.world.phys.Vec3 movement = player.getDeltaMovement();
        player.setDeltaMovement(movement.x, 0.42, movement.z);
    }

    public static MovingObjectPosition rayTrace(net.minecraft.world.entity.Entity entity, double range, float partial) {
        if (entity == null || entity.level() == null) return null;
        net.minecraft.world.phys.Vec3 eyes = entity.getEyePosition(partial);
        net.minecraft.world.phys.Vec3 end = eyes.add(entity.getViewVector(partial).scale(range));
        net.minecraft.world.phys.HitResult hit = entity.level().clip(new net.minecraft.world.level.ClipContext(
                eyes, end, net.minecraft.world.level.ClipContext.Block.OUTLINE,
                net.minecraft.world.level.ClipContext.Fluid.NONE, entity));
        return hit == null || hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? null : MovingObjectPosition.from(hit);
    }

    public static MovingObjectPosition reach(MovingObjectPosition hit, float yaw, float pitch) {
        return hit;
    }

    public static MovingObjectPosition reach(MovingObjectPosition hit) {
        return hit;
    }

    public static double reach(Player player) {
        if (player == null) return 4.5D;
        return Math.max(3.0D, player.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE));
    }

    public static boolean canCollide(net.minecraft.world.entity.Entity entity) {
        return entity != null && entity.isAlive();
    }

    public static void swing(net.minecraft.world.entity.LivingEntity entity, net.minecraft.world.InteractionHand hand) {
        if (entity != null) {
            entity.swing(hand, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
        }
    }

    public static boolean rightClick(net.minecraft.client.multiplayer.MultiPlayerGameMode mode,
                                     net.minecraft.client.player.LocalPlayer player,
                                     net.minecraft.client.multiplayer.ClientLevel level,
                                     net.minecraft.world.item.ItemStack stack,
                                     net.minecraft.core.BlockPos pos,
                                     net.minecraft.core.Direction direction,
                                     net.minecraft.world.phys.Vec3 hitVec) {
        if (mode == null || player == null || pos == null || direction == null) return false;
        var hit = new net.minecraft.world.phys.BlockHitResult(hitVec, direction, pos, false);
        return mode.useItemOn(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit)
                .consumesAction();
    }
}
