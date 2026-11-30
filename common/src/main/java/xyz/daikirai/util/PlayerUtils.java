package xyz.daikirai.util;

import xyz.daikirai.compat.LegacyWorld;
import xyz.daikirai.compat.LegacyPlayer;
import xyz.daikirai.compat.LegacyPackets;
import xyz.daikirai.compat.LegacyPotions;
import xyz.daikirai.compat.LegacyInput;
import xyz.daikirai.compat.LegacyKeys;
import xyz.daikirai.compat.LegacyPos;

import net.minecraft.network.protocol.Packet;

import xyz.daikirai.client.BotCheck;
import xyz.daikirai.client.Friends;
import xyz.daikirai.client.Sounds;
import xyz.daikirai.event.MotionEvent;
import xyz.daikirai.gui.Console;
import xyz.daikirai.mixin.IEntityPlayerSP;
import xyz.daikirai.mixin.IMinecraft;
import xyz.daikirai.mixin.IPlayerControllerMP;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.world.level.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import xyz.daikirai.compat.NeoRavenScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import xyz.daikirai.compat.Blocks;
import xyz.daikirai.compat.Items;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import xyz.daikirai.compat.Potion;
import net.minecraft.world.effect.MobEffectInstance;
import xyz.daikirai.compat.AxisAlignedBB;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import xyz.daikirai.compat.MathHelper;
import xyz.daikirai.compat.MovingObjectPosition;
import net.minecraft.world.phys.Vec3;
import xyz.daikirai.compat.ForgeEventFactory;
import xyz.daikirai.compat.ReflectionHelper;
import xyz.daikirai.compat.lwjgl.Mouse;

import java.util.ArrayList;
import java.util.List;

public final class PlayerUtils {
    private static final Minecraft mc = Minecraft.getInstance();

    public static boolean attacking;
    public static boolean sendingSlot;
    public static long lastPearl;
    public static long lastFireball;
    public static long lastFireballOnBlock;
    public static long groundTicks;
    public static long airTicks;
    public static int bhopJumpTick;
    public static final double FALL_MOTION = -0.0784000015258789;
    public static final double EPSILON = 1.0E-13;
    public static final double SMALL = 0.001;

    private PlayerUtils() {
    }

    public static void onPlayerUpdate() {
        RenderUtils.updateResolution();
        Module killAura = ModuleManager.get("KillAura");
        if (killAura != null && killAura.consumeSlotResync()) {
            sendSlot(mc.player.getInventory().getSelectedSlot());
        }
        if (!ModuleManager.afterDisableQueue.isEmpty()) {
            for (Module m : ModuleManager.afterDisableQueue) {
                m.afterDisable();
            }
            ModuleManager.afterDisableQueue.clear();
        }
    }

