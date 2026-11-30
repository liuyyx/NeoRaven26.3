package xyz.daikirai.via;

import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;

/**
 * Protocol boundary for optional ViaFabricPlus.
 *
 * <p>No Via classes are linked at compile time: the client must run without the optional mod.
 * When Via is present, its protocol info tells us whether the server is on the 1.20.6+
 * movement protocol. Without Via the client is talking its native 26.3 protocol, which always
 * uses that movement format; returning {@code false} there made native servers take the legacy
 * packet-reduction path.</p>
 */
public final class ViaCompatibility {
    /** 1.20.5/1.20.6 protocol number; the movement change landed in this generation. */
    private static final int MOVEMENT_1_20_6 = 766;
    private static Boolean viaPresent;

    private ViaCompatibility() {
    }

    public static boolean usesMovement1206(Connection connection) {
        if (connection == null) {
            return true;
        }
        if (Boolean.FALSE.equals(viaPresent)) {
            return true;
        }
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                return true;
            }
            Class<?> via = Class.forName("com.viaversion.viaversion.api.Via");
            Object api = via.getMethod("getAPI").invoke(null);
            Object user = api.getClass().getMethod("getConnection", java.util.UUID.class)
                    .invoke(api, mc.player.getUUID());
            viaPresent = user != null;
            if (user == null) {
                return true;
            }
            Object info = user.getClass().getMethod("getProtocolInfo").invoke(user);
            int serverProtocol = (Integer) info.getClass().getMethod("getServerProtocolVersion").invoke(info);
            return serverProtocol <= 0 || serverProtocol >= MOVEMENT_1_20_6;
        } catch (Throwable ignored) {
            viaPresent = Boolean.FALSE;
            return true;
        }
    }

}
