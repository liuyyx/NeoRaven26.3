package xyz.daikirai.account;

import io.netty.channel.oio.OioEventLoopGroup;
import io.netty.channel.socket.oio.OioSocketChannel;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.util.concurrent.DefaultThreadFactory;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;

public final class ProxyConnections {
    private static final OioEventLoopGroup GROUP = new OioEventLoopGroup(0, new DefaultThreadFactory("Raven proxy", true));

    private ProxyConnections() {
    }

    public static Connection connect(InetAddress address, int port) {
        ProxyConfig config = AccountManager.instance().proxy();
        Socket socket = null;
        try {
            socket = ProxyTunnel.open(config, address.getHostAddress(), port);
            Connection manager = new Connection(PacketFlow.CLIENTBOUND);
            OioSocketChannel channel = new OioSocketChannel(socket);
            channel.pipeline().addLast("timeout", new ReadTimeoutHandler(30));
            Connection.configureSerialization(channel.pipeline(), PacketFlow.CLIENTBOUND, false, null);
            manager.configurePacketHandler(channel.pipeline());
            GROUP.register(channel).syncUninterruptibly();
            return manager;
        } catch (IOException | RuntimeException error) {
            if (socket != null) {
                try {
                    socket.close();
                } catch (IOException ignored) {
                }
            }
            throw new IllegalStateException("Proxy connection failed: " + error.getMessage(), error);
        }
    }
}
