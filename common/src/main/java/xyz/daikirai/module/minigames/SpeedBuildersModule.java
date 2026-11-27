package xyz.daikirai.module.minigames;

import xyz.daikirai.compat.LegacyWorld;
import xyz.daikirai.compat.LegacyPackets;
import xyz.daikirai.compat.LegacyRender;
import xyz.daikirai.compat.LegacyPos;
import xyz.daikirai.compat.LegacyText;

import net.minecraft.network.protocol.Packet;

import xyz.daikirai.client.Chat;
import xyz.daikirai.client.ClientConfig;
import xyz.daikirai.client.Hypixel;
import xyz.daikirai.client.InfoHud;
import xyz.daikirai.client.Overlay;
import xyz.daikirai.event.MotionEvent;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.util.BlockUtils;
import xyz.daikirai.util.ItemUtils;
import xyz.daikirai.util.PacketUtils;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.util.Render3D;
import xyz.daikirai.util.RenderUtils;
import xyz.daikirai.util.Strings;
import xyz.daikirai.util.Theme;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DaylightDetectorBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.HayBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import xyz.daikirai.compat.gl.LegacyGL;
import net.minecraft.network.chat.HoverEvent;
import xyz.daikirai.compat.Blocks;
import xyz.daikirai.compat.Items;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import xyz.daikirai.compat.AxisAlignedBB;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.core.Direction;
import xyz.daikirai.compat.MovingObjectPosition;
import xyz.daikirai.compat.ClientChatReceivedEvent;
import xyz.daikirai.compat.MouseEvent;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.EntityJoinWorldEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.gl.GL11;

