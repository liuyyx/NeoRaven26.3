package xyz.daikirai.util;

import xyz.daikirai.compat.LegacyInteractAction;

import xyz.daikirai.compat.LegacyPackets;

import net.minecraft.core.Direction;

import xyz.daikirai.hook.Hooks;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;

public final class PacketUtils {
    private static final Minecraft mc = Minecraft.getInstance();

    public static Packet<?> sending;
    public static Packet<?> sendingNoEvent;
    public static Packet<?> sendingQueued;
    public static Packet<?> sendingSkipScripts;

    public static volatile Packet<?> reprocessing;
    public static boolean sentCloseWindow;
    public static boolean sentOpenInventory;
    public static boolean sentClickWindow;
    public static boolean sentDigging;
    public static boolean sentAnyDigging;
    public static boolean sentBlockPlace;
    public static boolean sentAnyPlacement;
    public static boolean sentInteractAt;
    public static boolean sentUseEntity;
    public static boolean sentAttack;
    public static boolean sentSwing;
    public static int slotChanges;
    public static int serverSlot;
    public static int previousServerSlot;
    public static int lastUse = -1;

    public static boolean sentPlacementPost;
    public static boolean sentUseEntityPost;
    public static int slotPost;
    public static int previousSlotPost;
    public static int slotChangesPost;

    public static long lastPosLook;

    public static long lastExplosion;
    public static long lastVelocity;

    private PacketUtils() {
    }

    public static void send(Packet<?> packet) {
        sending = packet;
        mc.getConnection().send(sending);
        sending = null;
    }

    public static void sendNoEvent(Packet<?> packet) {
        sendingNoEvent = packet;
        send(sendingNoEvent);
        sendingNoEvent = null;
    }

    public static void sendQueued(Packet<?> packet) {
        sendingQueued = packet;
        sendNoEvent(sendingQueued);
        sendingQueued = null;
    }

    public static void sendSkipScripts(Packet<?> packet) {
        sendingSkipScripts = packet;
        send(sendingSkipScripts);
        sendingSkipScripts = null;
    }

    public static void sendThroughLag(Packet<?> packet) {
        if (!Hooks.lagPassesOutbound(packet)) {
            return;
        }
        sendNoEvent(packet);
    }

    public static void receive(Packet<?> packet) {
        Hooks.onReceive(packet, xyz.daikirai.compat.LegacyPackets.networkManager(mc.getConnection()));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void receiveNoEvent(Packet packet) {
        try {
            packet.handle(mc.getConnection());
        } catch (Exception exception) {
        }
    }

    public static void resetLastUse() {
        slotChangesPost = 0;
        lastUse = -1;
    }

    public static void track(Packet<?> packet) {
        if (packet instanceof ServerboundMovePlayerPacket) {
            sentCloseWindow = false;
            sentOpenInventory = false;
            sentClickWindow = false;
            sentDigging = false;
            sentAnyDigging = false;
            sentBlockPlace = false;
            sentAnyPlacement = false;
            sentInteractAt = false;
            sentUseEntity = false;
            sentAttack = false;
            sentSwing = false;
            slotChanges = 0;
        } else if (packet instanceof ServerboundPunchPacket) {
            sentSwing = true;
        } else if (packet instanceof ServerboundInteractPacket) {
            sentUseEntity = true;
            LegacyInteractAction action = LegacyPackets.interactAction(packet);
            if (action == LegacyInteractAction.ATTACK) {
                sentAttack = true;
            } else if (action == LegacyInteractAction.INTERACT_AT) {
                sentInteractAt = true;
            }
        } else if (packet instanceof ServerboundUseItemOnPacket) {
            sentAnyPlacement = true;
            if (xyz.daikirai.compat.LegacyPackets.directionValue(packet) == 255) {
                lastUse = 1;
            } else {
                sentBlockPlace = true;
            }
        } else if (packet instanceof ServerboundPlayerActionPacket) {
            sentAnyDigging = true;
            ServerboundPlayerActionPacket.Action action = ((ServerboundPlayerActionPacket) packet).getAction();
            if (action == ServerboundPlayerActionPacket.Action.RELEASE_USE_ITEM) {
                lastUse = 2;
            } else if (action == ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK || action == ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK || action == ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK) {
                sentDigging = true;
            }
        } else if (packet instanceof ServerboundSetCarriedItemPacket) {
            previousServerSlot = serverSlot;
            serverSlot = ((ServerboundSetCarriedItemPacket) packet).getSlot();
            lastUse = 3;
            ++slotChanges;
        } else if (packet instanceof ServerboundContainerClosePacket) {
            sentCloseWindow = true;
        } else if (packet instanceof ServerboundContainerClickPacket) {
            sentClickWindow = true;
        }
    }

    public static void trackPost(Packet<?> packet) {
        if (packet instanceof ServerboundMovePlayerPacket) {
            sentPlacementPost = false;
            sentUseEntityPost = false;
        } else if (packet instanceof ServerboundInteractPacket) {
            sentUseEntityPost = true;
        } else if (packet instanceof ServerboundUseItemOnPacket) {
            sentPlacementPost = true;
        } else if (packet instanceof ServerboundSetCarriedItemPacket) {
            previousSlotPost = slotPost;
            slotPost = ((ServerboundSetCarriedItemPacket) packet).getSlot();
            ++slotChangesPost;
        }
    }

    public static void trackReceived(Packet<?> packet) {
        if (packet instanceof ClientboundSetHeldSlotPacket) {
            previousServerSlot = serverSlot;
            serverSlot = ((ClientboundSetHeldSlotPacket) packet).slot();
        } else if (packet instanceof ClientboundExplodePacket) {
            ClientboundExplodePacket p = (ClientboundExplodePacket) packet;
            if (mc.player.distanceToSqr(p.center().x, p.center().y, p.center().z) <= 25.0) {
                lastExplosion = System.currentTimeMillis();
            }
        }
    }

    public static boolean noUseOrDig() {
        return !sentUseEntity && !sentAnyDigging;
    }

    public static boolean noInteraction() {
        return !(sentUseEntity || sentAnyPlacement || sentAnyDigging);
    }

    public static boolean noInteractionOrBreak() {
        return !(sentUseEntity || sentAnyPlacement || sentDigging);
    }

    public static boolean noAttackPlaceOrDig() {
        return !(sentAttack || sentAnyPlacement || sentAnyDigging);
    }

    public static boolean isKnockback(ClientboundSetEntityMotionPacket p) {
        return p.movement().y > 0 && p.movement().y < 4500;
    }
}
