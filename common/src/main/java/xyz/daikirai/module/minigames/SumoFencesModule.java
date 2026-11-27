package xyz.daikirai.module.minigames;

import xyz.daikirai.compat.LegacyPos;

import xyz.daikirai.util.PlayerUtils;
import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import xyz.daikirai.client.Chat;
import xyz.daikirai.client.Hypixel;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.DescriptionSetting;
import xyz.daikirai.module.setting.SliderSetting;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import xyz.daikirai.compat.Blocks;
import xyz.daikirai.compat.Potion;
import net.minecraft.world.scores.Score;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.core.BlockPos;
import xyz.daikirai.compat.MovingObjectPosition;
import xyz.daikirai.compat.MouseEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.lwjgl.Mouse;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;

public class SumoFencesModule extends Module {
    public static SliderSetting fenceHeight, blockType;
    public static DescriptionSetting modeDesc;
    private final List<String> maps = Arrays.asList("Sumo", "Space Mine", "White Crystal");
    private static final String SUMO_MODE = "Mode: Sumo Duel";
    private static final List<BlockPos> FENCE = Arrays.asList(xyz.daikirai.compat.LegacyPos.of(9, 65, -2), xyz.daikirai.compat.LegacyPos.of(9, 65, -1), xyz.daikirai.compat.LegacyPos.of(9, 65, 0),
            xyz.daikirai.compat.LegacyPos.of(9, 65, 1), xyz.daikirai.compat.LegacyPos.of(9, 65, 2), xyz.daikirai.compat.LegacyPos.of(9, 65, 3), xyz.daikirai.compat.LegacyPos.of(8, 65, 3), xyz.daikirai.compat.LegacyPos.of(8, 65, 4),
            xyz.daikirai.compat.LegacyPos.of(8, 65, 5), xyz.daikirai.compat.LegacyPos.of(7, 65, 5), xyz.daikirai.compat.LegacyPos.of(7, 65, 6), xyz.daikirai.compat.LegacyPos.of(7, 65, 7), xyz.daikirai.compat.LegacyPos.of(6, 65, 7),
            xyz.daikirai.compat.LegacyPos.of(5, 65, 7), xyz.daikirai.compat.LegacyPos.of(5, 65, 8), xyz.daikirai.compat.LegacyPos.of(4, 65, 8), xyz.daikirai.compat.LegacyPos.of(3, 65, 8), xyz.daikirai.compat.LegacyPos.of(3, 65, 9),
            xyz.daikirai.compat.LegacyPos.of(2, 65, 9), xyz.daikirai.compat.LegacyPos.of(1, 65, 9), xyz.daikirai.compat.LegacyPos.of(0, 65, 9), xyz.daikirai.compat.LegacyPos.of(-1, 65, 9), xyz.daikirai.compat.LegacyPos.of(-2, 65, 9),
            xyz.daikirai.compat.LegacyPos.of(-3, 65, 9), xyz.daikirai.compat.LegacyPos.of(-3, 65, 8), xyz.daikirai.compat.LegacyPos.of(-4, 65, 8), xyz.daikirai.compat.LegacyPos.of(-5, 65, 8), xyz.daikirai.compat.LegacyPos.of(-5, 65, 7),
            xyz.daikirai.compat.LegacyPos.of(-6, 65, 7), xyz.daikirai.compat.LegacyPos.of(-7, 65, 7), xyz.daikirai.compat.LegacyPos.of(-7, 65, 6), xyz.daikirai.compat.LegacyPos.of(-7, 65, 5), xyz.daikirai.compat.LegacyPos.of(-8, 65, 5),
            xyz.daikirai.compat.LegacyPos.of(-8, 65, 4), xyz.daikirai.compat.LegacyPos.of(-8, 65, 3), xyz.daikirai.compat.LegacyPos.of(-9, 65, 3), xyz.daikirai.compat.LegacyPos.of(-9, 65, 2), xyz.daikirai.compat.LegacyPos.of(-9, 65, 1),
            xyz.daikirai.compat.LegacyPos.of(-9, 65, 0), xyz.daikirai.compat.LegacyPos.of(-9, 65, -1), xyz.daikirai.compat.LegacyPos.of(-9, 65, -2), xyz.daikirai.compat.LegacyPos.of(-9, 65, -3), xyz.daikirai.compat.LegacyPos.of(-8, 65, -3),
            xyz.daikirai.compat.LegacyPos.of(-8, 65, -4), xyz.daikirai.compat.LegacyPos.of(-8, 65, -5), xyz.daikirai.compat.LegacyPos.of(-7, 65, -5), xyz.daikirai.compat.LegacyPos.of(-7, 65, -6), xyz.daikirai.compat.LegacyPos.of(-7, 65, -7),
            xyz.daikirai.compat.LegacyPos.of(-6, 65, -7), xyz.daikirai.compat.LegacyPos.of(-5, 65, -7), xyz.daikirai.compat.LegacyPos.of(-5, 65, -8), xyz.daikirai.compat.LegacyPos.of(-4, 65, -8), xyz.daikirai.compat.LegacyPos.of(-3, 65, -8),
            xyz.daikirai.compat.LegacyPos.of(-3, 65, -9), xyz.daikirai.compat.LegacyPos.of(-2, 65, -9), xyz.daikirai.compat.LegacyPos.of(-1, 65, -9), xyz.daikirai.compat.LegacyPos.of(0, 65, -9), xyz.daikirai.compat.LegacyPos.of(1, 65, -9),
            xyz.daikirai.compat.LegacyPos.of(2, 65, -9), xyz.daikirai.compat.LegacyPos.of(3, 65, -9), xyz.daikirai.compat.LegacyPos.of(3, 65, -8), xyz.daikirai.compat.LegacyPos.of(4, 65, -8), xyz.daikirai.compat.LegacyPos.of(5, 65, -8),
            xyz.daikirai.compat.LegacyPos.of(5, 65, -7), xyz.daikirai.compat.LegacyPos.of(6, 65, -7), xyz.daikirai.compat.LegacyPos.of(7, 65, -7), xyz.daikirai.compat.LegacyPos.of(7, 65, -6), xyz.daikirai.compat.LegacyPos.of(7, 65, -5),
            xyz.daikirai.compat.LegacyPos.of(8, 65, -5), xyz.daikirai.compat.LegacyPos.of(8, 65, -4), xyz.daikirai.compat.LegacyPos.of(8, 65, -3), xyz.daikirai.compat.LegacyPos.of(9, 65, -3));
    private BlockState state = Blocks.oak_fence.defaultBlockState();
    private Timer timer;

