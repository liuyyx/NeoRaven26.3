package xyz.daikirai.module.combat;

import xyz.daikirai.compat.LegacyWorld;
import xyz.daikirai.compat.LegacyPlayer;
import xyz.daikirai.compat.LegacyPotions;

import net.minecraft.network.protocol.Packet;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import xyz.daikirai.compat.Potion;
import xyz.daikirai.compat.AxisAlignedBB;
import xyz.daikirai.compat.MathHelper;
import xyz.daikirai.compat.MovingObjectPosition;
import net.minecraft.world.phys.Vec3;
import xyz.daikirai.compat.MouseEvent;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.Setting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.util.RotationUtils;

import java.util.List;

/**
 * Port of Amunix's {@code Velocity} ({@code missu.amunix.client.features.modules.combat.Velocity}).
 *
 * <p>Upstream splits the module into three modes with a component list:</p>
 * <ul>
 *     <li><b>Vanilla</b> — multiply the incoming knockback by a per-axis factor.</li>
 *     <li><b>Cancel</b> — drop the knockback packet outright.</li>
 *     <li><b>Hypixel</b> — the interesting one: the packet is either let through or buffered, and
 *     the knockback is cut afterwards by the {@code AirPush} / {@code AttackReduce} sprint-reset
 *     attacks plus {@code JumpReset} movement. A small state machine
 *     ({@code handleVelocity} / {@code ticksSinceVelocity} / {@code attackCount}) decides how many
 *     ticks the window stays open.</li>
 * </ul>
 *
 * <p>1.20 → 1.8.9 mapping: {@code EntityVelocityUpdateS2CPacket} → {@code ClientboundSetEntityMotionPacket},
 * {@code MoveInputEvent} → {@code onPostPlayerInput} (writes {@code movementInput}),
 * {@code RotationEvent} → {@link Module#getRotations}, {@code PacketLockUtils.attackAndLock} → a
 * one-attack-per-tick guard, {@code ClientData.clientOnGround} → {@code onGround}. The anti-tamper
 * branches ({@code BranchKeys}, {@code bypassProtection}, {@code FakePlayer}) have no equivalent and
 * are dropped; {@code packetManager.freeze} becomes a held packet applied on flush.</p>
 */
final class Velocity2Amunix {

    private static final Minecraft mc = Minecraft.getInstance();

    private static final int MODE_HYPIXEL = 0;
    private static final int MODE_VANILLA = 1;
    private static final int MODE_CANCEL = 2;
    private static final int TARGET_SMART = 0;

    /** Upstream's attack/sprint-reset reach. */
    private static final double ATTACK_RANGE = 3.0D;
    /** Upstream's "illegal player" search radius for AirPush. */
    private static final double AIR_PUSH_RANGE = 11.0D;

    private final Velocity2Module parent;

    final SliderSetting mode;
    final SliderSetting motionXZ;
    final SliderSetting motionY;
    final ButtonSetting buffer;
    final SliderSetting bufferTicks;
    final ButtonSetting bufferUntilGround;
    final ButtonSetting airPush;
    final ButtonSetting attackReduce;
    final ButtonSetting jumpReset;
    final SliderSetting jumpTarget;

    private boolean handleVelocity;
    private int ticksSinceVelocity = -1;
    private int attackCount = -1;
    private boolean buffering;
    private ClientboundSetEntityMotionPacket buffered;
    private int bufferElapsed;
    private float[] jumpRotation;
    private float jumpDifference;
    private boolean needHandleRotation;
    private boolean jumping;
    private boolean wasSprinting;
    private long lastSyntheticAttack;

    Velocity2Amunix(Velocity2Module parent, List<Setting> target) {
        this.parent = parent;
        this.mode = new SliderSetting("Mode", "", "", 0, 0, 2, 1,
                new String[]{"Hypixel", "Vanilla", "Cancel"}, null);
        this.motionXZ = new SliderSetting("Motion XZ", "", "%", 0, 0, 100, 1, null, null);
        this.motionY = new SliderSetting("Motion Y", "", "%", 0, 0, 100, 1, null, null);
        this.buffer = new ButtonSetting("Buffer", true);
        this.bufferTicks = new SliderSetting("Buffer ticks", "", "t", 2, 1, 20, 1, null, null);
        this.bufferUntilGround = new ButtonSetting("Buffer until ground", false);
        this.airPush = new ButtonSetting("AirPush", true);
        this.attackReduce = new ButtonSetting("AttackReduce", true);
        this.jumpReset = new ButtonSetting("JumpReset", true);
        this.jumpTarget = new SliderSetting("JumpReset target", "", "", 0, 0, 1, 1,
                new String[]{"Smart", "Opposite"}, null);
        target.add(this.mode);
        target.add(this.motionXZ);
        target.add(this.motionY);
        target.add(this.buffer);
        target.add(this.bufferTicks);
        target.add(this.bufferUntilGround);
        target.add(this.airPush);
        target.add(this.attackReduce);
        target.add(this.jumpReset);
        target.add(this.jumpTarget);
    }

