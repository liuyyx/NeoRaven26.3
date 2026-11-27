package xyz.daikirai.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import xyz.daikirai.NeoRaven;
import xyz.daikirai.compat.GuiScreenEvent;

import java.util.ArrayList;
import java.util.List;

@Mixin(Screen.class)
abstract class MixinScreenInit {
    @Shadow public abstract List<? extends GuiEventListener> children();
    @Shadow protected abstract <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(T widget);
    @Shadow protected abstract void removeWidget(GuiEventListener widget);

    @WrapOperation(method = {"init(II)V", "rebuildWidgets"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;init()V"))
    private void neoraven$init(Screen screen, Operation<Void> original) {
        if (NeoRaven.mc == null) {
            original.call(screen);
            return;
        }
        List<AbstractWidget> before = neoraven$widgets();
        var pre = NeoRaven.EVENT_BUS.post(new GuiScreenEvent.InitGuiEvent.Pre(screen, new ArrayList<>(before)));
        neoraven$applyWidgetChanges(before, pre.buttonList);
        if (pre.isCanceled()) {
            return;
        }
        original.call(screen);
        List<AbstractWidget> after = neoraven$widgets();
        var post = NeoRaven.EVENT_BUS.post(new GuiScreenEvent.InitGuiEvent.Post(screen, new ArrayList<>(after)));
        neoraven$applyWidgetChanges(after, post.buttonList);
    }

    @Unique
    private List<AbstractWidget> neoraven$widgets() {
        return children().stream().filter(AbstractWidget.class::isInstance).map(AbstractWidget.class::cast).toList();
    }

    @Unique
    private void neoraven$applyWidgetChanges(List<AbstractWidget> before, List<AbstractWidget> after) {
        for (AbstractWidget widget : before) {
            if (!after.contains(widget)) {
                removeWidget(widget);
            }
        }
        for (AbstractWidget widget : after) {
            if (!before.contains(widget) && !children().contains(widget)) {
                addRenderableWidget(widget);
            }
        }
    }
}
