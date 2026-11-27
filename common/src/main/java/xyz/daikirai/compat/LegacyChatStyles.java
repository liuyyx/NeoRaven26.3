package xyz.daikirai.compat;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;

public final class LegacyChatStyles {
    private LegacyChatStyles() {
    }

    public static String clickValue(ClickEvent event) {
        if (event instanceof ClickEvent.RunCommand command) return command.command();
        if (event instanceof ClickEvent.SuggestCommand command) return command.command();
        if (event instanceof ClickEvent.OpenUrl url) return url.uri().toString();
        if (event instanceof ClickEvent.CopyToClipboard copy) return copy.value();
        if (event instanceof ClickEvent.ChangePage page) return Integer.toString(page.page());
        return "";
    }

    public static String runCommand(Component component) {
        if (component == null) return null;
        ClickEvent event = component.getStyle().getClickEvent();
        if (event != null && event.action() == ClickEvent.Action.RUN_COMMAND) return clickValue(event);
        for (Component sibling : component.getSiblings()) {
            String command = runCommand(sibling);
            if (command != null) return command;
        }
        return null;
    }
}
