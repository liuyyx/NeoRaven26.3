package xyz.daikirai.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class LegacyPackets {
    private LegacyPackets() {
    }

    public static Direction direction(Object packet) {
        if (packet instanceof ServerboundUseItemOnPacket use) return use.hitResult().getDirection();
        if (packet instanceof ServerboundPlayerActionPacket action) return action.getDirection();
        if (packet instanceof BlockHitResult hit) return hit.getDirection();
        if (packet instanceof Entity entity) return entity.getDirection();
        return Direction.UP;
    }

    public static int directionValue(Object packet) {
        if (packet instanceof ServerboundUseItemOnPacket use) return use.hitResult().getDirection().get3DDataValue();
        if (packet instanceof ServerboundPlayerActionPacket action) return action.getDirection().get3DDataValue();
        if (packet instanceof BlockHitResult hit) return hit.getDirection().get3DDataValue();
        if (packet instanceof Entity entity) return entity.getDirection().get3DDataValue();
        return 255;
    }

    public static ItemStack item(Object packet) {
        if (packet instanceof ServerboundUseItemOnPacket) {
            var player = Minecraft.getInstance().player;
            return player == null ? ItemStack.EMPTY : player.getMainHandItem();
        }
        return ItemStack.EMPTY;
    }

    public static LegacyInteractAction interactAction(Object packet) {
        if (packet instanceof ServerboundAttackPacket) return LegacyInteractAction.ATTACK;
        if (packet instanceof ServerboundInteractPacket interact) {
            return interact.location() == null ? LegacyInteractAction.INTERACT : LegacyInteractAction.INTERACT_AT;
        }
        if (packet instanceof ServerboundPlayerActionPacket action) {
            return switch (action.getAction()) {
                case START_DESTROY_BLOCK -> LegacyInteractAction.START_DESTROY_BLOCK;
                case STOP_DESTROY_BLOCK -> LegacyInteractAction.STOP_DESTROY_BLOCK;
                case ABORT_DESTROY_BLOCK -> LegacyInteractAction.ABORT_DESTROY_BLOCK;
                case RELEASE_USE_ITEM -> LegacyInteractAction.RELEASE_USE_ITEM;
                default -> null;
            };
        }
        return null;
    }

    public static net.minecraft.world.entity.Entity interactedEntity(ServerboundInteractPacket packet,
                                                                      net.minecraft.world.level.Level level) {
        return packet == null || level == null ? null : level.getEntity(packet.entityId());
    }

    public static boolean onGround(Object value) {
        if (value instanceof net.minecraft.network.protocol.game.ServerboundMovePlayerPacket packet) return packet.isOnGround();
        if (value instanceof net.minecraft.world.entity.Entity entity) return entity.onGround();
        return false;
    }

    public static void setOnGround(Object value, boolean ground) {
        if (value instanceof net.minecraft.world.entity.Entity entity) entity.setOnGround(ground);
    }

    public static net.minecraft.network.Connection networkManager(Object value) {
        if (value instanceof net.minecraft.client.multiplayer.ClientPacketListener listener) return listener.getConnection();
        if (value instanceof net.minecraft.network.Connection connection) return connection;
        return null;
    }

    public static float yaw(Object value) {
        if (value instanceof net.minecraft.network.protocol.game.ServerboundMovePlayerPacket packet) return packet.getYRot(0.0F);
        if (value instanceof net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket packet) return packet.change().yRot();
        if (value instanceof net.minecraft.client.Camera camera) return camera.yRot();
        if (value instanceof net.minecraft.world.entity.Entity entity) return entity.getYRot();
        return 0.0F;
    }

    public static float pitch(Object value) {
        if (value instanceof net.minecraft.network.protocol.game.ServerboundMovePlayerPacket packet) return packet.getXRot(0.0F);
        if (value instanceof net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket packet) return packet.change().xRot();
        if (value instanceof net.minecraft.client.Camera camera) return camera.xRot();
        if (value instanceof net.minecraft.world.entity.Entity entity) return entity.getXRot();
        return 0.0F;
    }

    public static net.minecraft.core.BlockPos blockPos(Object value) {
        if (value instanceof ServerboundUseItemOnPacket use) return use.hitResult().getBlockPos();
        if (value instanceof ServerboundPlayerActionPacket action) return action.getPos();
        if (value instanceof net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket update) return update.getPos();
        if (value instanceof net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket anim) return anim.getPos();
        if (value instanceof net.minecraft.world.entity.Entity entity) return entity.blockPosition();
        return net.minecraft.core.BlockPos.ZERO;
    }

    public static float limbSwingAmount(net.minecraft.world.entity.Entity entity, float partial) {
        return entity instanceof net.minecraft.world.entity.LivingEntity living ? living.walkAnimation.speed(partial) : 0.0F;
    }

    public static float limbSwing(net.minecraft.world.entity.Entity entity, float partial) {
        return entity instanceof net.minecraft.world.entity.LivingEntity living ? living.walkAnimation.position(partial) : 0.0F;
    }

    public static boolean isStartDestroy(Object packet) {
        return interactAction(packet) == LegacyInteractAction.START_DESTROY_BLOCK;
    }

    public static boolean isStopDestroy(Object packet) {
        return interactAction(packet) == LegacyInteractAction.STOP_DESTROY_BLOCK;
    }

    public static boolean isAbortDestroy(Object packet) {
        return interactAction(packet) == LegacyInteractAction.ABORT_DESTROY_BLOCK;
    }

    public static boolean isReleaseUse(Object packet) {
        return interactAction(packet) == LegacyInteractAction.RELEASE_USE_ITEM;
    }

    public static Packet<?> interact(net.minecraft.world.entity.Entity entity, LegacyInteractAction action) {
        if (entity == null) return null;
        if (action == LegacyInteractAction.ATTACK) return new ServerboundAttackPacket(entity.getId());
        return new ServerboundInteractPacket(entity.getId(), net.minecraft.world.InteractionHand.MAIN_HAND, null, false);
    }

    public static Packet<?> interactAt(net.minecraft.world.entity.Entity entity, net.minecraft.world.phys.Vec3 location) {
        if (entity == null) return null;
        return new ServerboundInteractPacket(entity.getId(), net.minecraft.world.InteractionHand.MAIN_HAND, location, false);
    }

    public static ServerboundUseItemOnPacket useItem(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        net.minecraft.core.BlockPos pos = mc.player.blockPosition();
        return useItem(pos, 1, stack, 0.5F, 0.5F, 0.5F);
    }

    public static ServerboundUseItemOnPacket useItem(net.minecraft.core.BlockPos pos, int face, ItemStack stack,
                                                    float hitX, float hitY, float hitZ) {
        if (pos == null) pos = net.minecraft.core.BlockPos.ZERO;
        Direction direction = switch (face) {
            case 0 -> Direction.DOWN;
            case 1 -> Direction.UP;
            case 2 -> Direction.NORTH;
            case 3 -> Direction.SOUTH;
            case 4 -> Direction.WEST;
            case 5 -> Direction.EAST;
            default -> Direction.UP;
        };
        net.minecraft.world.phys.Vec3 hit = new net.minecraft.world.phys.Vec3(pos.getX() + hitX, pos.getY() + hitY, pos.getZ() + hitZ);
        return new ServerboundUseItemOnPacket(net.minecraft.world.InteractionHand.MAIN_HAND,
                new BlockHitResult(hit, direction, pos, false), 0);
    }

    public static net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos movePos(double x, double y, double z, boolean onGround) {
        return new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos(x, y, z, onGround, false);
    }

    public static net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos movePos(double x, double y, double z, boolean onGround, boolean horizontalCollision) {
        return new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos(x, y, z, onGround, horizontalCollision);
    }

    public static net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos movePos() {
        return new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos(0.0, 0.0, 0.0, false, false);
    }

    public static net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot moveRot(float yaw, float pitch, boolean onGround) {
        return new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot(yaw, pitch, onGround, false);
    }

    public static net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot moveRot(float yaw, float pitch, boolean onGround, boolean horizontalCollision) {
        return new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot(yaw, pitch, onGround, horizontalCollision);
    }

    public static net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot movePosRot(double x, double y, double z, float yaw, float pitch, boolean onGround) {
        return new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot(x, y, z, yaw, pitch, onGround, false);
    }

    public static net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot movePosRot(double x, double y, double z, float yaw, float pitch, boolean onGround, boolean horizontalCollision) {
        return new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot(x, y, z, yaw, pitch, onGround, horizontalCollision);
    }

    public static net.minecraft.network.protocol.game.ServerboundChatPacket chat(String message) {
        return new net.minecraft.network.protocol.game.ServerboundChatPacket(message, java.time.Instant.now(), 0L,
                java.util.Optional.empty(),
                new net.minecraft.network.chat.LastSeenMessages.Update(0, new java.util.BitSet(), (byte) 0));
    }

    public static net.minecraft.network.protocol.game.ServerboundContainerClickPacket clickWindow(
            int windowId, int slot, int button, int mode) {
        net.minecraft.world.inventory.ContainerInput input = net.minecraft.world.inventory.ContainerInput.values()[
                Math.max(0, Math.min(net.minecraft.world.inventory.ContainerInput.values().length - 1, mode))];
        return new net.minecraft.network.protocol.game.ServerboundContainerClickPacket(windowId, 0, (short) slot, (byte) button,
                input, it.unimi.dsi.fastutil.ints.Int2ObjectMaps.emptyMap(), net.minecraft.network.HashedStack.EMPTY);
    }

    public static net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket creativeSlot(int slot, ItemStack stack) {
        return new net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket(slot, stack == null ? ItemStack.EMPTY : stack);
    }

    public static int id(Object value) {
        if (value instanceof net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket anim) return anim.getId();
        if (value instanceof net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket motion) return motion.id();
        if (value instanceof net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket effect) return effect.getEntityId();
        if (value instanceof net.minecraft.world.entity.Entity entity) return entity.getId();
        if (value instanceof net.minecraft.world.item.Item item) return net.minecraft.world.item.Item.getId(item);
        if (value instanceof net.minecraft.world.level.block.Block block) return net.minecraft.world.level.block.Block.getId(block.defaultBlockState());
        return -1;
    }

    public static int blockPosX(HitResult result) {
        return result instanceof BlockHitResult hit ? hit.getBlockPos().getX() : 0;
    }

    public static int blockPosY(HitResult result) {
        return result instanceof BlockHitResult hit ? hit.getBlockPos().getY() : 0;
    }

    public static int blockPosZ(HitResult result) {
        return result instanceof BlockHitResult hit ? hit.getBlockPos().getZ() : 0;
    }
}
