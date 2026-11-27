package xyz.daikirai.compat;

import net.minecraft.client.gui.Font;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class RenderItem {
    public static final RenderItem INSTANCE = new RenderItem();
    public float zLevel;

    private RenderItem() {
    }

    public void renderItem(ItemStack stack, ItemDisplayContext context) {
    }

    public void renderItem(ItemStack stack, BakedModel model) {
    }

    public void renderItemIntoGUI(ItemStack stack, int x, int y) {
        ItemGuiQueue.item(stack, x, y, true);
    }

    public void renderItemAndEffectIntoGUI(ItemStack stack, int x, int y) {
        ItemGuiQueue.item(stack, x, y, true);
    }

    public void renderItemOverlayIntoGUI(Font font, ItemStack stack, int x, int y, String text) {
        ItemGuiQueue.item(stack, x, y, true);
    }

    public boolean shouldRenderItemIn3D(ItemStack stack) {
        return true;
    }

    public ItemModelMesher getItemModelMesher() {
        return ItemModelMesher.INSTANCE;
    }

    public static final class ItemModelMesher {
        private static final ItemModelMesher INSTANCE = new ItemModelMesher();
        private final ModelManager models = new ModelManager();

        public BakedModel getItemModel(ItemStack stack) {
            return new BakedModel();
        }

        public ModelManager getModelManager() {
            return models;
        }
    }

    public static final class ModelManager {
        public BakedModel getModel(net.minecraft.resources.Identifier identifier) {
            return new BakedModel();
        }
    }
}
