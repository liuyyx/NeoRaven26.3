package xyz.daikirai.module.player.antivoid;

import xyz.daikirai.compat.LegacyInput;

import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.player.AntiVoidModule;
import xyz.daikirai.util.MoveUtils;
import xyz.daikirai.util.PlayerUtils;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import xyz.daikirai.compat.AxisAlignedBB;
import net.minecraft.core.BlockPos;

import java.util.List;

/**
 * Rise {@code VulcanAntiVoid}.
 *
 * <p>Same state machine as upstream: while the player is falling with nothing below, every air
 * block underneath him gets a huge collision slab (so the client physically "lands" on the void
 * floor), the movement input is forced to +1 / -1 forward every other tick, {@code Speed} is
 * toggled off for the duration and jumping is suppressed. Any of the following ends the state:
 * non-air collision, sneaking, horizontal collision, {@code ClientboundPlayerPositionPacket}, a world
 * change, or an active Fly / Long Jump.
 *
 * <p>The block slabs are added from {@code MixinBlock}, which calls {@link #mixinCollision}.
 */
public final class AntiVoidVulcan extends AntiVoidMode {
    private static AntiVoidVulcan instance;

    private boolean voidFalling;
    private boolean toggledSpeed;
    private ClientLevel lastWorld;

    public AntiVoidVulcan(AntiVoidModule module) {
        super(module, 2.6, 0.0, 10.0, 0.1);
        instance = this;
    }

    // ------------------------------------------------------------------ //
    // State machine
    // ------------------------------------------------------------------ //

    @Override
    public void onPreUpdate() {
        if (mc.player == null || mc.level == null) {
            reset();
            return;
        }
        if (this.lastWorld != mc.level) {
            this.lastWorld = mc.level;
            reset();
        }
        if (ModuleManager.enabled("Fly") != null || ModuleManager.enabled("Long Jump") != null) {
            this.voidFalling = false;
        }
        if (mc.player.fallDistance > dist() && !groundBelow()) {
            this.voidFalling = true;
        }
        Module speed = ModuleManager.get("Speed");
        if (speed != null) {
            if (speed.isEnabled() && this.voidFalling) {
                this.toggledSpeed = true;
                speed.disable();
            }
            if (!this.voidFalling && !speed.isEnabled() && this.toggledSpeed) {
                speed.enable();
                this.toggledSpeed = false;
            }
        }
    }

    @Override
    public void onPostPlayerInput() {
        if (!this.voidFalling || mc.player == null) {
            return;
        }
        // Rise: MoveUtil.strafe(0.1) + StrafeEvent.setForward(...)
        MoveUtils.strafe(0.1);
        if (mc.player.tickCount % 2 != 1 && PlayerUtils.getForward() == 0.0F) {
            MoveUtils.strafe(0.0);
            PlayerUtils.setForward(-1.0F);
        } else {
            PlayerUtils.setForward(1.0F);
        }
        // Rise: JumpEvent.setJumpMotion(0)
        xyz.daikirai.compat.LegacyInput.setJump(mc.player, false);
    }

    @Override
    public void onReceive(Packet<?> packet) {
        if (packet instanceof ClientboundPlayerPositionPacket) {
            this.voidFalling = false;
        }
    }

    @Override
    public void onDisable() {
        reset();
    }

    private void reset() {
        this.voidFalling = false;
        if (this.toggledSpeed) {
            this.toggledSpeed = false;
            Module speed = ModuleManager.get("Speed");
            if (speed != null && !speed.isEnabled()) {
                speed.enable();
            }
        }
    }

    // ------------------------------------------------------------------ //
    // Block collision (MixinBlock)
    // ------------------------------------------------------------------ //

    /**
     * Called from {@code MixinBlock} for every block whose collision shape is built for the local
     * player. Returns the replacement void-floor shape, or {@code null} to keep vanilla.
     */
    public static VoxelShape mixinCollision(BlockState state, BlockPos pos, CollisionContext context) {
        AntiVoidVulcan mode = instance;
        if (mode == null || !(context instanceof EntityCollisionContext entityContext)
                || entityContext.getEntity() != net.minecraft.client.Minecraft.getInstance().player) {
            return null;
        }
        return mode.onBlock(state, pos);
    }

    private VoxelShape onBlock(BlockState state, BlockPos pos) {
        if (!this.module.isEnabled() || this.module.activeIndex() != AntiVoidModule.VULCAN || mc.player == null) {
            return null;
        }
        if (state.getBlock() instanceof AirBlock) {
            if (this.voidFalling && !mc.player.isShiftKeyDown() && pos.getY() < mc.player.getY()) {
                AxisAlignedBB box = new AxisAlignedBB(-15.0, -1.0, -15.0, 15.0, 1.0, 15.0)
                        .offset(pos.getX(), pos.getY(), pos.getZ());
                if (AxisAlignedBB.from(mc.player.getBoundingBox()).intersectsWith(box)) {
                    return Shapes.create(box.toAABB());
                }
            }
            return null;
        }
        if (this.voidFalling && !mc.player.horizontalCollision) {
            this.voidFalling = false;
        }
        return null;
    }
}
