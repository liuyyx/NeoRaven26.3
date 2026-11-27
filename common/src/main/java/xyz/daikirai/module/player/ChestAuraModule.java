package xyz.daikirai.module.player;

import xyz.daikirai.compat.LegacyWorld;
import xyz.daikirai.compat.LegacyPlayer;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import xyz.daikirai.compat.AxisAlignedBB;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import xyz.daikirai.compat.MovingObjectPosition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import xyz.daikirai.compat.WorldEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.util.BlockUtils;
import xyz.daikirai.util.PacketQueue;
import xyz.daikirai.util.PacketUtils;
import xyz.daikirai.util.RotationManager;
import xyz.daikirai.util.RotationSource;
import xyz.daikirai.util.RotationUtils;

/** OpenExpo ChestAura's selection/open/wait cycle, using this client's rotation arbitration. */
public final class ChestAuraModule extends Module {
    public static ChestAuraModule instance;
    private SliderSetting range, playerRange, moveFix;
    private ButtonSetting throughWalls, rotation;
    private final Set<BlockPos> opened = new HashSet<BlockPos>();
    private Level world;
    private LocalPlayer owner;
    private BlockPos target, pending;
    private Direction face;
    private Vec3 hit;
    private ChestMenu lastContainer;
    private long selectedAt, pendingAt, closedAt;

