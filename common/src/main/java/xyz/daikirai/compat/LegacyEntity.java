package xyz.daikirai.compat;

import net.minecraft.world.entity.Entity;

public final class LegacyEntity {
    public static net.minecraft.world.item.ItemStack equipment(net.minecraft.world.entity.Entity entity, int index) {
        if (!(entity instanceof net.minecraft.world.entity.LivingEntity living)) return null;
        net.minecraft.world.entity.EquipmentSlot slot = switch (index) {
            case 0 -> net.minecraft.world.entity.EquipmentSlot.MAINHAND;
            case 1 -> net.minecraft.world.entity.EquipmentSlot.FEET;
            case 2 -> net.minecraft.world.entity.EquipmentSlot.LEGS;
            case 3 -> net.minecraft.world.entity.EquipmentSlot.CHEST;
            case 4 -> net.minecraft.world.entity.EquipmentSlot.HEAD;
            default -> null;
        };
        return slot == null ? null : living.getItemBySlot(slot);
    }

    public static float movementSpeed(net.minecraft.world.entity.Entity entity) {
        return entity instanceof net.minecraft.world.entity.LivingEntity living
                ? (float) living.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) : 0.0F;
    }

    public static double distanceSqToCenter(net.minecraft.world.entity.Entity entity, net.minecraft.core.BlockPos pos) {
        return entity == null || pos == null ? Double.MAX_VALUE : entity.position().distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos));
    }
    private LegacyEntity() {
    }

    public static float eyeHeight(Entity entity) {
        return entity == null ? 0.0F : entity.getEyeHeight(entity.getPose());
    }

    public static boolean isDeadOrDying(Object value) {
        if (value instanceof net.minecraft.world.entity.Entity entity) return entity.isRemoved() || !entity.isAlive();
        return value == null;
    }

    public static int swingProgress(Object value) {
        if (value instanceof net.minecraft.world.entity.LivingEntity entity) return (int) entity.getSwingAnimation(0.0F);
        return 0;
    }
}
