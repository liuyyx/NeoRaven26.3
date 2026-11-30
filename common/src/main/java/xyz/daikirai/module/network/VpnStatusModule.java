package xyz.daikirai.module.network;

import xyz.daikirai.client.Chat;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;

import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Enumeration;
import java.util.Locale;

/** Reports whether the system has an active VPN tunnel interface. */
public class VpnStatusModule extends Module {
    public VpnStatusModule(int key) {
        super("VPN Status", Category.network, key);
    }

    @Override
    public void onEnable() {
        String tunnel = tunnelInterface();
        if (tunnel == null) {
            Chat.moduleMessage(this, "&cNo active VPN tunnel detected.");
        } else {
            Chat.moduleMessage(this, "&aVPN tunnel active: &f" + tunnel);
        }
    }

    private static String tunnelInterface() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces != null && interfaces.hasMoreElements()) {
                NetworkInterface network = interfaces.nextElement();
                if (!network.isUp() || network.isLoopback()) {
                    continue;
                }
                String name = (network.getName() + " " + network.getDisplayName()).toLowerCase(Locale.ROOT);
                if (name.contains("vpn") || name.startsWith("tun") || name.startsWith("tap")
                        || name.startsWith("wg") || name.startsWith("ppp") || name.startsWith("utun")
                        || name.contains("wireguard") || name.contains("tailscale")
                        || name.contains("zerotier") || name.contains("nordlynx")
                        || name.contains("mullvad") || name.contains("proton")) {
                    return network.getDisplayName() + " (" + network.getName() + ")";
                }
            }
        } catch (SocketException | SecurityException ignored) {
        }
        return null;
    }
}
