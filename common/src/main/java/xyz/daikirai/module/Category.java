package xyz.daikirai.module;

import xyz.daikirai.gui.CategoryComponent;
import xyz.daikirai.compat.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public enum Category {
    combat(ItemStack.EMPTY),
    movement(ItemStack.EMPTY),
    player(ItemStack.EMPTY, ItemStack.EMPTY),
    world(ItemStack.EMPTY),
    render(ItemStack.EMPTY),
    network(ItemStack.EMPTY),
    minigames(ItemStack.EMPTY),
    other(ItemStack.EMPTY),
    client(ItemStack.EMPTY),
    scripts(ItemStack.EMPTY),
    profiles(ItemStack.EMPTY);

    public ItemStack activeIcon;
    public ItemStack icon;
    public CategoryComponent manager;

    Category(ItemStack icon) {
        this(icon, icon);
    }

    Category(ItemStack activeIcon, ItemStack icon) {
        this.activeIcon = activeIcon;
        this.icon = icon;
    }

    private static boolean iconsBound;

    public static void ensureIcons() {
        if (iconsBound) return;
        iconsBound = true;
        try {
            combat.activeIcon = combat.icon = new ItemStack(Items.diamond_sword);
            movement.activeIcon = movement.icon = new ItemStack(Items.diamond_boots);
            player.activeIcon = player.icon = new ItemStack(Items.golden_apple, 1);
            world.activeIcon = world.icon = new ItemStack((Item) Items.filled_map);
            render.activeIcon = render.icon = new ItemStack(Items.ender_eye);
            network.activeIcon = network.icon = new ItemStack(Items.comparator);
            minigames.activeIcon = minigames.icon = new ItemStack(Items.gold_ingot);
            other.activeIcon = other.icon = new ItemStack(Items.clock);
            client.activeIcon = client.icon = new ItemStack(Items.compass);
            scripts.activeIcon = scripts.icon = new ItemStack(Items.redstone);
            profiles.activeIcon = profiles.icon = new ItemStack(Items.book);
        } catch (Throwable ignored) {
            iconsBound = false;
        }
    }

    public void setManager(CategoryComponent c) {
        this.manager = c;
    }
}
