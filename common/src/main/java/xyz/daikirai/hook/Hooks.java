package xyz.daikirai.hook;

import xyz.daikirai.compat.LegacyPotions;
import xyz.daikirai.compat.LegacyInput;

import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Direction;

import xyz.daikirai.client.ChatCommands;
import xyz.daikirai.client.Hypixel;
import xyz.daikirai.client.Irc;
import xyz.daikirai.event.MotionEvent;
import xyz.daikirai.gui.Console;
import xyz.daikirai.mixin.IEntityPlayerSP;
import xyz.daikirai.module.Module;
import xyz.daikirai.client.Account;
import xyz.daikirai.script.ScriptEvents;
import xyz.daikirai.script.ScriptManager;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.SettingsModule;
import xyz.daikirai.module.movement.TargetStrafeModule;
import xyz.daikirai.module.render.AntiShuffleModule;
import xyz.daikirai.module.render.CameraModules;
import xyz.daikirai.util.MoveUtils;
import xyz.daikirai.util.PacketQueue;
import xyz.daikirai.util.PacketUtils;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.util.RenderUtils;
import xyz.daikirai.util.RotationManager;
import xyz.daikirai.util.SwapSlot;
import xyz.daikirai.via.ViaCompatibility;
import xyz.daikirai.via.ViaInteractCursor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import xyz.daikirai.compat.ModelPlayer;
import xyz.daikirai.compat.RenderPlayer;
import xyz.daikirai.compat.RendererLivingEntity;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import xyz.daikirai.compat.LayerRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import xyz.daikirai.compat.ThreadQuickExitException;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import xyz.daikirai.compat.Potion;
import xyz.daikirai.compat.MathHelper;
import xyz.daikirai.compat.ForgeHooks;

public final class Hooks {
    private static final Minecraft mc = Minecraft.getInstance();

    private Hooks() {
    }

    private static Module on(String name) {
        return ModuleManager.enabled(name);
    }

    private static Module any(String name) {
        return ModuleManager.get(name);
    }

    public static String renderString(String s) {
        if (s == null) {
            return null;
        }
        Module nameHider = any("Name Hider");
        if (mc.player != null && nameHider != null && nameHider.isEnabled()) {
            String name = Console.nick.isEmpty() ? mc.player.getName().getString() : Console.nick;
            if (s.length() >= name.length()) {
                s = s.replace(name, ChatCommands.nameHider);
            }
        }
        Module antiShuffle = AntiShuffleModule.instance;
        if (antiShuffle != null && antiShuffle.isEnabled()) {
            s = s.replace(AntiShuffleModule.OBFUSCATED, "");
        }
        return s;
    }

    public static void onUpdate() {
        preUpdate();
        float[] rotations = RotationManager.request(RotationManager.lastYaw, RotationManager.lastPitch);
        if (rotations == null) {
            RotationManager.rotating = false;
        } else {
            RotationManager.set(rotations);
            RotationManager.rotating = true;
        }
    }

    private static void preUpdate() {
        Hypixel.tick();
        PlayerUtils.onPlayerUpdate();
        Module m;
        if ((m = on("Chat Commands")) != null) {
            ChatCommands.tick();
        }
        String[] enabledOrder = {"AntiVoid", "Displace", "KillAura", "KillAura2", "Scaffold", "Scaffold2", "SafeWalk", "NoSlow"};
        for (String name : enabledOrder) {
            if ((m = on(name)) != null) m.onPreUpdate();
        }
        if ((m = any("Hitbox")) != null) m.onPreUpdateAlways();
        if ((m = any("AntiFireball")) != null) m.onPreUpdateAlways();
        String[] enabledOrder2 = {"BedAura", "AutoRod", "AutoRodNew", "Bridge Assist", "Long Jump", "InvManager", "ChestAura", "ChestStealer", "WoolWars", "AutoClicker", "AutoRequeue",
                "AutoWho", "Lag Range", "Limbo", "AutoLadder", "Water Bucket", "WTap", "Stasis", "Sprint"};
        for (String name : enabledOrder2) {
            if ((m = on(name)) != null) m.onPreUpdate();
        }
        if (ScriptManager.events != null) {
            ScriptEvents.preUpdate();
        }
    }

