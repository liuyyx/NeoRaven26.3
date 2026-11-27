package xyz.daikirai.script;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.*;
import xyz.daikirai.compat.ServerboundContainerAckPacket;

public class ScriptPackets extends ScriptDefaults {

    public static ScriptDefaults.CPacket wrapSent(Packet packet) {
        ScriptDefaults.CPacket cPacket;
        try {
            cPacket = packet instanceof ServerboundPunchPacket ? new ScriptDefaults.C0A((byte) 0, (ServerboundPunchPacket) packet)
                    : (packet instanceof ServerboundPlayerCommandPacket ? new ScriptDefaults.C0B((byte) 0, (ServerboundPlayerCommandPacket) packet)
                    : (packet instanceof ServerboundContainerClosePacket ? new ScriptDefaults.C0D((byte) 0, (ServerboundContainerClosePacket) packet)
                    : (packet instanceof ServerboundContainerClickPacket ? new ScriptDefaults.C0E((byte) 0, (ServerboundContainerClickPacket) packet)
                    : (packet instanceof ServerboundContainerAckPacket ? new ScriptDefaults.C0F((byte) 0, (ServerboundContainerAckPacket) packet)
                    : (packet instanceof ServerboundChatPacket ? new ScriptDefaults.C01((byte) 0, (ServerboundChatPacket) packet)
                    : (packet instanceof ServerboundInteractPacket ? new ScriptDefaults.C02((byte) 0, (ServerboundInteractPacket) packet)
                    : (packet instanceof ServerboundMovePlayerPacket ? new ScriptDefaults.C03((byte) 0, (ServerboundMovePlayerPacket) packet)
                    : (packet instanceof ServerboundPlayerActionPacket ? new ScriptDefaults.C07((byte) 0, (ServerboundPlayerActionPacket) packet)
                    : (packet instanceof ServerboundUseItemOnPacket ? new ScriptDefaults.C08((byte) 0, (ServerboundUseItemOnPacket) packet)
                    : (packet instanceof ServerboundSetCarriedItemPacket ? new ScriptDefaults.C09((byte) 0, (ServerboundSetCarriedItemPacket) packet)
                    : (packet instanceof ServerboundSetCreativeModeSlotPacket ? new ScriptDefaults.C10((byte) 0, (ServerboundSetCreativeModeSlotPacket) packet)
                    : (packet instanceof ServerboundPlayerAbilitiesPacket ? new ScriptDefaults.C13((byte) 0, (ServerboundPlayerAbilitiesPacket) packet)
                    : (packet instanceof ServerboundClientCommandPacket ? new ScriptDefaults.C16((byte) 0, (ServerboundClientCommandPacket) packet)
                    : new ScriptDefaults.CPacket(packet))))))))))))));
        } catch (Exception exception) {
            cPacket = null;
        }
        return cPacket;
    }

    public static ScriptDefaults.SPacket wrapReceived(Packet packet) {
        ScriptDefaults.SPacket sPacket;
        try {
            sPacket = packet instanceof ClientboundSetHealthPacket ? new ScriptDefaults.S06((ClientboundSetHealthPacket) packet)
                    : (packet instanceof ClientboundPlayerPositionPacket ? new ScriptDefaults.S08((ClientboundPlayerPositionPacket) packet)
                    : (packet instanceof ClientboundSetHeldSlotPacket ? new ScriptDefaults.S09((ClientboundSetHeldSlotPacket) packet)
                    : (packet instanceof ClientboundSetEntityMotionPacket ? new ScriptDefaults.S12((ClientboundSetEntityMotionPacket) packet)
                    : (packet instanceof ClientboundBlockUpdatePacket ? new ScriptDefaults.S23((ClientboundBlockUpdatePacket) packet)
                    : (packet instanceof ClientboundExplodePacket ? new ScriptDefaults.S27((ClientboundExplodePacket) packet)
                    : (packet instanceof ClientboundSoundPacket ? new ScriptDefaults.S29((ClientboundSoundPacket) packet)
                    : (packet instanceof ClientboundLevelParticlesPacket ? new ScriptDefaults.S2A((ClientboundLevelParticlesPacket) packet)
                    : (packet instanceof ClientboundSetPlayerTeamPacket ? new ScriptDefaults.S3E((ClientboundSetPlayerTeamPacket) packet)
                    : new ScriptDefaults.SPacket(packet)))))))));
        } catch (Exception exception) {
            sPacket = null;
        }
        return sPacket;
    }
}