    public ChestAuraModule(int key) { super("ChestAura", Category.player, key); instance = this; }
    @Override public void link() {
        range = (SliderSetting) ModuleManager.setting(this, "Range");
        playerRange = (SliderSetting) ModuleManager.setting(this, "Player check range");
        moveFix = (SliderSetting) ModuleManager.setting(this, "Move-fix");
        throughWalls = (ButtonSetting) ModuleManager.setting(this, "Through walls");
        rotation = (ButtonSetting) ModuleManager.setting(this, "Rotation");
    }
    private void clearTarget() { target = null; face = null; hit = null; selectedAt = 0; }
    private void clearPending() { clearTarget(); pending = null; pendingAt = 0; lastContainer = null; }
    private void sync() {
        if (world != mc.level || owner != mc.player) {
            world = mc.level; owner = mc.player; opened.clear(); clearPending(); closedAt = System.currentTimeMillis();
        }
    }
    @Override public void onEnable() { sync(); clearPending(); closedAt = System.currentTimeMillis(); }
    @Override public void onDisable() { clearPending(); }
    @Override public String getInfo() { return range.getDisplay(false); }
    public int movementMode() { return (int) Math.round(moveFix.getInput()); }
    @SubscribeEvent public void unload(WorldEvent.Unload event) {
        if (event.world == world) { opened.clear(); clearPending(); world = null; owner = null; }
    }
    /** Observe accepted block-use packets, including physical clicks and controller-based clicks. */
    public static void interacted(BlockPos pos) {
        ChestAuraModule aura = instance;
        if (aura == null || !aura.isEnabled() || pos == null || mc.level == null) return;
        if (!mc.isSameThread()) {
            final Level sentWorld = mc.level; final BlockPos copy = xyz.daikirai.compat.LegacyPos.of(pos);
            mc.execute(() -> { if (mc.level == sentWorld) interacted(copy); });
            return;
        }
        if (mc.level.getBlockState(pos).getBlock() instanceof ChestBlock) {
            aura.sync(); aura.pending = xyz.daikirai.compat.LegacyPos.of(pos); aura.pendingAt = System.currentTimeMillis(); aura.clearTarget();
        }
    }
    /** Confirm before Instant closes the window inside the same S30 callback. */
    public static void contentsReceived(int id) {
        ChestAuraModule aura = instance;
        if (aura == null || !aura.isEnabled() || mc.player == null
                || !(mc.player.containerMenu instanceof ChestMenu) || mc.player.containerMenu.containerId != id) return;
        aura.sync(); aura.confirmOpen((ChestMenu) mc.player.containerMenu);
    }
    private void confirmOpen(ChestMenu container) {
        if (pending != null) mark(pending);
        pending = null; pendingAt = 0; clearTarget(); lastContainer = container;
    }
    private void mark(BlockPos pos) {
        Block block = world.getBlockState(pos).getBlock();
        if (!(block instanceof ChestBlock)) return;
        opened.add(xyz.daikirai.compat.LegacyPos.of(pos));
        // Only matching chest types can form a double chest.
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos adjacent = pos.relative(side);
            if (world.getBlockState(adjacent).getBlock() == block) opened.add(adjacent);
        }
    }
    private java.util.List<BlockEntity> nearbyChests() {
        java.util.List<BlockEntity> result = new java.util.ArrayList<>();
        if (world == null || owner == null) return result;
        int cx = owner.chunkPosition().x();
        int cz = owner.chunkPosition().z();
        for (int x = cx - 4; x <= cx + 4; x++) {
            for (int z = cz - 4; z <= cz + 4; z++) {
                var chunk = world.getChunk(x, z);
                result.addAll(chunk.getBlockEntities().values());
            }
        }
        return result;
    }

    private boolean markedEmpty(BlockPos pos) {
        AxisAlignedBB box = new AxisAlignedBB(pos.getX()-1, pos.getY()+.8, pos.getZ()-1,
                pos.getX()+2, pos.getY()+1.5, pos.getZ()+2);
        for (ArmorStand stand : world.getEntitiesOfClass(ArmorStand.class, box.toAABB())) {
            if (!stand.hasCustomName()) continue;
            String name = stand.getDisplayName().getString().toLowerCase(Locale.ROOT);
            if (name.contains("empty") || name.contains(":")) return true;
        }
        return false;
    }
    private boolean playersNear() {
        double distance = playerRange.getInput();
        if (distance <= 0) return false;
        for (Player player : world.players())
            if (player != mc.player && !xyz.daikirai.compat.LegacyEntity.isDeadOrDying(player) && player.isAlive() && !player.isSpectator()
                    && mc.player.distanceToSqr(player) <= distance*distance) return true;
        return false;
    }
    private boolean usable(BlockPos pos) {
        if (pos == null || opened.contains(pos) || xyz.daikirai.compat.LegacyEntity.distanceSqToCenter(mc.player, pos) > range.getInput()*range.getInput()) return false;
        Block block = world.getBlockState(pos).getBlock();
        if (!(block instanceof ChestBlock) || markedEmpty(pos)) return false;
        BlockEntity tile = world.getBlockEntity(pos);
        if (!(tile instanceof ChestBlockEntity) || !((ChestBlockEntity) tile).getEntitiesWithContainerOpen().isEmpty()) return false;
        Vec3 eyes = mc.player.getEyePosition(1), center = new Vec3(pos.getX()+.5, pos.getY()+.5, pos.getZ()+.5);
        MovingObjectPosition trace = xyz.daikirai.compat.LegacyWorld.rayTraceBlocks(world, eyes, center, false, true, false);
        if (trace != null && trace.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK && pos.equals(trace.getBlockPos())) return true;
        return throughWalls.isToggled();
    }
    private void aim(BlockPos pos) {
        Vec3 eyes = mc.player.getEyePosition(1), center = new Vec3(pos.getX()+.5, pos.getY()+.5, pos.getZ()+.5);
        MovingObjectPosition trace = xyz.daikirai.compat.LegacyWorld.rayTraceBlocks(world, eyes, center, false, true, false);
        if (trace != null && pos.equals(trace.getBlockPos())) { face = trace.sideHit; hit = trace.hitVec; }
        else {
            face = Direction.getNearest((int) Math.round(eyes.x-center.x), (int) Math.round(eyes.y-center.y), (int) Math.round(eyes.z-center.z), Direction.UP);
            hit = BlockUtils.hitVec(pos, face);
        }
    }
    @Override public void onPreUpdate() {
        sync();
        if (world == null || owner == null || xyz.daikirai.compat.LegacyEntity.isDeadOrDying(owner) || !owner.isAlive() || owner.isSpectator()) { clearPending(); return; }
        long now = System.currentTimeMillis();
        if (owner.containerMenu instanceof ChestMenu) { confirmOpen((ChestMenu) owner.containerMenu); return; }
        if (lastContainer != null) { lastContainer = null; closedAt = now; }
        if (pending != null) {
            if (now-pendingAt > 1200) { pending = null; pendingAt = 0; }
            clearTarget(); return;
        }
        if (mc.gui.screen() != null || PacketQueue.active || !PacketUtils.noInteraction()
                || owner.isUsingItem() || playersNear() || now-closedAt <= 100) { clearTarget(); return; }
        BlockPos nearest = null; double best = Double.MAX_VALUE;
        for (BlockEntity tile : nearbyChests()) {
            if (!(tile instanceof ChestBlockEntity)) continue;
            BlockPos pos = tile.getBlockPos();
            if (opened.contains(pos)) continue;
            if (!((ChestBlockEntity) tile).getEntitiesWithContainerOpen().isEmpty() || markedEmpty(pos)) { mark(pos); continue; }
            if (xyz.daikirai.compat.LegacyEntity.distanceSqToCenter(owner, pos) > range.getInput()*range.getInput()) continue;
            if (!usable(pos)) continue;
            double distance = xyz.daikirai.compat.LegacyEntity.distanceSqToCenter(owner, pos);
            if (distance < best) { best = distance; nearest = pos; }
        }
        if (nearest == null) { clearTarget(); return; }
        if (!nearest.equals(target)) { target = xyz.daikirai.compat.LegacyPos.of(nearest); selectedAt = now; }
        aim(target);
    }
    @Override public float[] getRotations(float yaw, float pitch) {
        if (!isEnabled() || !rotation.isToggled() || target == null || pending != null || mc.gui.screen() != null) return null;
        return RotationUtils.toBlockFixed(target, face, yaw, pitch);
    }
    @Override public void onPostMotion() {
        if (target == null || mc.level != world || owner != mc.player || mc.gui.screen() != null
                || PacketQueue.active || !PacketUtils.noInteraction() || owner.isUsingItem() || playersNear()
                || System.currentTimeMillis()-selectedAt < 80 || !usable(target)) return;
        if (RotationManager.rotating && RotationManager.source != RotationSource.CHESTAURA) return;
        if (rotation.isToggled() && (!RotationManager.rotating || RotationManager.source != RotationSource.CHESTAURA)) return;
        BlockPos opening = target;
        if (xyz.daikirai.compat.LegacyPlayer.rightClick(mc.gameMode, owner, mc.level, owner.getMainHandItem(), opening, face, hit)) {
            pending = opening; pendingAt = System.currentTimeMillis(); clearTarget(); xyz.daikirai.compat.LegacyPlayer.swing(owner, net.minecraft.world.InteractionHand.MAIN_HAND);
        } else clearTarget();
    }
}