    public static boolean onUpdateWalkingPlayer(boolean lastReportedGround) {
        LocalPlayer p = mc.player;
        IEntityPlayerSP acc = (IEntityPlayerSP) p;
        try {
            float yaw;
            float pitch;
            if (RotationManager.rotating) {
                yaw = RotationManager.serverYaw;
                pitch = RotationManager.serverPitch;
            } else if (RotationManager.wasRotating) {
                yaw = RotationManager.serverYaw - RotationManager.serverYaw % 360.0f + p.getYRot() % 360.0f;
                pitch = p.getXRot();
                p.yRotO = yaw;
                p.setYRot(yaw);
            } else {
                yaw = p.getYRot();
                pitch = p.getXRot();
            }
            MotionEvent e = new MotionEvent(p.getX(), p.getBoundingBox().minY, p.getZ(), yaw, pitch, xyz.daikirai.compat.LegacyPackets.onGround(p), p.isSprinting(), p.isShiftKeyDown());
            preMotion(e);
            if (yaw != e.yaw || pitch != e.pitch) {
                RotationManager.serverYaw = yaw = e.yaw;
                RotationManager.serverPitch = pitch = e.pitch;
                RotationManager.rotating = true;
            }
            boolean sprint = e.sprinting;
            if (sprint != acc.getServerSprintState()) {
                if (sprint) {
                    mc.getConnection().getConnection().send(new ServerboundPlayerCommandPacket(p, ServerboundPlayerCommandPacket.Action.START_SPRINTING));
                } else {
                    mc.getConnection().getConnection().send(new ServerboundPlayerCommandPacket(p, ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));
                }
                acc.setServerSprintState(sprint);
            }
            boolean sneak = e.sneaking;
            if (sneak != acc.getServerSneakState()) {
                // 26.3 derives sneaking from the pose/input state, not a C0B packet.
                acc.setServerSneakState(sneak);
            }
            Module freecam = any("Freecam");
            if (mc.getCameraEntity() == p || freecam != null && freecam.isFreecamActive()) {
                float lastYaw = acc.getLastReportedYaw();
                float lastPitch = acc.getLastReportedPitch();
                if (RotationManager.rotating) {
                    RotationManager.updateBody(yaw);
                }
                RotationManager.wasRotating = RotationManager.rotating;
                RotationManager.setLast(yaw, pitch, lastPitch);
                double dx = e.x - acc.getLastReportedPosX();
                double dy = e.y - acc.getLastReportedPosY();
                double dz = e.z - acc.getLastReportedPosZ();
                double dyaw = yaw - lastYaw;
                double dpitch = pitch - lastPitch;
                int ticks = acc.getPositionUpdateTicks();
                boolean modernMovement = ViaCompatibility.usesMovement1206(p.connection.getConnection());
                // The 1.20.6 client reports small position changes and counts the current tick.
                double movementThreshold = modernMovement ? 2.0E-4 * 2.0E-4 : 9.0E-4;
                boolean moved = dx * dx + dy * dy + dz * dz > movementThreshold
                        || (modernMovement ? ticks + 1 : ticks) >= 20;
                boolean rotated = dyaw != 0.0 || dpitch != 0.0;
                if (p.getVehicle() == null) {
                    if (moved && rotated) {
                        p.connection.send(xyz.daikirai.compat.LegacyPackets.movePosRot(e.x, e.y, e.z, yaw, pitch, xyz.daikirai.compat.LegacyPackets.onGround(e), false));
                    } else if (moved) {
                        p.connection.send(xyz.daikirai.compat.LegacyPackets.movePos(e.x, e.y, e.z, xyz.daikirai.compat.LegacyPackets.onGround(e), false));
                    } else if (rotated) {
                        p.connection.send(xyz.daikirai.compat.LegacyPackets.moveRot(yaw, pitch, xyz.daikirai.compat.LegacyPackets.onGround(e), false));
                    } else if (!modernMovement || xyz.daikirai.compat.LegacyPackets.onGround(e) != lastReportedGround) {
                        p.connection.send(new ServerboundMovePlayerPacket.StatusOnly(xyz.daikirai.compat.LegacyPackets.onGround(e), false));
                    }
                } else {
                    p.connection.send(xyz.daikirai.compat.LegacyPackets.movePosRot(p.getDeltaMovement().x, -999.0, p.getDeltaMovement().z, yaw, pitch, xyz.daikirai.compat.LegacyPackets.onGround(e), false));
                    moved = false;
                }
                if (moved) {
                    acc.setLastReportedPosX(e.x);
                    acc.setLastReportedPosY(e.y);
                    acc.setLastReportedPosZ(e.z);
                    acc.setPositionUpdateTicks(0);
                } else {
                    acc.setPositionUpdateTicks(ticks + 1);
                }
                if (rotated) {
                    acc.setLastReportedYaw(yaw);
                    acc.setLastReportedPitch(pitch);
                }
                postMotion();
                return xyz.daikirai.compat.LegacyPackets.onGround(e);
            }
        } catch (Exception exception) {
        }
        return lastReportedGround;
    }