    // ------------------------------------------------------------------ //
    // Settings helpers
    // ------------------------------------------------------------------ //

    int modeIndex() {
        return (int) Math.round(mode.getInput());
    }

    boolean jumpResetOn() {
        return jumpReset.isToggled();
    }

    /** Island HUD: a knockback packet is being held by the Amunix buffer. */
    boolean holding() {
        return buffering;
    }

    /** Island HUD: how many ticks the held packet still waits. */
    int delayRemaining() {
        if (!buffering) {
            return 0;
        }
        return Math.max(0, (int) Math.round(bufferTicks.getInput()) - bufferElapsed);
    }

    String info() {
        int mode = modeIndex();
        if (mode == MODE_VANILLA) {
            return "Vanilla " + (int) motionXZ.getInput() + "% " + (int) motionY.getInput() + "%";
        }
        if (mode == MODE_CANCEL) {
            return "Cancel";
        }
        return "Hypixel";
    }

    // ------------------------------------------------------------------ //
    // Lifecycle
    // ------------------------------------------------------------------ //

    void reset() {
        handleVelocity = false;
        ticksSinceVelocity = -1;
        attackCount = -1;
        buffering = false;
        buffered = null;
        bufferElapsed = -1;
        jumpRotation = null;
        jumpDifference = 0.0F;
        needHandleRotation = false;
        jumping = false;
    }

    // ------------------------------------------------------------------ //
    // Knockback packet
    // ------------------------------------------------------------------ //

