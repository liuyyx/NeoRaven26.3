package xyz.daikirai.script;

import com.mojang.blaze3d.platform.InputConstants;
import xyz.daikirai.event.MotionEvent;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.compat.NeoRavenScreen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.protocol.Packet;
import xyz.daikirai.compat.ClientChatReceivedEvent;
import xyz.daikirai.compat.GuiOpenEvent;
import xyz.daikirai.compat.GuiScreenEvent;
import xyz.daikirai.compat.MouseEvent;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.EntityJoinWorldEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.InputEvent;
import xyz.daikirai.compat.TickEvent;
import xyz.daikirai.compat.KeyCodes;
import xyz.daikirai.NeoRaven;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

public class ScriptEvents {
    static Runnable preUpdate;
    static Function<Object[], Object[]> preMotion;
    static Predicate<Packet> packetSent;
    static Predicate<Packet> packetReceived;
    static Consumer<Entity> worldJoin;
    static BiConsumer<String, Player> antiCheatFlag;
    static BiConsumer<String, Player> bedWarsAlert;
    static NeoRavenScreen openedScreen;

    public static boolean bind(Class<?> clazz) {
        preUpdate = ScriptInvoker.runnable(clazz, "m7a3f19c8e42bd6");
        preMotion = ScriptInvoker.function(clazz, "mc5810fa29d73e4", Object[].class, Object[].class);
        packetSent = ScriptInvoker.predicate(clazz, "mf2946c1e83ab75", Packet.class);
        packetReceived = ScriptInvoker.predicate(clazz, "m63b8ed2f901ca4", Packet.class);
        worldJoin = ScriptInvoker.consumer(clazz, "m18de7b40ac926f", Entity.class);
        antiCheatFlag = ScriptInvoker.biConsumer(clazz, "ma047d95c3e68bf", String.class, Player.class);
        bedWarsAlert = ScriptInvoker.biConsumer(clazz, "m9e2c74a1fd5038", String.class, Player.class);
        return preUpdate != null && preMotion != null && packetSent != null && packetReceived != null && worldJoin != null && antiCheatFlag != null && bedWarsAlert != null;
    }

    @SubscribeEvent
    public void onMouse(MouseEvent mouseEvent) {
        if (mouseEvent.button == -1 && mouseEvent.dwheel == 0) {
            return;
        }
        boolean bl = mouseEvent.buttonstate;
        if (mouseEvent.dwheel > 0) {
            bl = true;
        }
        if (ScriptInvoker.dispatchBoolean(ScriptEvent.MOUSE, mouseEvent.button, bl, mouseEvent.x, mouseEvent.y) == 0) {
            mouseEvent.setCanceled(true);
        }
    }

    public static void antiCheatFlag(String string, Player entityPlayer) {
        antiCheatFlag.accept(string, entityPlayer);
    }

    public static void postMotion() {
        ScriptInvoker.dispatch(ScriptEvent.POST_MOTION);
    }

    @SubscribeEvent
    public void onGuiKey(GuiScreenEvent.KeyboardInputEvent.Post post) {
        ScriptInvoker.dispatch(ScriptEvent.KEY, KeyCodes.legacyName(post.keyCode), post.keyCode,
                post.action != InputConstants.RELEASE, true);
    }

    @SubscribeEvent
    public void onGuiMouse(GuiScreenEvent.MouseInputEvent.Pre pre) {
        if (pre.button == -1 && pre.dwheel == 0) {
            return;
        }
        var mc = NeoRaven.mc;
        int x = (int) mc.mouseHandler.xpos();
        int y = mc.getWindow().getScreenHeight() - (int) mc.mouseHandler.ypos() - 1;
        if (ScriptInvoker.dispatchBoolean(ScriptEvent.MOUSE, pre.button, pre.buttonstate || pre.dwheel > 0, x, y) == 0) {
            pre.setCanceled(true);
        }
    }

    public static Float movementYaw(float f) {
        return ScriptInvoker.dispatchFloat(ScriptEvent.GET_MOVEMENT_YAW, f);
    }

    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent event) {
        if (!ScriptUtil.inGame()) {
            return;
        }
        if (ScriptInvoker.dispatchBoolean(ScriptEvent.CHAT, event.message.getString(), event.type) == 0) {
            event.setCanceled(true);
        }
    }

    public static boolean ircMessage(String string) {
        return ScriptInvoker.dispatchBoolean(ScriptEvent.IRC_MESSAGE, string) != 0;
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        ScriptInvoker.dispatch(ScriptEvent.KEY, KeyCodes.legacyName(event.key), event.key,
                event.action != InputConstants.RELEASE, false);
    }

    public static float[] rotations(float f, float f2) {
        return ScriptInvoker.dispatchFloatArray(ScriptEvent.GET_ROTATIONS, f, f2);
    }

    public static void bedWarsAlert(String string, Player entityPlayer) {
        bedWarsAlert.accept(string, entityPlayer);
    }

    public static void preUpdate() {
        preUpdate.run();
        if (openedScreen != null) {
            ScriptInvoker.dispatch(ScriptEvent.GUI_UPDATE, PlayerUtils.screenName(openedScreen), true);
            openedScreen = null;
        }
        ScriptInvoker.dispatch(ScriptEvent.PRE_UPDATE);
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !ScriptUtil.inGame()) {
            return;
        }
        ScriptInvoker.dispatch(ScriptEvent.RENDER_TICK, event.renderTickTime);
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent event) {
        if (!ScriptUtil.inGame()) {
            return;
        }
        ScriptInvoker.dispatch(ScriptEvent.RENDER_WORLD, event.partialTicks);
    }

    public static void preMotion(MotionEvent e) {
        Object[] objectArray = preMotion.apply(e.toArray());
        e.set(objectArray);
    }

    public static void postPlayerInput() {
        ScriptInvoker.dispatch(ScriptEvent.POST_PLAYER_INPUT);
    }

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent event) {
        if (event.world.isClientSide()) {
            worldJoin.accept(event.entity);
        }
    }

    public static boolean packetSent(Packet packet) {
        return packetSent.test(packet);
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        if (event.gui != null) {
            openedScreen = event.gui instanceof xyz.daikirai.compat.NeoRavenScreen neo ? neo : null;
        } else if (Defaults.mc.gui.screen() != null) {
            openedScreen = null;
            ScriptInvoker.dispatch(ScriptEvent.GUI_UPDATE, PlayerUtils.screenName(Defaults.mc.gui.screen()), false);
        }
    }

    public static boolean packetReceived(Packet packet) {
        return packetReceived.test(packet);
    }

    public static void locraw(String string) {
        ScriptInvoker.dispatch(ScriptEvent.LOCRAW, string);
    }
}