    public SumoFencesModule(int key) {
        super("Sumo Fences", Category.minigames, key);
    }

    public void link() {
        fenceHeight = (SliderSetting) ModuleManager.setting(this, "Fence height");
        blockType = (SliderSetting) ModuleManager.setting(this, "Block type");
        modeDesc = (DescriptionSetting) ModuleManager.setting(this, "Mode: Oak fence");
    }

    public static List<String> scoreLines() {
        Minecraft mc = Minecraft.getInstance();
        ArrayList<String> out = new ArrayList<>();
        if (mc.level == null) {
            return out;
        }
        Scoreboard sb = mc.level.getScoreboard();
        if (sb == null) {
            return out;
        }
        Objective obj = xyz.daikirai.compat.LegacyScoreboard.sidebar(sb);
        if (obj == null) {
            return out;
        }
        List<net.minecraft.world.scores.PlayerScoreEntry> all =
                new ArrayList<>(xyz.daikirai.compat.LegacyScoreboard.sorted(obj, sb));
        all.removeIf(s -> s == null || s.owner() == null || s.owner().startsWith("#"));
        int start = Math.max(0, all.size() - 15);
        for (int i = start; i < all.size(); i++) {
            String owner = all.get(i).owner();
            out.add(xyz.daikirai.compat.LegacyScoreboard.format(sb, owner));
        }
        return out;
    }

    private boolean inSumo() {
        if (Hypixel.onHypixel()) {
            for (String line : scoreLines()) {
                String s = Chat.strip(line);
                if (s.startsWith("Map:")) {
                    if (!this.maps.contains(s.substring(5))) continue;
                    return true;
                }
                if (!s.equals(SUMO_MODE)) continue;
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        Minecraft mc = Minecraft.getInstance();
        MovingObjectPosition mop;
        if (e.buttonstate && (e.button == 0 || e.button == 1) && Chat.inWorld() && this.inSumo() && (mop = xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult)) != null
                && mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            int x = mop.getBlockPos().getX();
            int z = mop.getBlockPos().getZ();
            for (BlockPos p : FENCE) {
                if (p.getX() != x || p.getZ() != z) continue;
                e.setCanceled(true);
                if (e.button == 0) {
                    PlayerUtils.restartSwing();
                }
                Mouse.poll();
                break;
            }
        }
    }

    @Override
    public void onEnable() {
        this.timer = new Timer();
        this.timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                Minecraft mc = Minecraft.getInstance();
                if (!SumoFencesModule.this.inSumo()) {
                    return;
                }
                outer:
                for (BlockPos p : FENCE) {
                    for (int n = 0; (double) n < fenceHeight.getInput(); ++n) {
                        if (mc.level == null) break outer;
                        BlockPos q = xyz.daikirai.compat.LegacyPos.of(p.getX(), p.getY() + n, p.getZ());
                        if (mc.level.getBlockState(q).getBlock() == Blocks.air) {
                            mc.level.setBlockAndUpdate(q, SumoFencesModule.this.state);
                        }
                    }
                }
            }
        }, 0L, 500L);
    }

    @Override
    public void guiUpdate() {
        switch ((int) blockType.getInput()) {
            case 1:
                this.state = Blocks.oak_fence.defaultBlockState();
                modeDesc.setDesc("Mode: Oak fence");
                break;
            case 2:
                this.state = Blocks.leaves.defaultBlockState();
                modeDesc.setDesc("Mode: Leaves");
                break;
            case 3:
                this.state = Blocks.glass.defaultBlockState();
                modeDesc.setDesc("Mode: Glass");
                break;
            case 4:
                this.state = Blocks.barrier.defaultBlockState();
                modeDesc.setDesc("Mode: Barrier");
        }
    }

    @Override
    public void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        if (this.timer != null) {
            this.timer.cancel();
            this.timer.purge();
            this.timer = null;
        }
        for (BlockPos p : FENCE) {
            for (int n = 0; (double) n < fenceHeight.getInput(); ++n) {
                BlockPos q = xyz.daikirai.compat.LegacyPos.of(p.getX(), p.getY() + n, p.getZ());
                if ((Object) mc.level.getBlockState(q).getBlock() == this.state) {
                    mc.level.setBlockAndUpdate(q, Blocks.air.defaultBlockState());
                }
            }
        }
    }
}