    private static void preMotion(MotionEvent e) {
        PlayerUtils.onPreMotion(e);
        Module m;
        if ((m = on("WTap")) != null) m.onPreMotion(e);
        if ((m = on("BedAura")) != null) m.onPreMotion(e);
        if ((m = any("Tower")) != null) m.onPreMotionAlways(e);
        String[] order = {"AntiVoid", "Scaffold", "NoSlow", "InvMove", "Bhop", "Long Jump", "Speed", "AutoPlace", "Freecam", "NoFall",
                "Speed Builders", "Bed Wars", "AntiCheat", "Duels Stats", "AutoGapple"};
        for (String name : order) {
            if ((m = on(name)) != null) m.onPreMotion(e);
        }
        if (ScriptManager.events != null) {
            ScriptEvents.preMotion(e);
        }
        if ((m = on("Sprint")) != null) m.onPreMotion(e);
    }

    private static void postMotion() {
        String[] order = {"AntiVoid", "Displace", "KillAura", "NoSlow", "InvMove", "AutoBlock", "AutoBlock2", "ChestAura"};
        Module m;
        for (String name : order) {
            if ((m = on(name)) != null) m.onPostMotion();
        }
        if (ScriptManager.events != null) {
            ScriptEvents.postMotion();
        }
    }

    public static void onPlayerSlowdown() {
        Module noSlow = any("NoSlow");
        if (noSlow != null && noSlow.onPlayerSlowdown()) {
            return;
        }
        xyz.daikirai.compat.LegacyInput.setStrafe(mc.player, xyz.daikirai.compat.LegacyInput.strafe(mc.player) * (0.2f));
        xyz.daikirai.compat.LegacyInput.setForward(mc.player, xyz.daikirai.compat.LegacyInput.forward(mc.player) * (0.2f));
    }

    public static void onUpdateEntityActionState() {
        Module m;
        if ((m = on("Jump Reset")) != null) m.onUpdateEntityActionState();
    }

    public static void postPlayerInput() {
        Module m;
        if ((m = any("Scaffold")) != null) m.onPostPlayerInputAlways();
        if ((m = any("Tower")) != null) m.onPostPlayerInputAlways();
        String[] order = {"AntiVoid", "Freecam", "KillAura", "Bhop", "NoSlow", "SafeWalk", "Long Jump", "Dolphin", "AntiAFK", "InvMove",
                "TargetStrafe", "Stasis", "AutoGapple", "Scaffold2", "Velocity2", "Bridge Assist"};
        for (String name : order) {
            if ((m = on(name)) != null) m.onPostPlayerInput();
        }
        if (ScriptManager.events != null) {
            ScriptEvents.postPlayerInput();
        }
        if (!RotationManager.remapMovementInput() || !PlayerUtils.isMoving()) {
            return;
        }
        TargetStrafeModule orbit = TargetStrafeModule.activeOrbit();
        float speed = Math.max(Math.abs(xyz.daikirai.compat.LegacyInput.forward(mc.player)), Math.abs(xyz.daikirai.compat.LegacyInput.strafe(mc.player)));
        if (orbit != null) {
            // Project the world-space orbit into the rotation owner's input basis.
            double relative = Math.toRadians(RotationManager.serverYaw - orbit.orbitDirection());
            xyz.daikirai.compat.LegacyInput.setForward(mc.player, speed * (float) Math.cos(relative));
            xyz.daikirai.compat.LegacyInput.setStrafe(mc.player, speed * (float) Math.sin(relative));
            return;
        }
        float target = MathHelper.wrapAngleTo180_float(MoveUtils.moveYaw(mc.player.getYRot()));
        float bestForward = 0.0f;
        float bestStrafe = 0.0f;
        float best = -1.0f;
        for (float forward = -1.0f; forward <= 1.0f; forward += 1.0f) {
            for (float strafe = -1.0f; strafe <= 1.0f; strafe += 1.0f) {
                if (forward == 0.0f && strafe == 0.0f) continue;
                float yaw = MathHelper.wrapAngleTo180_float(MoveUtils.moveYaw(RotationManager.serverYaw, forward, strafe));
                float diff = Math.abs(MathHelper.wrapAngleTo180_float(target - yaw));
                if (best != -1.0f && !(diff < best)) continue;
                best = diff;
                bestForward = forward;
                bestStrafe = strafe;
            }
        }
        xyz.daikirai.compat.LegacyInput.setForward(mc.player, bestForward * speed);
        xyz.daikirai.compat.LegacyInput.setStrafe(mc.player, bestStrafe * speed);
    }

