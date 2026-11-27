package xyz.daikirai.compat;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.network.protocol.game.GamePacketTypes;
import net.minecraft.network.protocol.game.ServerGamePacketListener;

/** Legacy transaction acknowledgement kept for script source compatibility. */
public final class ServerboundContainerAckPacket implements Packet<ServerGamePacketListener> {
    private final int windowId;
    private final short actionNumber;
    private final boolean accepted;

    public ServerboundContainerAckPacket(int windowId, short actionNumber, boolean accepted) {
        this.windowId = windowId;
        this.actionNumber = actionNumber;
        this.accepted = accepted;
    }

    public int getWindowId() { return windowId; }
    public short getUid() { return 0; }
    public short getActionNumber() { return actionNumber; }
    public boolean isAccepted() { return accepted; }

    @Override
    public PacketType<? extends Packet<ServerGamePacketListener>> type() {
        return GamePacketTypes.SERVERBOUND_PLAYER_ACTION;
    }

    @Override
    public void handle(ServerGamePacketListener listener) {
    }
}
