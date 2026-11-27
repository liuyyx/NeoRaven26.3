package xyz.daikirai.via;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Placeholder for synthesized 1.8 offhand state. */
public final class ViaOffhand {
    private ViaOffhand() {
    }

    public static ItemStack stack(Player player) { return ItemStack.EMPTY; }
    public static boolean hasLocalSwordPose(LocalPlayer player, ItemStack stack) { return false; }
    public static boolean isSwordPosing(LocalPlayer player, ItemStack stack) { return false; }
    public static boolean supports(LocalPlayer player) { return false; }
    public static boolean useFallback(Minecraft mc) { return false; }
    public static void pollSwap(Minecraft mc) { }
    public static void beginSwordPose(LocalPlayer player, ItemStack stack) { }
    public static void clearSwordPose() { }
    public static void enableInventory(LocalPlayer player) { }
}