    public static boolean onJump(LivingEntity entity) {
        if (entity != mc.player) {
            return false;
        }
        lastJumpTick = entity.tickCount;
        mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, 0.42f, mc.player.getDeltaMovement().z));
        if (xyz.daikirai.compat.LegacyPotions.has(mc.player, Potion.jump)) {
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y + ((double) ((float) (xyz.daikirai.compat.LegacyPotions.get(mc.player, Potion.jump).getAmplifier() + 1) * 0.1f)), mc.player.getDeltaMovement().z));
        }
        if (mc.player.isSprinting()) {
            TargetStrafeModule orbit = TargetStrafeModule.activeOrbit();
            float f = (orbit == null ? RotationManager.movementYaw() : orbit.orbitDirection()) * ((float) Math.PI / 180);
            float f2 = 0.2f;
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x - ((double) (MathHelper.sin(f) * f2)), mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
            mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z + ((double) (MathHelper.cos(f) * f2))));
        }
        mc.player.setOnGround(false);
        ForgeHooks.onLivingJump(mc.player);
        return true;
    }

    public static boolean stopOnEdge(Entity entity) {
        if (entity != mc.player) {
            return xyz.daikirai.compat.LegacyPackets.onGround(entity) && entity.isShiftKeyDown() && entity instanceof Player;
        }
        if (!xyz.daikirai.compat.LegacyPackets.onGround(mc.player)) {
            return false;
        }
        if (PlayerUtils.isAirBelow()) {
            Module tower = any("Tower");
            if (tower != null && !tower.allowsSafeWalk()) {
                return false;
            }
            Module scaffold = any("Scaffold");
            if (scaffold != null && scaffold.stopsOnEdge()) {
                return true;
            }
            Module safeWalk = on("SafeWalk");
            if (safeWalk != null && safeWalk.stopsOnEdge()) {
                return true;
            }
        }
        return mc.player.isShiftKeyDown();
    }

    public static float getMovementYaw(Entity entity) {
        return entity == mc.player ? RotationManager.movementYaw() : entity.getYRot();
    }

    public static boolean isBlocking(Player player) {
        if (player == mc.player && fakeBlocking() && PlayerUtils.holdingSword()) {
            return true;
        }
        return player.isUsingItem() && player.getUseItem().getUseAnimation() == ItemUseAnimation.BLOCK;
    }

    public static int getItemInUseCount(Player player, int count) {
        if (player == mc.player && fakeBlocking() && PlayerUtils.holdingSword()) {
            return 1;
        }
        return count;
    }

    private static boolean fakeBlocking() {
        Module killAura = any("KillAura");
        Module autoBlock = any("AutoBlock");
        Module autoBlock2 = any("AutoBlock2");
        return killAura != null && killAura.isFakeBlocking()
                || autoBlock != null && autoBlock.isFakeBlocking()
                || autoBlock2 != null && autoBlock2.isFakeBlocking();
    }

    public static void onAttackSlowdown(Entity target) {
        Module m;
        if ((m = on("Reduce")) != null) {
            m.onAttackSlowdown(target);
            return;
        }
        if ((m = on("KeepSprint")) != null) {
            m.onAttackSlowdown(target);
            return;
        }
        mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x * (0.6), mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z));
        mc.player.setDeltaMovement(new net.minecraft.world.phys.Vec3(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().y, mc.player.getDeltaMovement().z * (0.6)));
        mc.player.setSprinting(false);
    }

    public static void getMouseOver() {
        if (mc.player != null && mc.level != null) {
            Module m;
            if ((m = on("GhostHand")) != null && m.overrideMouseOver()) {
                return;
            }
            if ((m = on("AimAssist")) != null && m.overrideMouseOver()) {
                return;
            }
            // Bridge Assist "Pre place": hold right click and the block lands on the silently aimed
            // face instead of wherever the real view points (raven-bS got this from its rotation event).
            if ((m = on("Bridge Assist")) != null && m.overrideMouseOver()) {
                return;
            }
            Module autoClicker = any("AutoClicker");
            if (autoClicker != null && autoClicker.isClickingForReach() && (m = any("Reach")) != null && m.overrideMouseOver()) {
                return;
            }
        }
        if (mc.gameRenderer != null) {
            // Mouse-over picking is handled by the vanilla game renderer before this hook.
        }
    }

    public static float getHurtCam() {
        return CameraModules.hurtCam();
    }

    public static boolean shouldCameraClip() {
        return CameraModules.shouldCameraClip();
    }

    public static float getRotationPitchHead(LivingEntity entity, float partialTicks) {
        if (entity == null) {
            return 0.0f;
        }
        if (entity != mc.player) {
            return entity.xRotO + (entity.getXRot() - entity.xRotO) * partialTicks;
        }
        return RotationManager.headPitch(entity, partialTicks);
    }

    public static <E extends LivingEntity> void doRenderLayer(RendererLivingEntity<E> renderer, LayerRenderer<E> layer, E e, float f, float f2, float f3, float f4, float f5, float f6, float f7) {
        if (e instanceof AbstractClientPlayer && layer instanceof CapeLayer) {
            xyz.daikirai.client.CapeLayer.render((RenderPlayer) (Object) renderer, (AbstractClientPlayer) e, f3);
            return;
        }
        layer.doRenderLayer(e, f, f2, f3, f4, f5, f6, f7);
    }

    public static boolean spoofingItemAsFist;
    public static boolean resetAnimationProgress;
    public static int stopSpoofTick;
    public static int extraSpoofTicks;
    public static boolean spoofingItem;
    /** {@code ticksExisted} of the last C02 that left the client, -1 before the first attack. */
    public static int lastAttackTick = -1;
    /** {@code ticksExisted} of the local player's last real jump, -1 before the first jump. */
    public static int lastJumpTick = -1;
    /** Target + distance of the local player's last melee attack (client-side prediction). */
    public static Entity lastAttackTarget;
    public static int lastAttackTargetTick = -1;
    public static float lastAttackDistance;

    /** Called from {@code Player#attackTargetEntityWithCurrentItem}; used by the island debug. */
    public static void onAttackTarget(Entity target) {
        lastAttackTarget = target;
        lastAttackTargetTick = mc.player == null ? -1 : mc.player.tickCount;
        lastAttackDistance = target == null || mc.player == null ? 0.0F : mc.player.distanceTo(target);
    }

    public static ItemStack getItemToRender(ItemStack itemStack) {
        Object object = spoofedItem();
        if (object != null) {
            resetAnimationProgress = true;
            spoofingItem = true;
            if (object.equals(0)) {
                itemStack = null;
                spoofingItemAsFist = true;
            } else {
                itemStack = (ItemStack) object;
            }
        } else {
            if (spoofingItem) {
                itemStack = mc.player.getMainHandItem();
                stopSpoofTick = mc.player.tickCount;
                extraSpoofTicks = 5;
            }
            if (extraSpoofTicks > 0) {
                resetAnimationProgress = true;
                if (mc.player.tickCount != stopSpoofTick) {
                    ++stopSpoofTick;
                    --extraSpoofTicks;
                }
            }
            spoofingItemAsFist = false;
            spoofingItem = false;
        }
        return itemStack;
    }

    private static Object spoofedItem() {
        Module autoSwap = any("AutoSwap");
        Module scaffold = any("Scaffold");
        if (autoSwap != null && toggled(autoSwap, "Spoof item") && SwapSlot.Scaffold.slot != -1 && scaffold != null && scaffold.isScaffolding()) {
            if (SwapSlot.Scaffold.slot == mc.player.getInventory().getSelectedSlot()) {
                return null;
            }
            ItemStack itemStack = SwapSlot.Scaffold.getItemStack();
            return itemStack == null ? Integer.valueOf(0) : itemStack;
        }
        Module autoTool = any("AutoTool");
        if (autoTool != null && autoTool.spoofedSlot() != -1 && toggled(autoTool, "Spoof item")) {
            ItemStack itemStack = mc.player.getInventory().getItem(autoTool.spoofedSlot());
            return itemStack == null ? Integer.valueOf(0) : itemStack;
        }
        Module longJump = any("Long Jump");
        if (longJump != null && longJump.spoofedSlot() != -1) {
            ItemStack itemStack = mc.player.getInventory().getItem(longJump.spoofedSlot());
            return itemStack == null ? Integer.valueOf(0) : itemStack;
        }
        return null;
    }

    private static boolean toggled(Module m, String setting) {
        return ((xyz.daikirai.module.setting.ButtonSetting) ModuleManager.setting(m, setting)).isToggled();
    }

    public static float setAnimationProgress(float f) {
        if (resetAnimationProgress) {
            resetAnimationProgress = false;
            return 0.0f;
        }
        return f;
    }

    public static void updateModelVisibilities(AbstractClientPlayer player, ModelPlayer model) {
        if (player == mc.player && spoofingItemAsFist) {
            
        }
    }

    /**
     * True for client-to-server packets. In singleplayer the integrated server shares
     * {@code NetworkManager}, so its server-to-client writes hit {@link #onSend} too; a module that
     * holds a packet for later would then put a clientbound packet back on the wire and the server
     * would die on the handler cast. Only real outbound traffic belongs in these hooks.
     */
    private static boolean serverbound(Packet<?> packet) {
        return packet != null && packet.getClass().getName().contains(".client.");
    }

    public static boolean onSend(Packet<?> packet) {
        if (!serverbound(packet)) {
            return true;
        }
        if (packet instanceof ServerboundInteractPacket) {
            // Before any module or queue sees it: the cursor has to be legal for the translated client.
            ViaInteractCursor.clamp((ServerboundInteractPacket) packet);
        }
        if (packet == PacketUtils.sendingNoEvent) {
            if (packet == PacketUtils.sendingQueued) {
                return true;
            }
            return finalSendCheck(packet);
        }
        PacketUtils.track(packet);
        if (ScriptManager.events != null && PacketUtils.sendingSkipScripts != packet && !ScriptEvents.packetSent(packet)) {
            return false;
        }
        // Runs before the per-type blocks: the disabler swallows and replays inventory packets.
        Module disabler = on("Disabler");
        if (disabler != null && !disabler.onSendPacket(packet)) {
            return false;
        }
        if (packet instanceof ServerboundChatPacket) {
            String s = ((ServerboundChatPacket) packet).message();
            if (!s.isEmpty() && s.charAt(0) == '/' && !Hypixel.onHypixel() && !Account.isDev() && s.startsWith("/packetdebugger")) {
                return false;
            }
            if (ModuleManager.chatCommands.isEnabled() && ChatCommands.handle(s)) {
                return false;
            }
            if (PacketUtils.sending != packet && Irc.onChat(s)) {
                return false;
            }
            Module m;
            if ((m = on("Chat Bypass")) != null && !m.onSendPacket(packet)) {
                return false;
            }
        }
        Module m;
        if ((m = on("Freecam")) != null && !m.onSendPacket(packet)) {
            return false;
        }
        if ((m = on("KillAura")) != null && !m.onSendPacket(packet)) {
            return false;
        }
        // AutoGapple queues everything it is allowed to see while eating; the module itself keeps
        // the login/chat/slot-change whitelist, so this has to run before the per-type blocks.
        if ((m = on("AutoGapple")) != null && !m.onSendPacket(packet)) {
            return false;
        }
        if (packet instanceof ServerboundMovePlayerPacket) {
            if ((m = on("AutoPlace")) != null) {
                m.onSendPacket(packet);
            }
            if ((m = any("Stasis")) != null && !m.onSendPacketAlways(packet)) {
                return false;
            }
        } else if (packet instanceof ServerboundSetCarriedItemPacket) {
            if ((m = on("BedAura")) != null && !m.onSendPacket(packet)) {
                return false;
            }
            if ((m = on("AutoRod")) != null) {
                m.onSendPacket(packet);
            }
            if ((m = on("Hit Select")) != null) {
                m.onSendPacket(packet);
            }
        } else if (packet instanceof ServerboundPlayerActionPacket) {
            String[] cancelling = {"NoSlow", "BedAura", "AutoPlace"};
            for (String name : cancelling) {
                if ((m = on(name)) != null && !m.onSendPacket(packet)) {
                    return false;
                }
            }
            if ((m = on("Freeze")) != null) {
                m.onSendPacket(packet);
            }
        } else if (packet instanceof ServerboundUseItemOnPacket) {
            String[] cancelling = {"NoSlow", "BedAura", "AutoPlace", "FastPlace"};
            for (String name : cancelling) {
                if ((m = on(name)) != null && !m.onSendPacket(packet)) {
                    return false;
                }
            }
            if ((m = on("AntiKnockback")) != null) {
                m.onSendPacket(packet);
            }
            if ((m = on("AutoRod")) != null) {
                m.onSendPacket(packet);
            }
            PlayerUtils.onPlace((ServerboundUseItemOnPacket) packet);
        } else if (packet instanceof ServerboundInteractPacket) {
            if ((m = on("Hit Select")) != null) {
                m.onSendPacket(packet);
            }
            if ((m = on("Freeze")) != null) {
                m.onSendPacket(packet);
            }
            // Ticks the server received an attack in, so macros can keep their own actions out of
            // the same tick (an attack and a use/item change in one tick is what anti-cheats read
            // as a multi-action).
            lastAttackTick = mc.player == null ? -1 : mc.player.tickCount;
        } else if (packet instanceof ServerboundPunchPacket) {
            if ((m = on("AutoPlace")) != null && !m.onSendPacket(packet)) {
                return false;
            }
        } else if (packet instanceof ServerboundClientCommandPacket || packet instanceof ServerboundContainerClosePacket || packet instanceof ServerboundContainerClickPacket) {
            if ((m = on("InvMove")) != null && !m.onSendPacket(packet)) {
                return false;
            }
        } else if (packet instanceof ServerboundPlayerCommandPacket) {
            if ((m = on("WTap")) != null) {
                m.onSendPacket(packet);
            }
        }
        if ((m = on("AutoBlock")) != null) {
            m.onSendPacket(packet);
        }
        if (!lagPassesOutbound(packet)) {
            return false;
        }
        return finalSendCheck(packet);
    }

    public static boolean finalSendCheck(Packet<?> packet) {
        PacketUtils.trackPost(packet);
        boolean send = true;
        Module killAura;
        if (packet instanceof ServerboundSetCarriedItemPacket && (killAura = on("KillAura")) != null && !killAura.allowHeldItemPacket()) {
            send = false;
        }
        if (send && packet instanceof ServerboundInteractPacket) {
            ServerboundInteractPacket interaction = (ServerboundInteractPacket) packet;
            xyz.daikirai.module.render.WeaponWispsModule.attackPacket(interaction);
            xyz.daikirai.module.render.FuriahHitEffectModule.attackPacket(interaction);
        }
        if (send && packet instanceof ServerboundUseItemOnPacket)
            xyz.daikirai.module.player.ChestAuraModule.interacted(xyz.daikirai.compat.LegacyPackets.blockPos(packet));
        return send;
    }

    public static boolean lagPassesOutbound(Packet<?> packet) {
        Module m;
        if ((m = on("Lag Range")) != null && !m.onSendPacket(packet)) {
            return false;
        }
        if ((m = on("Fake Lag")) != null && !m.onSendPacket(packet)) {
            return false;
        }
        if (PacketQueue.active && !PacketQueue.hold(packet)) {
            return false;
        }
        return true;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void onReceive(Packet packet, Object handler) {
        PacketListener listener = handler instanceof PacketListener pl ? pl : mc.getConnection();
        PacketUtils.trackReceived(packet);
        Module m;
        if ((m = any("Latency Alerts")) != null) m.onPacketReceivedAlways();
        if (ScriptManager.events != null && !ScriptEvents.packetReceived(packet)) {
            return;
        }
        if ((m = on("AntiCheat")) != null) {
            m.onReceivePacket(packet, listener);
        }
        if ((m = on("AntiVoid")) != null) {
            m.onReceivePacket(packet, listener);
        }
        String[] cancelling = {"Freeze", "AntiKnockback", "Backtrack"};
        for (String name : cancelling) {
            if ((m = on(name)) != null && !m.onReceivePacket(packet, listener)) {
                return;
            }
        }
        if (packet instanceof ClientboundPlayerPositionPacket && mc.player != null) {
            PacketUtils.lastPosLook = System.currentTimeMillis();
        }
        if (packet instanceof ClientboundPlayerPositionPacket && (m = on("Flag Detector")) != null) {
            m.onReceivePacket(packet, listener);
        }
        if (packet instanceof ClientboundSetEntityMotionPacket && (m = on("Flag Detector")) != null) {
            m.onReceivePacket(packet, listener);
        }
        if (packet instanceof ClientboundPlayerPositionPacket && (m = any("NoRotate")) != null && !m.onReceivePacketAlways(packet, listener)) {
            return;
        }
        if (packet instanceof ClientboundSetTimePacket) {
            if ((m = on("Weather")) != null && !m.onReceivePacket(packet, listener)) {
                return;
            }
        } else if (packet instanceof ClientboundSetEntityMotionPacket) {
            ClientboundSetEntityMotionPacket p = (ClientboundSetEntityMotionPacket) packet;
            if (mc.player != null && xyz.daikirai.compat.LegacyPackets.id(p) == xyz.daikirai.compat.LegacyPackets.id(mc.player)) {
                if ((m = any("Stasis")) != null) m.onVelocityAlways();
                // Velocity2 owns the knockback when it holds/scales it; nothing after it should
                // see a packet that was deliberately cancelled.
                if ((m = on("Velocity2")) != null && !m.onReceivePacket(packet, listener)) {
                    return;
                }
                if ((m = on("AutoGapple")) != null) m.onReceivePacket(packet, listener);
                if (cancelsKnockback()) {
                    return;
                }
                if ((m = on("BedAura")) != null && !m.onReceivePacket(packet, listener)) {
                    return;
                }
                if (blinkCancelsKnockback()) {
                    return;
                }
                if (PacketUtils.isKnockback(p)) {
                    long l = System.currentTimeMillis();
                    String[] order = {"AutoBlock", "Jump Reset", "Hit Select", "KillAura", "AutoClicker"};
                    for (String name : order) {
                        if ((m = on(name)) != null) m.onKnockback(p, l);
                    }
                    PacketUtils.lastVelocity = l;
                }
            }
        } else if (packet instanceof ClientboundEntityEventPacket) {
            if ((m = on("Hit Select")) != null) {
                m.onReceivePacket(packet, listener);
            }
        } else if (packet instanceof ClientboundUpdateMobEffectPacket) {
            if ((m = on("AntiDebuff")) != null) {
                ClientboundUpdateMobEffectPacket p = (ClientboundUpdateMobEffectPacket) packet;
                if (mc.player != null && xyz.daikirai.compat.LegacyPackets.id(p) == xyz.daikirai.compat.LegacyPackets.id(mc.player) && xyz.daikirai.module.render.AntiDebuffModule.onEffect(p)) {
                    return;
                }
            }
        } else if (packet instanceof ClientboundBlockUpdatePacket) {
            if ((m = on("Bed Wars")) != null) {
                m.onReceivePacket(packet, listener);
            }
        } else if (packet instanceof ClientboundExplodePacket) {
            if ((m = on("Long Jump")) != null && !m.onReceivePacket(packet, listener)) {
                return;
            }
            if ((m = on("BedAura")) != null && !m.onReceivePacket(packet, listener)) {
                return;
            }
            if (cancelsKnockback()) {
                return;
            }
            if (blinkCancelsKnockback()) {
                return;
            }
            if ((m = on("Jump Reset")) != null) {
                m.onReceivePacket(packet, listener);
            }
        } else if (packet instanceof ClientboundContainerSetSlotPacket || packet instanceof ClientboundContainerSetContentPacket) {
            if ((m = on("KillAura")) != null && !m.onReceivePacket(packet, listener)) {
                return;
            }
        }
        try {
            packet.handle(listener);
        } catch (ThreadQuickExitException threadQuickExitException) {
        }
    }

    private static boolean cancelsKnockback() {
        Module scaffold = any("Scaffold");
        if (scaffold == null || !scaffold.isScaffolding()) {
            return false;
        }
        if (!toggled(scaffold, "Cancel knockback")) {
            return false;
        }
        Module tower = any("Tower");
        return tower != null && tower.isTowering() || PlayerUtils.isMoving();
    }

    private static boolean blinkCancelsKnockback() {
        Module blink = any("Blink");
        return blink != null && blink.isBlinking() && toggled(blink, "Cancel knockback");
    }

    public static boolean movementFixSetting() {
        return SettingsModule.movementFix != null && SettingsModule.movementFix.isToggled();
    }

    static void updateResolution() {
        RenderUtils.updateResolution();
    }
}