    /** @return whether the packet should be applied by vanilla. */
    boolean onVelocity(ClientboundSetEntityMotionPacket packet) {
        if (mc.player == null) {
            return true;
        }
        int mode = modeIndex();
        double x = packet.movement().x / 8000.0D;
        double y = packet.movement().y / 8000.0D;
        double z = packet.movement().z / 8000.0D;

        if (mode == MODE_CANCEL) {
            return false;
        }
        if (mode == MODE_VANILLA) {
            // The 1.8.9 packet has no setters, so scale and apply it ourselves (same as Expo).
            double scaleH = motionXZ.getInput() / 100.0D;
            double scaleV = motionY.getInput() / 100.0D;
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(x * scaleH, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, y * scaleV, mc.player.getDeltaMovement().z));
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, z * scaleH));
            return false;
        }

        // Hypixel: only real knockbacks (not fall damage / weak nudges / climbing / fluids).
        if (y <= 0.0D || Math.hypot(x, z) < 0.1D
                || mc.player.onClimbable() || mc.player.isInWater() || mc.player.isInLava()) {
            return true;
        }
        attackCount = reduceTicks((int) packet.movement().x, (int) packet.movement().z);

        if (buffer.isToggled()) {
            buffered = packet;
            buffering = true;
            bufferElapsed = 0;
            return false;
        }
        beginWindow(x, z);
        return true;
    }

    /** Upstream's curve from knockback strength to how many ticks the window stays open. */
    private static int reduceTicks(int motionX, int motionZ) {
        double knockback = Math.hypot(motionX, motionZ);
        double ticks = 0.000408163D * knockback + 0.7142857D;
        int result = (int) Math.round(ticks);
        return Math.max(1, Math.min(5, result));
    }

    private void beginWindow(double x, double z) {
        handleVelocity = true;
        ticksSinceVelocity = 0;
        if (jumpResetOn()) {
            computeJumpRotation(x, z);
        }
    }

    private void apply(ClientboundSetEntityMotionPacket packet) {
        mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(packet.movement().x / 8000.0D, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
        mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, packet.movement().y / 8000.0D, mc.player.getDeltaMovement().z));
        mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, packet.movement().z / 8000.0D));
    }

    // ------------------------------------------------------------------ //
    // Tick: window decay + buffer flush
    // ------------------------------------------------------------------ //

    void tick() {
        if (mc.player == null) {
            reset();
            return;
        }
        wasSprinting = mc.player.isSprinting();
        if (ticksSinceVelocity >= 0) {
            ticksSinceVelocity++;
            if (ticksSinceVelocity >= 10) {
                ticksSinceVelocity = -1;
                handleVelocity = false;
            }
            if (attackCount >= 0 && ticksSinceVelocity >= attackCount) {
                handleVelocity = false;
            }
        }
        if (!buffering) {
            return;
        }
        bufferElapsed++;
        int max = (int) Math.round(bufferTicks.getInput());
        boolean delayTillGround = bufferUntilGround.isToggled() && !scaffolding();
        boolean sprinting = mc.player.isSprinting();
        boolean cantSprint = cantSprint();
        boolean ready = delayTillGround
                ? (bufferElapsed >= max || xyz.daikirai.compat.LegacyPackets.onGround(mc.player) || cantSprint)
                : (bufferElapsed >= max || sprinting || cantSprint);
        if (!ready && !xyz.daikirai.compat.LegacyEntity.isDeadOrDying(mc.player)) {
            return;
        }
        ClientboundSetEntityMotionPacket packet = buffered;
        buffering = false;
        buffered = null;
        bufferElapsed = -1;
        if (packet == null) {
            return;
        }
        apply(packet);
        beginWindow(packet.movement().x / 8000.0D, packet.movement().z / 8000.0D);
    }

    private static boolean scaffolding() {
        Module scaffold = ModuleManager.enabled("Scaffold");
        if (scaffold != null) {
            return true;
        }
        return ModuleManager.enabled("Scaffold2") != null;
    }

    /** Upstream's "cannot sprint" check, mapped onto 1.8.9 movement states. */
    private boolean cantSprint() {
        if (mc.player == null) {
            return true;
        }
        return xyz.daikirai.compat.LegacyPotions.has(mc.player, Potion.blindness)
                || xyz.daikirai.compat.LegacyPotions.has(mc.player, Potion.moveSlowdown)
                || mc.player.isShiftKeyDown()
                || mc.player.isPassenger()
                || (mc.player.getFoodData().getFoodLevel() <= 6
                        && !mc.player.getAbilities().mayfly);
    }

    // ------------------------------------------------------------------ //
    // Click: AttackReduce / AirPush
    // ------------------------------------------------------------------ //

    void onMouse(MouseEvent event) {
        if (mc.player == null || mc.gui.screen() != null) {
            return;
        }
        if (event.button != 0 || !event.buttonstate || !handleVelocity) {
            return;
        }
        if (!mc.player.isSprinting() && !wasSprinting) {
            return;
        }
        if (!attackLocked()) {
            return;
        }
        Player raycast = raycastPlayer(ATTACK_RANGE);
        if (raycast != null) {
            if (!attackReduce.isToggled()) {
                return;
            }
            event.setCanceled(true);
            PlayerUtils.attack(raycast, false);
            xyz.daikirai.compat.LegacyPlayer.swing(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x * (0.6D), mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z * (0.6D)));
            mc.player.setSprinting(false);
            return;
        }
        if (!airPush.isToggled()) {
            return;
        }
        Player far = closestFarPlayer(AIR_PUSH_RANGE);
        if (far == null) {
            return;
        }
        event.setCanceled(true);
        PlayerUtils.attack(far, false);
        xyz.daikirai.compat.LegacyPlayer.swing(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
        mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x * (0.6D), mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
        mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z * (0.6D)));
    }

    /** One synthetic attack per tick, standing in for upstream's {@code PacketLockUtils}. */
    private boolean attackLocked() {
        long now = System.currentTimeMillis();
        if (now - lastSyntheticAttack < 45L) {
            return false;
        }
        lastSyntheticAttack = now;
        return true;
    }

    /** Straight-line entity raycast along the player's current rotation. */
    private Player raycastPlayer(double range) {
        Vec3 eyes = mc.player.getEyePosition(1.0F);
        Vec3 look = mc.player.getViewVector(1.0F);
        Vec3 end = eyes.add(look.x * range, look.y * range, look.z * range);
        MovingObjectPosition block = xyz.daikirai.compat.LegacyWorld.rayTraceBlocks(mc.level, eyes, end, false, false, false);
        double blockDistance = block == null ? Double.MAX_VALUE : eyes.distanceTo(block.hitVec);
        Player best = null;
        double bestDistance = Double.MAX_VALUE;
        AxisAlignedBB search = xyz.daikirai.compat.AxisAlignedBB.from(mc.player.getBoundingBox().inflate(range, range, range));
        for (Object object : xyz.daikirai.compat.LegacyWorld.getEntitiesWithinAABBExcludingEntity(mc.level, mc.player, search)) {
            if (!(object instanceof Player) || object == mc.player) {
                continue;
            }
            Player player = (Player) object;
            if (xyz.daikirai.compat.LegacyEntity.isDeadOrDying(player) || player.deathTime != 0) {
                continue;
            }
            AxisAlignedBB box = xyz.daikirai.compat.AxisAlignedBB.from(player.getBoundingBox().inflate(0.1D, 0.1D, 0.1D));
            MovingObjectPosition hit = xyz.daikirai.compat.LegacyHit.intercept(box, eyes, end);
            if (hit == null) {
                continue;
            }
            double distance = eyes.distanceTo(hit.hitVec);
            if (distance > range || distance > blockDistance || distance >= bestDistance) {
                continue;
            }
            bestDistance = distance;
            best = player;
        }
        return best;
    }

    /** Upstream AirPush convention: the nearest player outside 11 blocks (a sprint-reset decoy). */
    private Player closestFarPlayer(double minimum) {
        Player best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Object object : mc.level.players()) {
            Player player = (Player) object;
            if (player == mc.player || xyz.daikirai.compat.LegacyEntity.isDeadOrDying(player) || player.deathTime != 0) {
                continue;
            }
            double distance = mc.player.distanceTo(player);
            if (distance >= minimum && distance < bestDistance) {
                bestDistance = distance;
                best = player;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ //
    // Movement: JumpReset rotation + input overrides
    // ------------------------------------------------------------------ //

    /** Called from the pre-motion rotation poll; returns {@code null} when nothing is wanted. */
    float[] rotations(float yaw, float pitch) {
        if (!jumpResetOn() || !needHandleRotation || jumpRotation == null || mc.player == null) {
            return null;
        }
        // Upstream clears the request whether or not it could rotate this tick.
        needHandleRotation = false;
        if (!xyz.daikirai.compat.LegacyPackets.onGround(mc.player) || Math.abs(jumpDifference) > 45.0F) {
            return null;
        }
        return new float[]{jumpRotation[0], jumpRotation[1]};
    }

    /** Called at the end of {@code updatePlayerMoveState}, i.e. before the player consumes it. */
    void postInput() {
        if (mc.player == null) {
            return;
        }
        if (handleVelocity && (airPush.isToggled() || attackReduce.isToggled())) {
            PlayerUtils.setForward(1.0F);
        }
        if (!jumpResetOn()) {
            return;
        }
        if (ticksSinceVelocity < 0 || ticksSinceVelocity >= 4 || Math.abs(jumpDifference) > 45.0F) {
            jumping = false;
            return;
        }
        if (xyz.daikirai.compat.LegacyPackets.onGround(mc.player)) {
            jumping = true;
            PlayerUtils.setJump(true);
        }
        if (!jumping || jumpRotation == null) {
            return;
        }
        float[] movement = movementInput(jumpRotation[0], jumpDifference);
        if (movement[0] != 0.0F) {
            PlayerUtils.setForward(movement[0]);
        }
        if (movement[1] != 0.0F) {
            PlayerUtils.setStrafe(movement[1]);
        }
    }

    /**
     * Upstream {@code getSmartRotation}: look away from the knockback, or at the point on a nearby
     * player whose yaw is closest to that "away" direction.
     */
    private void computeJumpRotation(double velocityX, double velocityZ) {
        double length = Math.hypot(velocityX, velocityZ);
        if (length < 1.0E-4D) {
            jumpRotation = null;
            jumpDifference = 0.0F;
            needHandleRotation = false;
            return;
        }
        Vec3 eyes = mc.player.getEyePosition(1.0F);
        double awayX = -velocityX / length;
        double awayZ = -velocityZ / length;
        Vec3 awayPoint = new Vec3(mc.player.getX() + awayX, mc.player.getY(), mc.player.getZ() + awayZ);
        float[] away = RotationUtils.toVec(awayPoint);
        float targetYaw = away[0];
        float[] best = null;
        float bestDifference = Float.MAX_VALUE;

        if (jumpTargetIndex() == TARGET_SMART) {
            for (Object object : mc.level.players()) {
                Player player = (Player) object;
                if (player == mc.player || xyz.daikirai.compat.LegacyEntity.isDeadOrDying(player) || player.deathTime != 0) {
                    continue;
                }
                if (mc.player.distanceTo(player) > 6.0D || boxDistance(player) > ATTACK_RANGE) {
                    continue;
                }
                Vec3[] samples = samples(player.getBoundingBox());
                for (Vec3 sample : samples) {
                    double distance = eyes.distanceTo(sample);
                    if (distance > ATTACK_RANGE) {
                        continue;
                    }
                    if (distance > 2.7D && blocked(eyes, sample)) {
                        continue;
                    }
                    float[] rotation = RotationUtils.toVec(sample);
                    float difference = MathHelper.wrapAngleTo180_float(rotation[0] - targetYaw);
                    if (Math.abs(difference) < Math.abs(bestDifference)) {
                        bestDifference = difference;
                        best = rotation;
                    }
                }
            }
        }

        if (best != null) {
            jumpRotation = best;
            jumpDifference = bestDifference;
        } else {
            jumpRotation = new float[]{targetYaw, mc.player.getXRot()};
            jumpDifference = 0.0F;
        }
        needHandleRotation = true;
    }

    private int jumpTargetIndex() {
        return (int) Math.round(jumpTarget.getInput());
    }

    /** Box centre plus the eight corners: enough for a "closest yaw" pick, and cheap. */
    private static Vec3[] samples(net.minecraft.world.phys.AABB box) {
        double cx = (box.minX + box.maxX) / 2.0D;
        double cy = (box.minY + box.maxY) / 2.0D;
        double cz = (box.minZ + box.maxZ) / 2.0D;
        return new Vec3[]{
                new Vec3(cx, cy, cz),
                new Vec3(box.minX, box.minY, box.minZ),
                new Vec3(box.minX, box.minY, box.maxZ),
                new Vec3(box.minX, box.maxY, box.minZ),
                new Vec3(box.minX, box.maxY, box.maxZ),
                new Vec3(box.maxX, box.minY, box.minZ),
                new Vec3(box.maxX, box.minY, box.maxZ),
                new Vec3(box.maxX, box.maxY, box.minZ),
                new Vec3(box.maxX, box.maxY, box.maxZ)
        };
    }

    private boolean blocked(Vec3 from, Vec3 to) {
        return xyz.daikirai.compat.LegacyWorld.rayTraceBlocks(mc.level, from, to, false, false, false) != null;
    }

    private double boxDistance(Entity other) {
        AxisAlignedBB a = xyz.daikirai.compat.AxisAlignedBB.from(mc.player.getBoundingBox());
        AxisAlignedBB b = xyz.daikirai.compat.AxisAlignedBB.from(other.getBoundingBox());
        double dx = Math.max(0.0D, Math.max(a.minX - b.maxX, b.minX - a.maxX));
        double dy = Math.max(0.0D, Math.max(a.minY - b.maxY, b.minY - a.maxY));
        double dz = Math.max(0.0D, Math.max(a.minZ - b.maxZ, b.minZ - a.maxZ));
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Upstream {@code computeMovementForward}: convert the rotation delta into WASD input. */
    private static float[] movementInput(float targetYaw, float difference) {
        float yaw = mc.player == null ? targetYaw : mc.player.getYRot();
        float deltaYaw = MathHelper.wrapAngleTo180_float(targetYaw - yaw);
        if (difference > 22.5F) {
            deltaYaw -= 45.0F;
        } else if (difference < -22.5F) {
            deltaYaw += 45.0F;
        }
        double radians = Math.toRadians(deltaYaw);
        double x = Math.sin(radians);
        double z = Math.cos(radians);
        float forward = z > 0.707D ? 1.0F : z < -0.707D ? -1.0F : 0.0F;
        float strafe = x > 0.707D ? -1.0F : x < -0.707D ? 1.0F : 0.0F;
        return new float[]{forward, strafe};
    }
}
