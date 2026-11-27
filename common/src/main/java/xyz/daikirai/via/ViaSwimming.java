package xyz.daikirai.via;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;

/** Placeholder for 1.13 swimming movement. */
public final class ViaSwimming {
    private ViaSwimming() {
    }

    public static ViaSwimming forPlayer(Entity entity) { return null; }
    public boolean updateWater(LocalPlayer player) { return false; }
    public boolean eyesInWater(LocalPlayer player) { return false; }
    public void travel(LocalPlayer player, float strafe, float forward) { }
    public double waterDepth() { return 0.0D; }
}