import java.awt.Color;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class SpeedBuildersModule extends Module {
    public static SliderSetting activation, autoPlaceSetting, placeDelay, autoSwapSetting, renderBlocksSetting, showStatsSetting;
    public static ButtonSetting infoHud, saveStats, showTime, strictPlacements;

    public enum AutoPlace {
        Disabled, Hover
    }

    public enum AutoSwap {
        Disabled, Incremental, Hover
    }

    public enum RenderBlocks {
        Disabled, All, Holding, Placeable
    }

    public enum ShowStats {
        Disabled, Chat, Hover
    }

    private static AutoPlace autoPlace = AutoPlace.Disabled;
    private static AutoSwap autoSwap = AutoSwap.Disabled;
    private static RenderBlocks renderBlocks = RenderBlocks.Holding;
    private static ShowStats showStats = ShowStats.Chat;

    private static int ticks, state, lastState;
    private static int judgedAt;
    private static BlockPos center;
    private static Map<BlockPos, BlockState> build;
    private static List<BlockPos> waiting;
    private static String status, theme, themeKey;
    private static int timeTicks;
    private static long timeFadeAt;
    private static ItemStack lastItem;
    private static Map<BlockPos, Integer> highlights;
    private static Map<BlockState, Integer> missing;
    private static boolean auto;
    private static int lastPlaceTick, placeWait;
    private static boolean halfTick = true;
    private static int totalBlocks, blocksLeft;
    private static final Map<String, Double> bestTimes = new HashMap<String, Double>();
    private static final File FILE = new File(ClientConfig.DIR, "speedbuilders.txt");

    public SpeedBuildersModule(int key) {
        super("Speed Builders", Category.minigames, key);
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    public void link() {
        activation = (SliderSetting) ModuleManager.setting(this, "Activation");
        autoPlaceSetting = (SliderSetting) ModuleManager.setting(this, "Auto place");
        placeDelay = (SliderSetting) ModuleManager.setting(this, "Place delay");
        autoSwapSetting = (SliderSetting) ModuleManager.setting(this, "Auto swap");
        renderBlocksSetting = (SliderSetting) ModuleManager.setting(this, "Render blocks");
        showStatsSetting = (SliderSetting) ModuleManager.setting(this, "Show stats");
        infoHud = (ButtonSetting) ModuleManager.setting(this, "Info HUD");
        saveStats = (ButtonSetting) ModuleManager.setting(this, "Save stats");
        showTime = (ButtonSetting) ModuleManager.setting(this, "Show time");
        strictPlacements = (ButtonSetting) ModuleManager.setting(this, "Strict placements");
    }

    private static int facingCase(Direction f) {
        switch (f) {
            case DOWN: return 6;
            case UP: return 5;
            case NORTH: return 1;
            case SOUTH: return 2;
            case WEST: return 3;
            default: return 4;
        }
    }

    private static void findCenter() {
        Minecraft mc = mc();
        for (int i = -5; i <= 5; ++i) {
            next:
            for (int j = -5; j <= 5; ++j) {
                BlockPos pos = xyz.daikirai.compat.LegacyPos.of(mc.player.getX() + (double) i, 71.0, mc.player.getZ() + (double) j);
                BlockState s = mc.level.getBlockState(pos);
                if (s.getBlock() != Blocks.quartz_block || xyz.daikirai.compat.LegacyBlock.meta(s) != 1) continue;
                for (Direction f : Direction.Plane.HORIZONTAL) {
                    if (BlockUtils.getBlock(pos.relative(f)) != Blocks.grass) continue next;
                }
                center = pos;
                return;
            }
        }
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        if (state != 4 || renderBlocks == RenderBlocks.Disabled || highlights == null || !Chat.inWorld()) {
            return;
        }
        for (Map.Entry<BlockPos, Integer> entry : highlights.entrySet()) {
            this.renderBlock(entry.getKey(), entry.getValue());
        }
    }

    private static int pickSlot(ItemStack held, List<Map.Entry<BlockState, Integer>> sorted) {
        Minecraft mc = mc();
        if (sorted.isEmpty() && held == null) {
            for (int i = 0; i < 9; ++i) {
                if (mc.player.getInventory().getItem(i) == null) continue;
                return i;
            }
            return -1;
        }
        if (autoSwap == AutoSwap.Hover && xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult) != null && xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult).typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            BlockPos pos = BlockUtils.placedPos(xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult));
            BlockState expected = build != null ? build.get(pos) : null;
            if (expected != null) {
                for (int n = 0; n < 9; ++n) {
                    if (!matches(mc.player.getInventory().getItem(n), expected)) continue;
                    return n;
                }
            }
        }
        if (lastState == 4 && held != null) {
            for (Map.Entry<BlockState, Integer> entry : sorted) {
                if (!matches(held, entry.getKey())) continue;
                return -1;
            }
        }
        if (lastItem != null && held == null) {
            for (int i = 0; i < 9; ++i) {
                ItemStack stack = mc.player.getInventory().getItem(i);
                if (!ItemUtils.sameItem(lastItem, stack) || lastItem.getDamageValue() != stack.getDamageValue()) continue;
                return i;
            }
        }
        for (Map.Entry<BlockState, Integer> entry : sorted) {
            for (int n = 0; n < 9; ++n) {
                if (!matches(mc.player.getInventory().getItem(n), entry.getKey())) continue;
                return n;
            }
        }
        return -1;
    }

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent e) {
        if (e.entity == mc().player) {
            this.onDisable();
        }
    }

    @Override
    public void onPreMotion(MotionEvent ev) {
        Minecraft mc = mc();
        try {
            ++ticks;
            state = Hypixel.buildBattle();
            if (state == 0) {
                return;
            }
            if (state == 1 || state == 2 || state == 5) {
                if (build != null) {
                    build = null;
                }
                if (waiting != null) {
                    waiting = null;
                }
            }
            switch (state) {
                case 1: {
                    status = "Queueing";
                    break;
                }
                case 2: {
                    status = "Waiting";
                    if (ticks % 2 != 0 || center != null) break;
                    findCenter();
                    break;
                }
                case 3: {
                    List<String> lines;
                    status = "Showing";
                    if (ticks - judgedAt < 10 || ticks % 5 != 0) break;
                    if (center == null) {
                        findCenter();
                        if (center == null) break;
                    }
                    if (build == null) {
                        build = new HashMap<BlockPos, BlockState>();
                    }
                    if ((lines = Hypixel.sidebar()) != null && lines.size() > 6) {
                        for (String s : lines) {
                            if (s.startsWith("Theme: ")) {
                                theme = Chat.strip(s).replace("Theme: ", "");
                                continue;
                            }
                            if (!s.startsWith("Difficulty: ")) continue;
                            themeKey = theme + "-" + Chat.strip(s).replace("Difficulty: ", "");
                            break;
                        }
                    }
                    for (int i = 1; i <= 13; ++i) {
                        for (int j = -3; j <= 3; ++j) {
                            for (int k = -3; k <= 3; ++k) {
                                BlockPos pos = xyz.daikirai.compat.LegacyPos.of(center.getX() + j, center.getY() + i, center.getZ() + k);
                                BlockState s = build.get(pos);
                                if (s != null && s.getBlock() != Blocks.air) continue;
                                build.put(pos, BlockUtils.getState(pos));
                            }
                        }
                    }
                    break;
                }
                case 4: {
                    status = "Building";
                    if (lastState == 3) {
                        timeTicks = 1;
                    } else if (timeTicks > 0) {
                        ++timeTicks;
                    }
                    if (build == null) break;
                    if (waiting == null) {
                        waiting = new ArrayList<BlockPos>();
                        lastItem = null;
                    }
                    highlights = new HashMap<BlockPos, Integer>();
                    missing = new HashMap<BlockState, Integer>();
                    ItemStack held = mc.player.getMainHandItem();
                    for (Map.Entry<BlockPos, BlockState> entry : build.entrySet()) {
                        BlockState current = BlockUtils.getState(entry.getKey());
                        BlockState wanted = entry.getValue();
                        Block now = current.getBlock();
                        Block block = wanted.getBlock();
                        if (block == Blocks.air) {
                            if (now == block) continue;
                            highlights.put(entry.getKey(), 3);
                            continue;
                        }
                        boolean halfOfDouble = now instanceof SlabBlock && !now.defaultBlockState().isSolid() && block instanceof SlabBlock && block.defaultBlockState().isSolid()
                                && now == BlockUtils.singleSlab(block) && xyz.daikirai.compat.LegacyBlock.meta(current) == xyz.daikirai.compat.LegacyBlock.meta(wanted);
                        if (now == Blocks.air || halfOfDouble) {
                            boolean placeable = canPlaceAt(entry.getKey(), wanted);
                            if (placeable) {
                                missing.merge(wanted, 1, Integer::sum);
                            }
                            if (renderBlocks == RenderBlocks.All) {
                                highlights.put(entry.getKey(), placeable ? 1 : 2);
                                continue;
                            }
                            if (renderBlocks != RenderBlocks.Holding && (!placeable || renderBlocks != RenderBlocks.Placeable)) continue;
                            if (held == null) {
                                highlights.put(entry.getKey(), 0);
                                continue;
                            }
                            if (!matches(held, wanted)) continue;
                            highlights.put(entry.getKey(), placeable ? 1 : 2);
                            continue;
                        }
                        if (now != block) {
                            highlights.put(entry.getKey(), 3);
                            continue;
                        }
                        if (xyz.daikirai.compat.LegacyBlock.meta(current) == xyz.daikirai.compat.LegacyBlock.meta(wanted) || block == Blocks.leaves || block == Blocks.double_plant
                                || block instanceof BaseRailBlock) continue;
                        highlights.put(entry.getKey(), 4);
                        if (strictPlacements.isToggled()) continue;
                        boolean lenient = false;
                        if (block == Blocks.lever || block instanceof ButtonBlock || block instanceof DaylightDetectorBlock || block == Blocks.flowing_lava) {
                            lenient = true;
                        } else if (block instanceof StairBlock) {
                            net.minecraft.world.level.block.state.properties.Half h1 = current.getValue(StairBlock.HALF);
                            net.minecraft.world.level.block.state.properties.Half h2 = wanted.getValue(StairBlock.HALF);
                            Direction f1;
                            Direction f2;
                            if (h1 == h2 && ((f1 = current.getValue(StairBlock.FACING)) == (f2 = wanted.getValue(StairBlock.FACING)) || f1 == f2.getClockWise()
                                    || f1 == f2.getCounterClockWise())) {
                                lenient = true;
                            }
                        } else if (block instanceof DoorBlock && wanted.getValue(DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER) {
                            lenient = true;
                        }
                        if (!lenient) continue;
                        highlights.remove(entry.getKey());
                    }
                    ArrayList<Map.Entry<BlockState, Integer>> sorted = new ArrayList<Map.Entry<BlockState, Integer>>(missing.entrySet());
                    sorted.sort(SpeedBuildersModule::compareMissing);
                    if (auto) {
                        MovingObjectPosition hit;
                        if (autoSwap != AutoSwap.Disabled) {
                            int n = pickSlot(held, sorted);
                            if (n >= 0) {
                                PlayerUtils.setSlot(n, false);
                                mc.player.getInventory().setSelectedSlot(n);
                                lastItem = held;
                                held = mc.player.getMainHandItem();
                            } else {
                                lastItem = held;
                            }
                        }
                        if (PacketUtils.noUseOrDig() && ticks - lastPlaceTick >= placeWait && autoPlace == AutoPlace.Hover && (hit = xyz.daikirai.compat.MovingObjectPosition.from(mc.hitResult)) != null
                                && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
                            BlockPos pos = BlockUtils.placedPos(hit);
                            BlockState expected = build.get(pos);
                            boolean fullSlab = expected != null && expected.getBlock() instanceof SlabBlock && xyz.daikirai.compat.LegacyWorld.isFullBlock(expected);
                            if (fullSlab) {
                                Chat.print("&efull slab expected");
                            }
                            if (BlockUtils.isPassable(pos) && !BlockUtils.opensOnClick(hit.getBlockPos())) {
                                BlockState target = build.get(pos);
                                if (fullSlab) {
                                    Chat.print("&7 - can place at and no interact");
                                }
                                if (target != null && matches(held, target) && !ItemUtils.is(held, Items.water_bucket) && !ItemUtils.is(held, Items.lava_bucket)) {
                                    if (fullSlab) {
                                        Chat.print("&7 - stack target");
                                    }
                                    boolean canPlace = !(held.getItem() instanceof BlockItem) || BlockUtils.canPlace(hit, held);
                                    if (waiting.contains(pos)) {
                                        if (canPlace) {
                                            waiting.remove(pos);
                                        }
                                    } else if (!canPlace) {
                                        waiting.add(pos);
                                    } else if (placesAs(target, hit, held)
                                            && xyz.daikirai.compat.LegacyPlayer.rightClick(mc.gameMode, mc.player, mc.level, held, hit.getBlockPos(), hit.sideHit, hit.hitVec)) {
                                        if (fullSlab) {
                                            Chat.print("&7 - &aplaced");
                                        }
                                        PlayerUtils.swing(false, true);
                                        afterPlace();
                                    } else if (fullSlab) {
                                        Chat.print("&7 - &cplace failed &7" + placesAs(target, hit, held));
                                    }
                                } else if (fullSlab) {
                                    Chat.print("&7 - &cokay &7" + matches(held, target));
                                }
                            } else if (fullSlab) {
                                Chat.print("&7 - &cbruh &7" + BlockUtils.isPassable(pos) + " " + !BlockUtils.opensOnClick(hit.getBlockPos()));
                            }
                        }
                    }
                    int n = 0;
                    for (int i = 0; i < 9; ++i) {
                        ItemStack stack = mc.player.getInventory().getItem(i);
                        if (stack == null) continue;
                        n += stack.getCount();
                    }
                    if (lastState == 3) {
                        totalBlocks = n;
                        break;
                    }
                    blocksLeft = n;
                    break;
                }
                case 5: {
                    status = "Judging";
                    judgedAt = ticks;
                }
            }
            lastState = state;
        } catch (Exception ignored) {
        }
    }

    private static Comparable<?> axisFor(MovingObjectPosition hit, Property<?> prop) {
        Class<?> c = prop.getValueClass();
        if (c == Direction.Axis.class) {
            return hit.sideHit.getAxis();
        }
        if (c == net.minecraft.core.Direction.Axis.class) {
            if (hit.sideHit == Direction.UP || hit.sideHit == Direction.DOWN) {
                return net.minecraft.core.Direction.Axis.Y;
            }
            Direction f = xyz.daikirai.compat.LegacyPackets.direction(mc().player);
            switch (facingCase(f)) {
                case 1:
                case 2:
                    return net.minecraft.core.Direction.Axis.Z;
                case 3:
                case 4:
                    return net.minecraft.core.Direction.Axis.X;
            }
        }
        return null;
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (state == 0 || e.button == -1) {
            return;
        }
        int n = (int) activation.getInput();
        if (n == 0) {
            if (e.button == 2 && e.buttonstate) {
                auto = !auto;
            }
        } else if (n == 1 && e.button == 1 && (auto = e.buttonstate) && (state != 4 || missing != null && !missing.isEmpty())) {
            e.setCanceled(true);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static BlockState with(BlockState s, Property prop, Object value) {
        if (prop.getValueClass().isInstance(value)) {
            Comparable c = (Comparable) prop.getValueClass().cast(value);
            return xyz.daikirai.compat.LegacyBlock.setValue(s, prop, c);
        }
        return s;
    }

    private static boolean canPlaceAt(BlockPos pos, BlockState s) {
        try {
            EnumSet<Direction> sides = EnumSet.allOf(Direction.class);
            Block block = s.getBlock();
            if (block instanceof SlabBlock) {
                if (block.defaultBlockState().isSolid()) {
                    Block there = BlockUtils.getBlock(pos);
                    if (there instanceof SlabBlock && !there.defaultBlockState().isSolid()) {
                        return true;
                    }
                } else {
                    net.minecraft.world.level.block.state.properties.SlabType half = s.getValue(SlabBlock.TYPE);
                    sides.remove(half == net.minecraft.world.level.block.state.properties.SlabType.TOP ? Direction.DOWN : Direction.UP);
                }
            } else if (block instanceof StairBlock) {
                net.minecraft.world.level.block.state.properties.Half half = s.getValue(StairBlock.HALF);
                if (strictPlacements.isToggled()) {
                    sides.clear();
                    sides.add(half == net.minecraft.world.level.block.state.properties.Half.TOP ? Direction.UP : Direction.DOWN);
                    sides.add(s.getValue(StairBlock.FACING));
                } else {
                    sides.remove(half == net.minecraft.world.level.block.state.properties.Half.TOP ? Direction.DOWN : Direction.UP);
                }
            } else if (block instanceof TorchBlock) {
                Direction f = s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING);
                sides.clear();
                sides.add(f.getOpposite());
            } else if (block instanceof ButtonBlock) {
                if (strictPlacements.isToggled()) {
                    Direction f = s.getValue(ButtonBlock.FACING);
                    sides.clear();
                    sides.add(f.getOpposite());
                }
            } else if (block instanceof TrapDoorBlock) {
                Direction f = s.getValue(TrapDoorBlock.FACING);
                sides.clear();
                sides.add(f.getOpposite());
            } else if (block instanceof BaseRailBlock) {
                sides.clear();
                sides.add(Direction.DOWN);
            }
            for (Direction f : sides) {
                BlockState other;
                BlockPos p = pos.relative(f);
                if (BlockUtils.isReplaceable(p)) continue;
                if (block instanceof SlabBlock && !block.defaultBlockState().isSolid() && (other = BlockUtils.getState(p)).getBlock() instanceof SlabBlock && !xyz.daikirai.compat.LegacyWorld.isFullBlock(other)) {
                    net.minecraft.world.level.block.state.properties.SlabType h = other.getValue(SlabBlock.TYPE);
                    net.minecraft.world.level.block.state.properties.SlabType mine = s.getValue(SlabBlock.TYPE);
                    if (!(f == Direction.UP ? h == net.minecraft.world.level.block.state.properties.SlabType.BOTTOM : (f == Direction.DOWN ? h == net.minecraft.world.level.block.state.properties.SlabType.TOP : h == mine))) continue;
                }
                return true;
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private static Comparable<?> halfFor(MovingObjectPosition hit, Property<?> prop) {
        float f = (float) (hit.hitVec.y - (double) hit.getBlockPos().getY());
        if (prop.getValueClass() == net.minecraft.world.level.block.state.properties.Half.class) {
            if (hit.sideHit == Direction.UP) {
                return net.minecraft.world.level.block.state.properties.Half.BOTTOM;
            }
            if (hit.sideHit == Direction.DOWN) {
                return net.minecraft.world.level.block.state.properties.Half.TOP;
            }
            return (double) f > 0.57 ? net.minecraft.world.level.block.state.properties.Half.TOP : net.minecraft.world.level.block.state.properties.Half.BOTTOM;
        }
        if (prop.getValueClass() == net.minecraft.world.level.block.state.properties.SlabType.class) {
            if (hit.sideHit == Direction.UP) {
                BlockState s;
                if (BlockUtils.getBlock(hit.getBlockPos()) == Blocks.carpet && (s = BlockUtils.getState(BlockUtils.placedPos(hit))).getBlock() instanceof SlabBlock
                        && !xyz.daikirai.compat.LegacyWorld.isFullBlock(s)) {
                    net.minecraft.world.level.block.state.properties.SlabType h = s.getValue(SlabBlock.TYPE);
                    return h == net.minecraft.world.level.block.state.properties.SlabType.BOTTOM ? net.minecraft.world.level.block.state.properties.SlabType.TOP : net.minecraft.world.level.block.state.properties.SlabType.BOTTOM;
                }
                return (double) f == 0.5 ? net.minecraft.world.level.block.state.properties.SlabType.TOP : net.minecraft.world.level.block.state.properties.SlabType.BOTTOM;
            }
            if (hit.sideHit == Direction.DOWN) {
                return (double) f == 0.5 ? net.minecraft.world.level.block.state.properties.SlabType.BOTTOM : net.minecraft.world.level.block.state.properties.SlabType.TOP;
            }
            return (double) f > 0.5 ? net.minecraft.world.level.block.state.properties.SlabType.TOP : net.minecraft.world.level.block.state.properties.SlabType.BOTTOM;
        }
        if (prop == TrapDoorBlock.HALF) {
            return (double) f > 0.5 ? net.minecraft.world.level.block.state.properties.Half.TOP : net.minecraft.world.level.block.state.properties.Half.BOTTOM;
        }
        return null;
    }

    private static int compareMissing(Map.Entry<BlockState, Integer> a, Map.Entry<BlockState, Integer> b) {
        boolean la = a.getKey().getBlock() instanceof LiquidBlock;
        boolean lb = b.getKey().getBlock() instanceof LiquidBlock;
        if (la && !lb) {
            return 1;
        }
        if (!la && lb) {
            return -1;
        }
        int n = Integer.compare(b.getValue(), a.getValue());
        if (n != 0) {
            return n;
        }
        return a.getKey().toString().compareTo(b.getKey().toString());
    }

    private void renderBlock(BlockPos pos, int kind) {
        Minecraft mc = mc();
        BlockState s;
        if (build == null || (s = build.get(pos)) == null) {
            return;
        }
        Block block = s.getBlock();
        if (block == Blocks.air) {
            return;
        }
        AxisAlignedBB bb = AxisAlignedBB.from(s.getShape(mc.level, pos).bounds().move(pos));
        int color;
        float alpha;
        if (kind == 0) {
            color = Theme.GOLD.getRGB(0.0);
            alpha = 0.23f;
        } else if (kind == 1) {
            color = Theme.VINE.first.getRGB();
            alpha = 0.28f;
        } else if (kind == 2) {
            color = Theme.VINE.second.getRGB();
            alpha = 0.23f;
        } else if (kind == 3) {
            color = Color.red.getRGB();
            alpha = 0.36f;
        } else {
            color = Color.orange.getRGB();
            alpha = 0.36f;
        }
        float r = (float) (color >> 16 & 0xFF) / 255.0f;
        float g = (float) (color >> 8 & 0xFF) / 255.0f;
        float b = (float) (color & 0xFF) / 255.0f;
        Render3D.filledBox(bb, r, g, b, alpha);
        GL11.glEnable(3553);
        GL11.glEnable(2929);
        GL11.glDepthMask(true);
        LegacyGL.disableBlend();
    }

    @Override
    public void guiUpdate() {
        autoPlace = AutoPlace.values()[(int) autoPlaceSetting.getInput()];
        autoSwap = AutoSwap.values()[(int) autoSwapSetting.getInput()];
        renderBlocks = RenderBlocks.values()[(int) renderBlocksSetting.getInput()];
        showStats = ShowStats.values()[(int) showStatsSetting.getInput()];
        if (activation.getInput() == 1.0) {
            auto = false;
        }
    }

    public static void render() {
        Minecraft mc = mc();
        if (state == 0) {
            return;
        }
        if (infoHud.isToggled()) {
            InfoHud.add("&6Speed Builders");
            InfoHud.add("&7Status: &b" + status);
            if (state >= 3) {
                if (themeKey != null) {
                    Double d = bestTimes.get(themeKey);
                    InfoHud.add("&7Theme: &b" + theme + (d != null ? " &7~ &b" + SliderSetting.formatNumber(d) + "s" : ""));
                }
                if (state >= 4) {
                    InfoHud.add("&7Progress: &b" + (totalBlocks - blocksLeft) + "&7/&b" + totalBlocks + " "
                            + SliderSetting.formatNumber(Strings.round((double) (totalBlocks - blocksLeft) / (double) totalBlocks * 100.0, 0)) + "%");
                }
            }
            if (autoPlace != AutoPlace.Disabled || autoSwap != AutoSwap.Disabled) {
                InfoHud.add("&7Auto: " + (auto ? "&aENABLED" : "&cDISABLED"));
            }
        }
        if (showTime.isToggled() && Overlay.canRender()) {
            int alpha;
            long now = System.currentTimeMillis();
            if (state == 4 && timeTicks > 0) {
                timeFadeAt = -1L;
                alpha = 240;
            } else {
                if (timeFadeAt == -1L) {
                    timeFadeAt = now;
                }
                long l = now - timeFadeAt;
                alpha = l < 125L ? (int) (240.0f - (float) l / 125.0f * 240.0f) : 0;
            }
            if (alpha > 0) {
                String s = "§b" + Strings.round((double) Math.abs(timeTicks) / 20.0, 1) + "s";
                int x = RenderUtils.scaledWidth / 2 - xyz.daikirai.compat.LegacyText.getStringWidth(Minecraft.getInstance().font, s) / 2;
                int y = RenderUtils.scaledHeight / 2 + 12;
                LegacyGL.enableBlend();
                LegacyGL.tryBlendFuncSeparate(770, 771, 1, 0);
                xyz.daikirai.compat.LegacyText.drawString(Minecraft.getInstance().font, s, (float) x, (float) y, RenderUtils.withAlpha(-1, RenderUtils.clampAlpha(alpha)), true);
                LegacyGL.disableBlend();
            }
        }
    }

    @Override
    public void onChat(ClientChatReceivedEvent e, String s) {
        if (state == 4 && s.startsWith(PlayerUtils.username())) {
            double d;
            timeTicks = -timeTicks;
            Module longJump = ModuleManager.get("Long Jump");
            try {
                d = Double.parseDouble(s.split(" ")[6].replace("s!", ""));
            } catch (Exception ex) {
                Chat.moduleMessage(longJump, "&cError parsing time!");
                return;
            }
            if (themeKey == null) {
                Chat.moduleMessage(longJump, "&cError parsing theme!");
                return;
            }
            Double best = bestTimes.get(themeKey);
            if (saveStats.isToggled() && (best == null || d < best)) {
                bestTimes.put(themeKey, d);
                saveTimes();
            }
            if (showStats != ShowStats.Disabled) {
                String line;
                e.setCanceled(true);
                if (best == null) {
                    line = "&7first attempt: &b" + SliderSetting.formatNumber(d) + "s";
                } else {
                    line = "&7best: &b" + SliderSetting.formatNumber(best) + "s &7(" + (d < best ? "&a-" + SliderSetting.formatNumber(Strings.round(best - d, 1)) + "s &6PB&7)"
                            : "&c+" + SliderSetting.formatNumber(Strings.round(d - best, 1)) + "s&7)");
                }
                String blocks = "&7blocks: &b" + totalBlocks + " &7~ &b" + SliderSetting.formatNumber(Strings.round((double) totalBlocks / d, 1)) + " &7bps";
                if (showStats == ShowStats.Chat) {
                    Chat.raw(e.message.getString());
                    Chat.print(line);
                    Chat.print(blocks);
                } else if (showStats == ShowStats.Hover) {
                    Style style = Style.EMPTY.withHoverEvent(new HoverEvent.ShowText(
                            Component.literal(Chat.color("&7theme: &b" + theme) + "\n" + Chat.color(line) + "\n" + Chat.color(blocks))));
                    mc().gui.hud.getChat().addClientSystemMessage(e.message.copy().withStyle(style));
                }
            }
        }
    }

    @SuppressWarnings({"rawtypes"})
    private static boolean placesAs(BlockState wanted, MovingObjectPosition hit, ItemStack held) {
        Minecraft mc = mc();
        Block block = wanted.getBlock();
        if (block == Blocks.double_plant || block instanceof BaseRailBlock) {
            return true;
        }
        if (!strictPlacements.isToggled() && (block == Blocks.lever || block instanceof ButtonBlock)) {
            return true;
        }
        BlockState result = block.defaultBlockState();
        Collection<net.minecraft.world.level.block.state.properties.Property<?>> props = result.getProperties();
        for (Property prop : props) {
            String name = prop.getName();
            int which = -1;
            switch (name) {
                case "facing":
                    which = 0;
                    break;
                case "axis":
                    which = 1;
                    break;
                case "half":
                    which = 2;
                    break;
                case "variant":
                    which = 3;
                    break;
            }
            switch (which) {
                case 0: {
                    Direction facing = null;
                    if (!(block instanceof StairBlock)) {
                        boolean piston = block == Blocks.dispenser || block == Blocks.dropper || block instanceof PistonBaseBlock;
                        if (piston) {
                            facing = hit.sideHit;
                        } else if (block instanceof TorchBlock) {
                            if (hit.sideHit != Direction.DOWN) {
                                facing = hit.sideHit;
                            } else {
                                BlockPos at = hit.getBlockPos().relative(hit.sideHit);
                                for (Direction f : Direction.Plane.HORIZONTAL) {
                                    if (mc.level.getBlockState(at.relative(f.getOpposite())).isFaceSturdy(mc.level, at.relative(f.getOpposite()), f)) {
                                        facing = f;
                                        at = null;
                                        break;
                                    }
                                }
                                if (at != null) {
                                    return false;
                                }
                            }
                        } else if (block == Blocks.skull) {
                            if (hit.sideHit == Direction.DOWN) {
                                return false;
                            }
                            if (false) {
                                float yaw = (mc.player.getYRot() % 360.0f + 360.0f) % 360.0f;
                                boolean straight = false;
                                for (float a : new float[]{0.0f, 90.0f, 180.0f, 270.0f}) {
                                    float diff = Math.abs(yaw - a);
                                    diff = Math.min(diff, 360.0f - diff);
                                    if (diff <= 8.0f) {
                                        straight = true;
                                        break;
                                    }
                                }
                                if (!straight) {
                                    return false;
                                }
                            }
                            facing = hit.sideHit;
                        } else if (block instanceof ButtonBlock) {
                            facing = hit.sideHit;
                        } else if (block == Blocks.tripwire_hook || block == Blocks.wall_sign) {
                            if (hit.sideHit == Direction.UP || hit.sideHit == Direction.DOWN) {
                                return false;
                            }
                            facing = hit.sideHit;
                        } else if (block == Blocks.hopper) {
                            if (hit.sideHit != Direction.DOWN) {
                                facing = hit.sideHit.getOpposite();
                            }
                        } else if (block instanceof net.minecraft.world.level.block.FenceGateBlock) {
                            facing = xyz.daikirai.compat.LegacyPackets.direction(mc.player);
                        } else if (block == Blocks.lever) {
                            Direction player = xyz.daikirai.compat.LegacyPackets.direction(mc.player);
                            result = with(result, LeverBlock.FACING, player.getOpposite());
                            break;
                        } else {
                            facing = xyz.daikirai.compat.LegacyPackets.direction(mc.player).getOpposite();
                        }
                    } else {
                        facing = xyz.daikirai.compat.LegacyPackets.direction(mc.player);
                        if (!strictPlacements.isToggled()) {
                            Direction f = wanted.getValue(StairBlock.FACING);
                            if (f == facing || f == facing.getClockWise() || f == facing.getCounterClockWise()) {
                                facing = f;
                            }
                        }
                    }
                    if (facing != null) {
                        result = with(result, prop, facing);
                    }
                    break;
                }
                case 1: {
                    Comparable<?> c = axisFor(hit, prop);
                    if (c != null) {
                        result = with(result, prop, c);
                    }
                    break;
                }
                case 2: {
                    Comparable<?> c = halfFor(hit, prop);
                    if (c != null) {
                        result = with(result, prop, c);
                    }
                    break;
                }
                case 3: {
                    result = with(result, prop, variantFor(hit, prop, wanted));
                    break;
                }
                default:
                    result = with(result, prop, wanted.getValue(prop));
            }
        }
        return result.equals(wanted);
    }

    private static void afterPlace() {
        PlayerUtils.clearEmptyStacks();
        lastPlaceTick = ticks;
        placeWait = (int) Math.floor(placeDelay.getInput()) + 1;
        if (placeDelay.getInput() % 1.0 == 0.5) {
            if (halfTick) {
                ++placeWait;
            }
            halfTick = !halfTick;
        }
    }

    public static void loadTimes() {
        bestTimes.clear();
        if (FILE.exists()) {
            try (BufferedReader r = new BufferedReader(new FileReader(FILE))) {
                String line;
                bestTimes.clear();
                while ((line = r.readLine()) != null) {
                    String[] parts = line.split(": ");
                    if (parts.length != 2) continue;
                    try {
                        double d = Double.parseDouble(parts[1]);
                        if (!(d >= 0.0)) continue;
                        bestTimes.put(parts[0], d);
                    } catch (NumberFormatException ignored) {
                    }
                }
            } catch (IOException ignored) {
            }
        }
    }

    @Override
    public void onDisable() {
        timeTicks = 0;
        placeWait = 0;
        lastPlaceTick = 0;
        judgedAt = 0;
        lastState = 0;
        state = 0;
        ticks = 0;
        timeFadeAt = 0;
        status = null;
        lastItem = null;
        center = null;
        build = null;
        missing = null;
        highlights = null;
        waiting = null;
    }

    private static void saveTimes() {
        try (BufferedWriter w = new BufferedWriter(new FileWriter(FILE))) {
            for (Map.Entry<String, Double> entry : bestTimes.entrySet()) {
                w.write(entry.getKey() + ": " + entry.getValue());
                w.newLine();
            }
        } catch (IOException e) {
            Chat.moduleMessage(ModuleManager.get("Long Jump"), "&cError saving scores to file!");
        }
    }

    @Override
    public void onEnable() {
        auto = activation.getInput() == 0.0;
    }

    private static boolean matches(ItemStack stack, BlockState s) {
        try {
            BlockItem itemBlock = ItemUtils.isBlock(stack) ? (BlockItem) stack.getItem() : null;
            Block block = s.getBlock();
            if (itemBlock == null) {
                if (stack != null) {
                    if (block == Blocks.bed) {
                        return ItemUtils.is(stack, Items.bed);
                    }
                    if (block == Blocks.brewing_stand) {
                        return ItemUtils.is(stack, Items.brewing_stand);
                    }
                    if (block == Blocks.cauldron) {
                        return ItemUtils.is(stack, Items.cauldron);
                    }
                    if (block == Blocks.flower_pot) {
                        return ItemUtils.is(stack, Items.flower_pot);
                    }
                    if (block == Blocks.skull) {
                        return ItemUtils.is(stack, Items.skull);
                    }
                    if (block == Blocks.flowing_water || block == Blocks.water) {
                        return ItemUtils.is(stack, Items.water_bucket);
                    }
                    if (block == Blocks.lava || block == Blocks.flowing_lava) {
                        return ItemUtils.is(stack, Items.lava_bucket);
                    }
                    if (block instanceof SignBlock) {
                        return ItemUtils.is(stack, Items.sign);
                    }
                    if (block instanceof DoorBlock) {
                        return xyz.daikirai.compat.LegacyItems.isDoor(stack.getItem());
                    }
                }
                return false;
            }
            Block placed = itemBlock.getBlock();
            if (!(placed == block || placed instanceof SlabBlock && block instanceof SlabBlock)) {
                return false;
            }
            boolean byMeta = block == Blocks.wool || block == Blocks.stained_hardened_clay || block == Blocks.planks || block == Blocks.stained_glass
                    || block == Blocks.stained_glass_pane || block == Blocks.stone || block instanceof SlabBlock;
            if (!byMeta) {
                return true;
            }
            int n = stack.getDamageValue();
            int n2 = xyz.daikirai.compat.LegacyBlock.meta(s);
            if (block instanceof SlabBlock) {
                n &= 7;
                n2 &= 7;
            }
            return n == n2;
        } catch (Exception e) {
            return false;
        }
    }

    private static Comparable<?> variantFor(MovingObjectPosition hit, Property<?> prop, BlockState s) {
        return s.getValue(prop);
    }
}