    public static void onPreMotion(MotionEvent e) {
        if (xyz.daikirai.compat.LegacyPackets.onGround(mc.player)) {
            ++groundTicks;
            airTicks = 0L;
        } else {
            groundTicks = 0L;
            ++airTicks;
        }
        if (bhopJumpTick > 0) {
            if (mc.player.getDeltaMovement().y == 0.21932400394947962) {
                mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y - (0.13), mc.player.getDeltaMovement().z));
                bhopJumpTick = 0;
            } else if (Math.abs(mc.player.tickCount - bhopJumpTick) > 2) {
                bhopJumpTick = 0;
            }
        }
    }

    public static void onPlace(ServerboundUseItemOnPacket p) {
        if (xyz.daikirai.compat.LegacyPackets.item(p) != null) {
            Item item = xyz.daikirai.compat.LegacyPackets.item(p).getItem();
            if (xyz.daikirai.compat.LegacyPackets.directionValue(p) == 255 && item == Items.ender_pearl) {
                Module skyWars = ModuleManager.enabled("Sky Wars");
                if (skyWars != null) {
                    skyWars.onPearlThrown(xyz.daikirai.compat.LegacyPackets.item(p));
                }
                lastPearl = System.currentTimeMillis();
            }
            if (item == Items.fire_charge) {
                lastFireball = System.currentTimeMillis();
                if (xyz.daikirai.compat.LegacyPackets.directionValue(p) != 255) {
                    lastFireballOnBlock = lastFireball;
                }
            }
        }
    }

    public static boolean isAirBelow(double x, double y, double z) {
        BlockPos pos = xyz.daikirai.compat.LegacyPos.of(x, y - (double) (y % 1.0 == 0.0 ? 1 : 0), z);
        return LegacyWorld.isAir(mc.level, pos);
    }

    public static boolean isAirBelow(Entity entity) {
        return isAirBelow(entity.getX(), entity.getY(), entity.getZ());
    }

    public static boolean isAirBelow() {
        return isAirBelow(mc.player);
    }

    public static boolean nearEdge(double margin) {
        int x = MathHelper.floor_double(mc.player.getX());
        int y = MathHelper.floor_double(mc.player.getY() - 0.01);
        int z = MathHelper.floor_double(mc.player.getZ());
        BlockPos pos = xyz.daikirai.compat.LegacyPos.of(x, y, z);
        if (LegacyWorld.isAir(mc.level, pos)) {
            return true;
        }
        double fx = mc.player.getX() - (double) x;
        double fz = mc.player.getZ() - (double) z;
        return fx < margin && LegacyWorld.isAir(mc.level, xyz.daikirai.compat.LegacyPos.of(x - 1, y, z)) || fx > 1.0 - margin && LegacyWorld.isAir(mc.level, xyz.daikirai.compat.LegacyPos.of(x + 1, y, z)) || fz < margin && LegacyWorld.isAir(mc.level, xyz.daikirai.compat.LegacyPos.of(x, y, z - 1)) || fz > 1.0 - margin && LegacyWorld.isAir(mc.level, xyz.daikirai.compat.LegacyPos.of(x, y, z + 1));
    }

    public static double heightAboveGround(double x, double y, double z) {
        MovingObjectPosition hit = rayTraceFrom(100.0, x, y, z, 0.0f, 90.0f);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
            return -1.0;
        }
        Block block = BlockUtils.getBlock(hit.getBlockPos());
        if (xyz.daikirai.compat.Material.from(block).isSolid() || block == Blocks.carpet || block == Blocks.waterlily) {
            y -= block.defaultBlockState().getShape(mc.level, hit.getBlockPos()).max(net.minecraft.core.Direction.Axis.Y);
        }
        return Math.max(y - (double) hit.getBlockPos().getY(), 0.0);
    }

    public static double heightAboveGround(Entity entity) {
        return heightAboveGround(entity.getX(), entity.getY(), entity.getZ());
    }

    public static double heightAboveGround() {
        return heightAboveGround(mc.player);
    }

    public static boolean groundWithin(double d) {
        double h = heightAboveGround();
        return h != -1.0 && h < d;
    }

    public static boolean landsWithin(int ticks) {
        if (xyz.daikirai.compat.LegacyPackets.onGround(mc.player)) {
            return false;
        }
        double h = heightAboveGround();
        if (h < 0.0) {
            return false;
        }
        double fallen = 0.0;
        double motionY = mc.player.getDeltaMovement().y;
        for (int i = 0; i < ticks; ++i) {
            if (motionY < 0.0 && (fallen -= motionY) >= h) {
                return true;
            }
            motionY = (motionY - 0.08) * 0.98;
        }
        return false;
    }

    public static boolean inLiquid() {
        return mc.player.isInWater() || mc.player.isInLava();
    }

    public static double horizontalDistanceSq(double x, double z) {
        double dx = mc.player.getX() - x;
        double dz = mc.player.getZ() - z;
        return dx * dx + dz * dz;
    }

    public static BlockPos closer(BlockPos a, BlockPos b) {
        return mc.player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(BlockUtils.center(a))) > mc.player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(BlockUtils.center(b))) ? b : a;
    }

    public static Vec3 eyes(double x, double y, double z) {
        return new Vec3(x, y + (double) xyz.daikirai.compat.LegacyEntity.eyeHeight(mc.player), z);
    }

    public static int idOffset() {
        int id = xyz.daikirai.compat.LegacyPackets.id(mc.player);
        return id > 999 ? id + 213 : id * 99;
    }

    public static int decimals(double d) {
        return (int) Math.round(d % 1.0 * 10000.0);
    }

    public static int posYDecimals() {
        return decimals(mc.player.getY());
    }

    public static int motionYDecimals() {
        return (int) Math.round(mc.player.getDeltaMovement().y % 10.0 * 10000.0);
    }

    public static float forwardInput() {
        float f = 0.0f;
        if (xyz.daikirai.compat.LegacyKeys.isDown(mc.options.keyUp)) {
            f += 1.0f;
        }
        if (xyz.daikirai.compat.LegacyKeys.isDown(mc.options.keyDown)) {
            f -= 1.0f;
        }
        return f;
    }

    public static float strafeInput() {
        float f = 0.0f;
        if (xyz.daikirai.compat.LegacyKeys.isDown(mc.options.keyLeft)) {
            f += 1.0f;
        }
        if (xyz.daikirai.compat.LegacyKeys.isDown(mc.options.keyRight)) {
            f -= 1.0f;
        }
        return f;
    }

    public static boolean hasPosition() {
        return mc.player != null && mc.player.getDeltaMovement().lengthSqr() > 1.0E-6;
    }

    public static boolean isMoving() {
        return xyz.daikirai.compat.LegacyInput.forward(mc.player) != 0.0f || xyz.daikirai.compat.LegacyInput.strafe(mc.player) != 0.0f;
    }

    public static boolean jumpKeyDown() {
        return KeyUtils.isDown(mc.options.keyJump);
    }

    public static void setJump(boolean jump) {
        xyz.daikirai.compat.LegacyInput.setJump(mc.player, jump);
    }

    public static void setSneak(boolean sneak) {
        boolean was = xyz.daikirai.compat.LegacyInput.sneak(mc.player);
        xyz.daikirai.compat.LegacyInput.setSneak(mc.player, sneak);
        if (!was && sneak) {
            setForward((float) ((double) getForward() * 0.3));
            setStrafe((float) ((double) getStrafe() * 0.3));
        }
    }

    public static float getForward() {
        return xyz.daikirai.compat.LegacyInput.forward(mc.player);
    }

    public static float getStrafe() {
        return xyz.daikirai.compat.LegacyInput.strafe(mc.player);
    }

    public static void setForward(float f) {
        xyz.daikirai.compat.LegacyInput.setForward(mc.player, f);
    }

    public static void setStrafe(float f) {
        xyz.daikirai.compat.LegacyInput.setStrafe(mc.player, f);
    }

    public static MoveDirection direction(double forward, double strafe) {
        MoveDirection d = null;
        if (forward == 0.0) {
            if (strafe == 0.0) {
                d = MoveDirection.NONE;
            } else if (strafe > 0.0) {
                d = MoveDirection.LEFT;
            } else if (strafe < 0.0) {
                d = MoveDirection.RIGHT;
            }
        } else if (forward > 0.0) {
            if (strafe == 0.0) {
                d = MoveDirection.FORWARD;
            } else if (strafe > 0.0) {
                d = MoveDirection.FORWARD_LEFT;
            } else if (strafe < 0.0) {
                d = MoveDirection.FORWARD_RIGHT;
            }
        } else if (forward < 0.0) {
            if (strafe == 0.0) {
                d = MoveDirection.BACK;
            } else if (strafe > 0.0) {
                d = MoveDirection.BACK_LEFT;
            } else if (strafe < 0.0) {
                d = MoveDirection.BACK_RIGHT;
            }
        }
        return d;
    }

    public static MoveDirection direction() {
        return direction(forwardInput(), strafeInput());
    }

    public static MoveDirection direction(float yaw) {
        float moveYaw = RotationManager.movementYaw();
        if (yaw == moveYaw) {
            return direction();
        }
        double rad = Math.toRadians(yaw - moveYaw);
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        double forward = xyz.daikirai.compat.LegacyInput.forward(mc.player);
        double strafe = xyz.daikirai.compat.LegacyInput.strafe(mc.player);
        double f = Math.round(forward * cos - strafe * sin);
        double s = Math.round(forward * sin + strafe * cos);
        return direction(f, s);
    }

    public static MoveDirection direction(MotionEvent e) {
        return direction(e.yaw);
    }

    public static boolean diagonalYaw() {
        float f = Math.abs(mc.player.getYRot() % 90.0f);
        return f > 10.0f && f < 80.0f;
    }

    public static boolean isDiagonal() {
        return diagonalYaw() || direction().diagonal;
    }

    public static float movementAngle() {
        return mc.player.getYRot() + (float) RotationUtils.inputAngle();
    }

    public static void jump() {
        xyz.daikirai.compat.LegacyPlayer.jump(mc.player);
    }

    public static void jump(double speed) {
        MoveUtils.strafe(speed);
        jump();
    }

    public static void multiplyMotion(double d) {
        mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x * (d), mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
        mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z * (d)));
    }

    public static double[] motionTowards(LivingEntity entity) {
        double mx = mc.player.getDeltaMovement().x;
        double mz = mc.player.getDeltaMovement().z;
        double dx = entity.getX() - mc.player.getX();
        double dz = entity.getZ() - mc.player.getZ();
        double m2 = mx * mx + mz * mz;
        double d2 = dx * dx + dz * dz;
        double speed = Math.sqrt(m2);
        double dot = 0.0;
        if (m2 >= 1.0E-8 && d2 >= 1.0E-8) {
            double im = 1.0 / Math.sqrt(m2);
            double id = 1.0 / Math.sqrt(d2);
            dot = mx * im * (dx * id) + mz * im * (dz * id);
        }
        return new double[]{speed, dot};
    }

    public static void resetSprintToggleTimer() {
        ((IEntityPlayerSP) mc.player).setSprintToggleTimer(0);
    }

    public static int potionLevel(Potion potion) {
        MobEffectInstance effect = xyz.daikirai.compat.LegacyPotions.get(mc.player, potion);
        return effect == null ? 0 : effect.getAmplifier() + 1;
    }

    public static int speedLevel() {
        return potionLevel(Potion.moveSpeed);
    }

    public static int miningFatigueLevel() {
        return potionLevel(Potion.digSlowdown);
    }

    public static double perSpeedLevel(double d) {
        return (double) speedLevel() * d;
    }

    public static int currentSlot() {
        return mc.player.getInventory().getSelectedSlot();
    }

    public static void setSlot(int slot, boolean sync) {
        mc.player.getInventory().setSelectedSlot(slot);
        if (sync) {
            syncCurrentPlayItem();
        }
    }

    public static void sendSlot(int slot) {
        sendingSlot = true;
        PacketUtils.send(new ServerboundSetCarriedItemPacket(slot));
        sendingSlot = false;
    }

    public static void syncCurrentPlayItem() {
        ((IPlayerControllerMP) mc.gameMode).invokeSyncCurrentPlayItem();
    }

    public static boolean holding(Item item) {
        ItemStack itemStack = mc.player.getMainHandItem();
        return itemStack != null && itemStack.getItem() == item;
    }

    public static boolean holdingSword() {
        return ItemUtils.isSword(mc.player.getMainHandItem());
    }

    public static boolean holdingWeapon(LivingEntity entity) {
        return ItemUtils.isWeapon(entity.getMainHandItem());
    }

    public static boolean holdingWeapon() {
        return holdingWeapon(mc.player);
    }

    public static boolean holdingScaffoldBlock() {
        return ItemUtils.isScaffoldBlock(mc.player.getMainHandItem());
    }

    public static boolean holdingBlock(Block block) {
        return ItemUtils.isBlock(mc.player.getMainHandItem(), block);
    }

    public static boolean holdingBlock() {
        return ItemUtils.isBlock(mc.player.getMainHandItem());
    }

    public static boolean holdingThrowable() {
        return ItemUtils.isThrowable(mc.player.getMainHandItem());
    }

    public static boolean holdingTool() {
        return ItemUtils.isTool(mc.player.getMainHandItem());
    }

    public static boolean holdingSharpness() {
        ItemStack itemStack = mc.player.getMainHandItem();
        return itemStack != null && xyz.daikirai.compat.LegacyEnchants.sharpness(itemStack) > 0;
    }

    public static boolean isEating(Player player) {
        if (mc.player.isUsingItem()) {
            ItemUseAnimation action = player.getUseItem().getUseAnimation();
            return action == ItemUseAnimation.EAT || action == ItemUseAnimation.DRINK;
        }
        return false;
    }

    public static boolean isBlocking() {
        Module killAura = ModuleManager.get("KillAura");
        if (killAura != null && killAura.isFakeBlocking() && holdingSword()) {
            return true;
        }
        return mc.player.isUsingItem() && mc.player.getUseItem().getUseAnimation() == ItemUseAnimation.BLOCK;
    }

    public static void clearEmptyStacks() {
        for (int i = 0; i < 9; ++i) {
            ItemStack itemStack = mc.player.getInventory().getItem(i);
            if (itemStack == null || itemStack.getCount() > 0) continue;
            mc.player.getInventory().setItem(i, ItemStack.EMPTY);
        }
    }

    public static void swing(boolean packetOnly, boolean resetEquip) {
        if (packetOnly) {
            PacketUtils.send(ServerboundPunchPacket.INSTANCE);
        } else {
            xyz.daikirai.compat.LegacyPlayer.swing(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
            if (resetEquip) {
                xyz.daikirai.compat.LegacyRender.resetEquippedProgress();
            }
        }
    }

    public static void attack(Entity entity, boolean packetSwing) {
        attacking = true;
        swing(packetSwing, false);
        mc.gameMode.attack(mc.player, entity);
        attacking = false;
        ClickUtils.onAttackClick();
    }

    public static void clickMouse() {
        ((IMinecraft) mc).invokeClickMouse();
    }

    public static void rightClickMouse() {
        ((IMinecraft) mc).invokeRightClickMouse();
    }

    public static void restartSwing() {
        LocalPlayer p = mc.player;
        int n = xyz.daikirai.compat.LegacyPotions.has(p, Potion.digSpeed) ? 6 - (1 + xyz.daikirai.compat.LegacyPotions.get(p, Potion.digSpeed).getAmplifier()) : (xyz.daikirai.compat.LegacyPotions.has(p, Potion.digSlowdown) ? 6 + (1 + xyz.daikirai.compat.LegacyPotions.get(p, Potion.digSlowdown).getAmplifier()) * 2 : 6);
        if (!p.isSwinging() || xyz.daikirai.compat.LegacyEntity.swingProgress(p) >= n / 2 || xyz.daikirai.compat.LegacyEntity.swingProgress(p) < 0) {
            p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
        }
    }

    public static void sendChatMessage(String s) {
        mc.player.connection.sendChat(s);
    }

    public static void sendPlace(MovingObjectPosition hit, ItemStack itemStack) {
        float fx = (float) (hit.hitVec.x - (double) hit.getBlockPos().getX());
        float fy = (float) (hit.hitVec.y - (double) hit.getBlockPos().getY());
        float fz = (float) (hit.hitVec.z - (double) hit.getBlockPos().getZ());
        PacketUtils.send(xyz.daikirai.compat.LegacyPackets.useItem(hit.getBlockPos(), xyz.daikirai.compat.LegacyPackets.directionValue(hit), itemStack, fx, fy, fz));
    }

    public static void place(MovingObjectPosition hit, ItemStack itemStack) {
        float fx = (float) (hit.hitVec.x - (double) hit.getBlockPos().getX());
        float fy = (float) (hit.hitVec.y - (double) hit.getBlockPos().getY());
        float fz = (float) (hit.hitVec.z - (double) hit.getBlockPos().getZ());
        PacketUtils.send(xyz.daikirai.compat.LegacyPackets.useItem(hit.getBlockPos(), xyz.daikirai.compat.LegacyPackets.directionValue(hit), itemStack, fx, fy, fz));
        if (!isCreative()) {
            itemStack.useOn(new net.minecraft.world.item.context.UseOnContext(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, (net.minecraft.world.phys.BlockHitResult) hit.toHitResult()));
            if (itemStack.getCount() <= 0) {
                ForgeEventFactory.onPlayerDestroyItem(mc.player, itemStack);
            }
        }
    }

    public static boolean canRightClick() {
        return ((xyz.daikirai.mixin.IMinecraft) mc).getRightClickDelayTimer() <= 0;
    }

    public static double blockReach() {
        return xyz.daikirai.compat.LegacyPlayer.reach(mc.player);
    }

    public static double vanillaReach() {
        return false ? 6.0 : 3.0;
    }

    public static double attackReach() {
        if (false) {
            return 6.0;
        }
        Module reach = ModuleManager.enabled("Reach");
        if (reach != null) {
            return MathUtils.randomBetween((SliderSetting) ModuleManager.setting(reach, "Min"), (SliderSetting) ModuleManager.setting(reach, "Max"));
        }
        return 3.0;
    }

    public static boolean isCreative() {
        return mc.player.getAbilities().instabuild;
    }

    public static boolean isAdventure() {
        return !mc.player.getAbilities().mayBuild;
    }

    public static Direction facing() {
        return xyz.daikirai.compat.LegacyPackets.direction(mc.player);
    }

    public static MovingObjectPosition rayTraceFrom(double range, double x, double y, double z, float yaw, float pitch) {
        Vec3 from = eyes(x, y, z);
        Vec3 dir = RotationUtils.getVectorForRotation(yaw, pitch);
        Vec3 to = from.add(dir.x * range, dir.y * range, dir.z * range);
        return xyz.daikirai.compat.LegacyWorld.rayTraceBlocks(mc.level, from, to, false, false, false);
    }

    public static MovingObjectPosition rayTraceBlocks(Entity entity) {
        return rayTraceBlocks(4.5, entity.getYRot(), entity.getXRot());
    }

    public static MovingObjectPosition rayTraceBlocks(double range, float yaw, float pitch) {
        return rayTraceFrom(range, mc.player.getX(), mc.player.getY(), mc.player.getZ(), yaw, pitch);
    }

    public static MovingObjectPosition rayTraceBlock(BlockPos pos, Direction facing, double range, float yaw, float pitch) {
        MovingObjectPosition hit = rayTraceBlocks(range, yaw, pitch);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
            return null;
        }
        if (!BlockUtils.samePos(hit.getBlockPos(), pos) || facing != null && hit.sideHit != facing) {
            return null;
        }
        return hit;
    }

    public static boolean canReach(BlockPos pos, double range) {
        float[] r = RotationUtils.toBlock(pos);
        Vec3 from = mc.player.getEyePosition(1.0f);
        Vec3 dir = RotationUtils.getVectorForRotation(r[0], r[1]);
        Vec3 to = from.add(dir.x * range, dir.y * range, dir.z * range);
        AxisAlignedBB box = AxisAlignedBB.from(BlockUtils.getBlock(pos).defaultBlockState().getShape(mc.level, pos).bounds());
        return box != null && xyz.daikirai.compat.LegacyHit.intercept(box, from, to) != null;
    }

    public static boolean rayHits(Entity entity, Object box, float yaw, float pitch, double range) {
        AxisAlignedBB aligned = box instanceof AxisAlignedBB a ? a : AxisAlignedBB.from((net.minecraft.world.phys.AABB) box);
        if (entity == null || !xyz.daikirai.compat.LegacyPlayer.canCollide(entity)) {
            return false;
        }
        Vec3 from = mc.player.getEyePosition(1.0f);
        Vec3 dir = RotationUtils.getVectorForRotation(yaw, pitch);
        Vec3 to = from.add(dir.x * range, dir.y * range, dir.z * range);
        float f = 0.1F;
        aligned = aligned.inflate(f, f, f);
        return xyz.daikirai.compat.LegacyHit.intercept(aligned, from, to) != null;
    }

    public static boolean rayHits(Entity entity, float yaw, float pitch, double range) {
        if (entity == null) {
            return false;
        }
        return rayHits(entity, entity.getBoundingBox(), yaw, pitch, range);
    }

    public static boolean rayHits(Entity entity, double range) {
        float[] r = RotationUtils.toEntityBox(entity);
        return rayHits(entity, r[0], r[1], range);
    }

    public static double rayDistanceSq(Entity entity, Object box, float yaw, float pitch, double range) {
        AxisAlignedBB aligned = box instanceof AxisAlignedBB a ? a : AxisAlignedBB.from((net.minecraft.world.phys.AABB) box);
        if (entity == null || !xyz.daikirai.compat.LegacyPlayer.canCollide(entity)) {
            return -1.0;
        }
        Vec3 from = mc.player.getEyePosition(1.0f);
        Vec3 dir = RotationUtils.getVectorForRotation(yaw, pitch);
        Vec3 to = from.add(dir.x * range, dir.y * range, dir.z * range);
        float f = 0.1F;
        aligned = aligned.inflate(f, f, f);
        MovingObjectPosition hit = xyz.daikirai.compat.LegacyHit.intercept(aligned, from, to);
        if (hit == null) {
            return -1.0;
        }
        return from.distanceToSqr(hit.hitVec);
    }

    public static double rayDistanceSq(Entity entity, float yaw, float pitch, double range) {
        if (entity == null) {
            return -1.0;
        }
        return rayDistanceSq(entity, entity.getBoundingBox(), yaw, pitch, range);
    }

    public static double rayDistanceSq(Entity entity, double range) {
        float[] r = RotationUtils.toEntityBox(entity);
        return rayDistanceSq(entity, r[0], r[1], range);
    }

    public static double rayDistanceSq(Entity entity, double range, boolean toEntity) {
        float yaw;
        float pitch;
        if (toEntity) {
            float[] r = RotationUtils.toEntityBox(entity);
            yaw = r[0];
            pitch = r[1];
        } else {
            yaw = mc.player.getYRot();
            pitch = mc.player.getXRot();
        }
        Vec3 from = mc.player.getEyePosition(1.0f);
        Vec3 dir = RotationUtils.getVectorForRotation(yaw, pitch);
        double dx = dir.x * range;
        double dy = dir.y * range;
        double dz = dir.z * range;
        Vec3 to = from.add(dx, dy, dz);
        List<Entity> list = xyz.daikirai.compat.LegacyWorld.getEntitiesWithinAABBExcludingEntity(mc.level, mc.getCameraEntity(), xyz.daikirai.compat.LegacyHit.addCoord(mc.getCameraEntity().getBoundingBox(), dx, dy, dz).inflate(1.0, 1.0, 1.0));
        for (Entity e : list) {
            if (e != entity || !xyz.daikirai.compat.LegacyPlayer.canCollide(e)) continue;
            float f = 0.1F;
            AxisAlignedBB box = xyz.daikirai.compat.AxisAlignedBB.from(e.getBoundingBox().inflate(f, f, f));
            MovingObjectPosition hit = xyz.daikirai.compat.LegacyHit.intercept(box, from, to);
            if (hit == null) continue;
            return from.distanceToSqr(hit.hitVec);
        }
        return -1.0;
    }

    public static boolean lookingAtInteractable() {
        if (xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult) != null && xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            BlockPos pos = xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).getBlockPos();
            return pos != null && BlockUtils.isInteractable(BlockUtils.getBlock(pos));
        }
        return false;
    }

    public static boolean lookingAtBot() {
        if (xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult) != null && xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY) {
            return BotCheck.isBot(xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).entityHit, false);
        }
        return false;
    }

    public static boolean facingPlayer(LivingEntity entity, float fov) {
        float f2 = RotationUtils.yawBetween(entity.getX(), entity.getZ(), mc.player.getX(), mc.player.getZ());
        double d = MathHelper.wrapAngleTo180_double((double) (f2 - entity.getYRot()));
        return Math.abs(d) <= (double) fov;
    }

    public static boolean awayFromPlayer(LivingEntity entity) {
        double d = mc.player.distanceToSqr(entity);
        return d > 1.0 && !facingPlayer(entity, 90.0f);
    }

    public static boolean inFov(float fov, double x, double z) {
        fov = (float) ((double) fov * 0.5);
        double d = MathHelper.wrapAngleTo180_double((double) ((mc.player.getYRot() - RotationUtils.yawTo(x, z)) % 360.0f));
        if (d > 0.0) {
            return d < (double) fov;
        }
        return d > (double) (-fov);
    }

    public static boolean inFov(float fov, Entity entity) {
        if (fov >= 360.0f) {
            return true;
        }
        Vec3 eyes = mc.player.getEyePosition(1.0f);
        float f = 0.1F;
        AxisAlignedBB box = xyz.daikirai.compat.AxisAlignedBB.from(entity.getBoundingBox().inflate(f, f, f));
        if (box.isVecInside(eyes)) {
            return true;
        }
        return inFov(fov, entity.getX(), entity.getZ());
    }

    public static boolean inFov(float fov, BlockPos pos) {
        if (fov >= 360.0f) {
            return true;
        }
        return inFov(fov, pos.getX(), pos.getZ());
    }

    public static boolean isClicking() {
        Module autoClicker = ModuleManager.enabled("AutoClicker");
        Module killAura = ModuleManager.get("KillAura");
        if (autoClicker != null && ((ButtonSetting) ModuleManager.setting(autoClicker, "Left click")).isToggled()
                || killAura != null && killAura.getTarget() != null && ((ButtonSetting) ModuleManager.setting(killAura, "Require mouse down")).isToggled()) {
            return Mouse.isButtonDown(0);
        }
        return System.currentTimeMillis() - ClickUtils.lastLeftClick < 220L;
    }

    public static boolean matches(Entity entity, int type) {
        if (entity != null) {
            switch (type) {
                case 0:
                    return entity instanceof Player;
                case 1:
                    return entity instanceof Player || xyz.daikirai.module.render.DamageTagsModule.isMob(entity);
                case 2:
                    return true;
            }
        }
        return false;
    }

    public static boolean targetMatches(int type) {
        Module killAura = ModuleManager.get("KillAura");
        Module aimAssist = ModuleManager.get("AimAssist");
        Entity a = killAura != null ? killAura.getTarget() : null;
        Entity b = aimAssist != null && ((ButtonSetting) ModuleManager.setting(aimAssist, "Silent aim")).isToggled() ? aimAssist.getTarget() : null;
        Entity c = xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult) != null ? xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).entityHit : null;
        return matches(a, type) || matches(b, type) || matches(c, type);
    }

    public static boolean isInvisibleUnarmoured(LivingEntity entity) {
        if (!entity.isInvisible()) {
            return false;
        }
        for (int i = 0; i <= 4; ++i) {
            if (xyz.daikirai.compat.LegacyEntity.equipment(entity, i) == null) continue;
            return false;
        }
        return true;
    }

    public static boolean isFriend(Player player) {
        return Friends.isFriend(player.getName().getString());
    }

    public static boolean isEnemy(Player player) {
        return Friends.isEnemy(player.getName().getString());
    }

    public static String username() {
        return Console.nick.isEmpty() ? mc.player.getName().getString() : Console.nick;
    }

    public static String blockHitResult(double damage) {
        int n = (int) Math.round(damage * 1000.0);
        switch (n) {
            case 1904:
            case 2016:
            case 2128:
            case 2240:
            case 2352:
                return "&cUNBLOCKED";
            case 2856:
            case 3024:
            case 3192:
            case 3360:
            case 3528:
                return "&cUNBLOCKED CRIT";
            case 1088:
            case 1152:
            case 1216:
            case 1280:
            case 1344:
                return "&aBLOCKED";
            case 1564:
            case 1656:
            case 1748:
            case 1840:
            case 1932:
                return "&aBLOCKED CRIT";
        }
        return "UNKNOWN";
    }

    public static void ping(float volume, float pitch) {
        Sounds.queue("note.pling", volume, pitch);
    }

    public static void ping() {
        ping(1.0f, 1.0f);
    }

    public static String screenName(net.minecraft.client.gui.screens.Screen screen) {
        if (screen == null) {
            return "";
        }
        if (screen instanceof xyz.daikirai.gui.ClickGui) {
            return "GuiRaven";
        }
        if (screen instanceof xyz.daikirai.gui.HudEditor) {
            return "GuiRavenEdit";
        }
        return screen.getClass().getSimpleName();
    }

    public static Slot chestSlotUnderMouse(ContainerScreen chest, int rows) {
        int n2 = rows / 9;
        int ySize = 114 + n2 * 18;
        int left = (chest.width - 176) / 2;
        int top = (chest.height - ySize) / 2;
        int mx = Mouse.getEventX() * chest.width / mc.getWindow().getWidth();
        int my = chest.height - Mouse.getEventY() * chest.height / mc.getWindow().getHeight() - 1;
        for (Slot slot : mc.player.containerMenu.slots) {
            int x = mx - left;
            int y = my - top;
            if (x < slot.x - 1 || x >= slot.x + 16 + 1 || y < slot.y - 1 || y >= slot.y + 16 + 1) continue;
            return slot;
        }
        return null;
    }

    public static List<String> bookPages() {
        if (mc.gui.screen() instanceof BookViewScreen) {
            ListTag pages = ReflectionHelper.getPrivateValue(BookViewScreen.class, (BookViewScreen) mc.gui.screen(), "bookPages", "field_146483_y");
            if (pages != null) {
                ArrayList<String> list = new ArrayList<String>();
                for (int i = 0; i < pages.size(); ++i) {
                    list.add(pages.getString(i).orElse(""));
                }
                return list;
            }
        }
        return null;
    }
}
