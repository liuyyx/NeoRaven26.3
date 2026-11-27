package xyz.daikirai.module.player;

import xyz.daikirai.client.Hypixel;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.script.ScriptProtected;
import xyz.daikirai.util.BlockUtils;
import xyz.daikirai.util.ItemUtils;
import xyz.daikirai.util.MathUtils;
import xyz.daikirai.compat.Items;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Port of OpenExpo's {@code Expo.module.impl.player.ChestStealer}.
 *
 * <p>Takes the useful stacks out of an open chest with shift-clicks, one click per delay, and closes
 * the chest when there is nothing left to take. Which stacks count as useful is the category switch
 * list from the original (armour / blocks / bow / food / potions / projectiles / sword / tools);
 * {@code Ignore-trash} additionally drops the candidates that are no better than what the chest or
 * the inventory already offers - a worse sword, a second rod, normal food once a gap is in the bag,
 * and so on.</p>
 *
 * <p>Instant instead shift-clicks every nonempty chest slot in one client call after the initial
 * contents packet is applied, without filter/start/click delays. Server acknowledgement is unchanged.</p>
 *
 * <p>The original ran the clicks on a background thread with {@code Thread.sleep}; this port runs
 * them from the client tick with a deadline, which keeps {@code windowClick} on the client thread
 * (the same reason the client's own InvManager does it that way). {@code Silent} only controlled a
 * "Stealing..." label in the original and is not ported. {@code Chest-integrity-check} still refuses
 * ender/team chests and the lobby, which is what it guarded upstream.</p>
 */
public class ChestStealerModule extends Module {

    /** Chest names that must not be looted (ender chests, Bed Wars team chests, ...). */
    private static final String[] BLOCKED_CHESTS = {"ender", "team", "island", "末影", "队伍"};

    public static ChestStealerModule instance;

    private static ButtonSetting instant, autoClose, ignoreTrash, chestIntegrity, armor, blocks, bow, food,
            potions, projectiles, sword, tools;
    private static SliderSetting startDelay, minDelay, maxDelay;

    private final List<Integer> queue = new ArrayList<Integer>();
    private long nextActionAt;
    private boolean stealing;
    private LootSession lootSession;
    private ChestMenu activeContainer;
    private ChestMenu contentsContainer, instantContainer;
    private ChestMenu predictionContainer;
    private ItemStack[] initialSlots, predictedSlots;
    private boolean[] predictionChanged;
    private long predictionUntil;

    /** Read-only HUD history; it survives closing the container for the exit animation. */
    public static final class LootSession {
        public final ChestMenu container;
        public final int total;
        public final List<LootTransfer> transfers = new ArrayList<LootTransfer>();
        public int processed;
        public int nextSlot;
        public boolean finished;
        public boolean completed;
        public boolean replacedScreen;
        public long endedAt;

        private LootSession(ChestMenu container, List<Integer> slots) {
            this.container = container;
            this.total = slots.size();
            this.nextSlot = slots.get(0).intValue();
        }
    }

    public static final class LootTransfer {
        public final int slot;
        public final ItemStack stack;
        public final long time = System.currentTimeMillis();

        private LootTransfer(int slot, ItemStack stack) {
            this.slot = slot;
            this.stack = stack;
        }
    }

    /** Includes the first rendered frame, before the first player tick starts the delay. */
    public LootSession visualSession() {
        if (!isEnabled() || mc.player == null
                || !(mc.player.containerMenu instanceof ChestMenu)) return null;
        ChestMenu container = (ChestMenu) mc.player.containerMenu;
        if (chestIntegrity.isToggled() && (inLobby() || blockedChest(container))) return null;
        if (lootSession == null || lootSession.container != container) {
            List<Integer> slots = slotsToSteal(container.getContainer(), mc.player.getInventory());
            if (slots.isEmpty()) return null;
            lootSession = new LootSession(container, slots);
        }
        return lootSession.finished ? null : lootSession;
    }

    public ChestStealerModule(int key) {
        super("ChestStealer", Category.player, key);
        instance = this;
    }

    @Override
    public void link() {
        instant = (ButtonSetting) ModuleManager.setting(this, "Instant");
        autoClose = (ButtonSetting) ModuleManager.setting(this, "Auto close");
        ignoreTrash = (ButtonSetting) ModuleManager.setting(this, "Ignore trash");
        chestIntegrity = (ButtonSetting) ModuleManager.setting(this, "Chest integrity");
        armor = (ButtonSetting) ModuleManager.setting(this, "Pick armor");
        blocks = (ButtonSetting) ModuleManager.setting(this, "Pick blocks");
        bow = (ButtonSetting) ModuleManager.setting(this, "Pick bow");
        food = (ButtonSetting) ModuleManager.setting(this, "Pick food");
        potions = (ButtonSetting) ModuleManager.setting(this, "Pick potions");
        projectiles = (ButtonSetting) ModuleManager.setting(this, "Pick projectiles");
        sword = (ButtonSetting) ModuleManager.setting(this, "Pick sword");
        tools = (ButtonSetting) ModuleManager.setting(this, "Pick tools");
        startDelay = (SliderSetting) ModuleManager.setting(this, "Start delay");
        minDelay = (SliderSetting) ModuleManager.setting(this, "Min delay");
        maxDelay = (SliderSetting) ModuleManager.setting(this, "Max delay");
    }

    @Override
    public void onEnable() {
        reset();
        lootSession = null;
    }

    @Override
    public void onDisable() {
        reset();
    }

    private void reset() {
        if (lootSession != null && !lootSession.finished) {
            lootSession.finished = true;
            lootSession.endedAt = System.currentTimeMillis();
        }
        queue.clear();
        stealing = false;
        nextActionAt = 0L;
        activeContainer = null;
        contentsContainer = instantContainer = null;
        clearPrediction();
    }

    /** Runs after vanilla applied S30 on the client thread, without waiting for a player tick. */
    public static void contentsReceived(int windowId) {
        ChestStealerModule module = instance;
        if (module == null || !module.isEnabled() || mc.player == null
                || !(mc.player.containerMenu instanceof ChestMenu)
                || mc.player.containerMenu.containerId != windowId) return;
        module.contentsContainer = (ChestMenu) mc.player.containerMenu;
        module.clearPrediction(); // A new full snapshot is authoritative, including rejection resyncs.
        if (instant.isToggled()) {
            ChestMenu container = module.contentsContainer;
            ItemStack[] before = copySlots(container);
            module.onPreUpdate();
            if (module.instantContainer == container && mc.player.containerMenu == container)
                module.rememberPrediction(container, before);
        }
    }

    private static ItemStack[] copySlots(ChestMenu container) {
        ItemStack[] stacks = new ItemStack[container.slots.size()];
        for (int i = 0; i < stacks.length; i++) {
            ItemStack stack = container.getSlot(i).getItem();
            stacks[i] = stack == null ? null : stack.copy();
        }
        return stacks;
    }

    private void clearPrediction() {
        predictionContainer = null; initialSlots = predictedSlots = null;
        predictionChanged = null; predictionUntil = 0;
    }

    private void rememberPrediction(ChestMenu container, ItemStack[] before) {
        predictionContainer = container; initialSlots = before; predictedSlots = copySlots(container);
        predictionChanged = new boolean[before.length]; predictionUntil = System.currentTimeMillis() + 5000;
        for (int i = 0; i < before.length; i++) predictionChanged[i] = !ItemStack.isSameItemSameComponents(before[i], predictedSlots[i]);
    }

    /** addCraftingToCrafters sends S30, then initial S2F mirrors before click confirmations.
     * Keep only this batch's changed slots predicted while those exact old mirrors arrive.
     * A different server value, confirmation, or full snapshot immediately ends that protection. */
    public static void slotReceived(int windowId, int slot, ItemStack incoming) {
        ChestStealerModule module = instance;
        if (module == null || module.predictionContainer == null) return;
        if (mc.player == null || mc.player.containerMenu != module.predictionContainer
                || System.currentTimeMillis() > module.predictionUntil) { module.clearPrediction(); return; }
        if (windowId != module.predictionContainer.containerId || slot < 0 || slot >= module.initialSlots.length
                || !module.predictionChanged[slot]) return;
        if (!ItemStack.isSameItemSameComponents(incoming, module.initialSlots[slot])) {
            module.predictionChanged[slot] = false; return;
        }
        ItemStack expected = module.predictedSlots[slot];
        module.predictionContainer.getSlot(slot).set(expected == null ? ItemStack.EMPTY : expected.copy());
    }

    public static void confirmationReceived(int windowId) {
        ChestStealerModule module = instance;
        if (module != null && module.predictionContainer != null && module.predictionContainer.containerId == windowId)
            module.clearPrediction();
    }

    @Override
    public void onPreUpdate() {
        if (mc.player == null || mc.gameMode == null) {
            reset();
            return;
        }
        if (!(mc.player.containerMenu instanceof ChestMenu)) {
            reset();
            return;
        }
        ChestMenu container = (ChestMenu) mc.player.containerMenu;
        if (activeContainer != container) {
            queue.clear();
            stealing = false;
            nextActionAt = 0L;
            activeContainer = container;
            if (lootSession != null && lootSession.container != container) {
                lootSession.finished = true;
                lootSession.endedAt = System.currentTimeMillis();
                lootSession = null;
            }
        }
        long now = System.currentTimeMillis();
        if (instant.isToggled()) {
            takeInstant(container, now);
            return;
        }
        instantContainer = null;
        if (!stealing) {
            if (chestIntegrity.isToggled() && (inLobby() || blockedChest(container))) {
                return;
            }
            List<Integer> slots = slotsToSteal(container.getContainer(), mc.player.getInventory());
            if (slots.isEmpty()) {
                if (autoClose.isToggled()) {
                    mc.player.closeContainer();
                }
                return;
            }
            queue.clear();
            queue.addAll(slots);
            if (lootSession == null || lootSession.finished) lootSession = new LootSession(container, slots);
            stealing = true;
            nextActionAt = now + (long) startDelay.getInput();
            return;
        }
        if (now < nextActionAt) {
            return;
        }
        if (queue.isEmpty()) {
            lootSession.finished = true;
            lootSession.completed = true;
            lootSession.endedAt = now;
            // A replacement is a transient stealing view, so finish its real container as well.
            if (autoClose.isToggled() || lootSession.replacedScreen
                    && xyz.daikirai.module.render.WatermarkModule.chestStealerEnabled()) {
                mc.player.closeContainer();
            }
            reset();
            return;
        }
        int slot = queue.remove(0).intValue();
        takeSlot(container, slot);
        nextActionAt = now + jitter();
    }

    private void takeSlot(ChestMenu container, int slot) {
        ItemStack before = container.getContainer().getItem(slot);
        before = before == null ? null : before.copy();
        ScriptProtected.guiClick(slot, 0, 1);
        ItemStack after = container.getContainer().getItem(slot);
        int moved = before == null ? 0 : before.getCount() - (after == null ? 0 : after.getCount());
        if (moved > 0) {
            before.setCount(moved);
            lootSession.transfers.add(new LootTransfer(slot, before));
        }
        lootSession.processed++;
        lootSession.nextSlot = queue.isEmpty() ? slot : queue.get(0).intValue();
    }

    private void takeInstant(ChestMenu container, long now) {
        if (instantContainer == container || chestIntegrity.isToggled() && (inLobby() || blockedChest(container))) return;
        List<Integer> slots = slotsToSteal(container.getContainer(), mc.player.getInventory());
        // An open-window packet precedes its contents. Do not close that temporary empty shell.
        if (slots.isEmpty() && contentsContainer != container) return;
        instantContainer = container;
        queue.clear();
        queue.addAll(slots);
        stealing = false;
        if (!slots.isEmpty()) {
            lootSession = new LootSession(container, slots);
            // One bounded shift-click per nonempty chest slot, all in this same client call.
            while (!queue.isEmpty() && mc.player.containerMenu == container)
                takeSlot(container, queue.remove(0).intValue());
            lootSession.finished = true;
            lootSession.completed = queue.isEmpty();
            lootSession.endedAt = now;
        }
        queue.clear();
        if (mc.player.containerMenu == container && (autoClose.isToggled()
                || lootSession != null && lootSession.replacedScreen
                && xyz.daikirai.module.render.WatermarkModule.chestStealerEnabled())) mc.player.closeContainer();
    }

    private static long jitter() {
        double min = Math.min(minDelay.getInput(), maxDelay.getInput());
        double max = Math.max(minDelay.getInput(), maxDelay.getInput());
        double value = min >= max ? min : min + (max - min) * MathUtils.RANDOM.nextDouble();
        return Math.max(0L, Math.round(value));
    }

    private static boolean inLobby() {
        return Hypixel.state == Hypixel.State.LOBBY || Hypixel.skywars(1);
    }

    private static boolean blockedChest(ChestMenu container) {
        String name = container.getContainer() instanceof net.minecraft.world.Nameable nameable
                ? nameable.getName().getString() : "";
        if (name == null || name.isEmpty()) {
            return false;
        }
        String lower = name.toLowerCase();
        for (String blocked : BLOCKED_CHESTS) {
            if (lower.contains(blocked)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ //
    // What to take
    // ------------------------------------------------------------------ //

    /** Chest slots worth shift-clicking, in chest order. */
    public static List<Integer> slotsToSteal(Container chest, Container inventory) {
        List<Integer> slots = new ArrayList<Integer>();
        boolean all = instant != null && instant.isToggled();
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack stack = chest.getItem(i);
            if (stack == null || stack.getItem() == null) {
                continue;
            }
            if (!all && ignoreTrash.isToggled() && isTrash(stack, chest, inventory)) {
                continue;
            }
            if (all || wantedCategory(stack) || !ignoreTrash.isToggled()) {
                slots.add(Integer.valueOf(i));
            }
        }
        return slots;
    }

    /** Whether the stack belongs to one of the enabled categories. */
    private static boolean wantedCategory(ItemStack stack) {
        Item item = stack.getItem();
        if (armor.isToggled() && xyz.daikirai.compat.LegacyItems.isArmor(item)) {
            return true;
        }
        if (blocks.isToggled() && item instanceof BlockItem
                && BlockUtils.isPlaceable(((BlockItem) item).getBlock())) {
            return true;
        }
        if (bow.isToggled() && (xyz.daikirai.compat.LegacyItems.isBow(item) || item == Items.arrow)) {
            return true;
        }
        if (food.isToggled() && xyz.daikirai.compat.LegacyItems.isFood(item)) {
            return true;
        }
        if (potions.isToggled() && xyz.daikirai.compat.LegacyItems.isPotion(item)) {
            return true;
        }
        if (projectiles.isToggled() && (xyz.daikirai.compat.LegacyItems.isEnderPearl(item) || xyz.daikirai.compat.LegacyItems.isEgg(item)
                || xyz.daikirai.compat.LegacyItems.isSnowball(item) || xyz.daikirai.compat.LegacyItems.isFishingRod(item))) {
            return true;
        }
        if (sword.isToggled() && xyz.daikirai.compat.LegacyItems.isSword(item)) {
            return true;
        }
        return tools.isToggled() && (xyz.daikirai.compat.LegacyItems.isPickaxe(item) || xyz.daikirai.compat.LegacyItems.isAxe(item)
                || xyz.daikirai.compat.LegacyItems.isShovel(item));
    }

    /**
     * {@code Ignore-trash}: skip a stack that is no better than what the inventory already has, and
     * skip the weaker duplicates inside the chest itself so only the best one of a kind is clicked.
     */
    private static boolean isTrash(ItemStack stack, Container chest, Container inventory) {
        Item item = stack.getItem();
        if (xyz.daikirai.compat.LegacyItems.isArmor(item)) {
            int type = xyz.daikirai.compat.LegacyItems.armorType(item);
            double value = ItemUtils.armorValue(stack);
            return value <= bestArmor(type, inventory) || value < bestArmor(type, chest);
        }
        if (xyz.daikirai.compat.LegacyItems.isSword(item)) {
            double value = ItemUtils.attackDamage(stack);
            return value <= bestSword(inventory) || value < bestSword(chest);
        }
        if (xyz.daikirai.compat.LegacyItems.isBow(item)) {
            double value = ItemUtils.bowEnchantLevels(stack);
            return value <= bestBow(inventory) || value < bestBow(chest);
        }
        if (xyz.daikirai.compat.LegacyItems.isFood(item)) {
            // Expo's rule: once the inventory holds a golden apple, every other food is trash.
            return item != Items.golden_apple && count(inventory, Items.golden_apple) > 0;
        }
        if (xyz.daikirai.compat.LegacyItems.isPickaxe(item) || xyz.daikirai.compat.LegacyItems.isAxe(item) || xyz.daikirai.compat.LegacyItems.isShovel(item)) {
            double value = toolEfficiency(stack);
            return value <= bestTool(stack, inventory) || value < bestTool(stack, chest);
        }
        if (xyz.daikirai.compat.LegacyItems.isFishingRod(item)) {
            return count(inventory, Items.fishing_rod) > 0;
        }
        return false;
    }

    private static double toolEfficiency(ItemStack stack) {
        if (stack == null || !ItemUtils.hasDurability(stack, 0.3)) {
            return 0.0;
        }
        return stack.getDestroySpeed(xyz.daikirai.compat.Blocks.stone.defaultBlockState());
    }

    private static double bestArmor(int armorType, Container inventory) {
        double best = -1.0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            best = Math.max(best, armorValue(armorType, inventory.getItem(i)));
        }
        if (inventory instanceof net.minecraft.world.entity.player.Inventory) {
            net.minecraft.world.entity.player.Inventory player =
                    (net.minecraft.world.entity.player.Inventory) inventory;
            for (int i = 0; i < 4; i++) {
                best = Math.max(best, armorValue(armorType, xyz.daikirai.compat.LegacyInventory.armor(player, i)));
            }
        }
        return best;
    }

    private static double armorValue(int armorType, ItemStack stack) {
        if (stack == null || !(xyz.daikirai.compat.LegacyItems.isArmor(stack.getItem()))) {
            return -1.0;
        }
        if (xyz.daikirai.compat.LegacyItems.armorType(stack.getItem()) != armorType) {
            return -1.0;
        }
        return ItemUtils.armorValue(stack);
    }

    private static double bestSword(Container inventory) {
        double best = -1.0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack != null && xyz.daikirai.compat.LegacyItems.isSword(stack.getItem())) {
                best = Math.max(best, ItemUtils.attackDamage(stack));
            }
        }
        return best;
    }

    private static double bestBow(Container inventory) {
        double best = -1.0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack != null && xyz.daikirai.compat.LegacyItems.isBow(stack.getItem())) {
                best = Math.max(best, ItemUtils.bowEnchantLevels(stack));
            }
        }
        return best;
    }

    /** Best efficiency among the tools of the same class as {@code like}. */
    private static double bestTool(ItemStack like, Container inventory) {
        double best = -1.0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack == null || stack.getItem().getClass() != like.getItem().getClass()) {
                continue;
            }
            best = Math.max(best, toolEfficiency(stack));
        }
        return best;
    }

    private static int count(Container inventory, Item item) {
        int total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack != null && stack.getItem() == item) {
                total++;
            }
        }
        return total;
    }
}
