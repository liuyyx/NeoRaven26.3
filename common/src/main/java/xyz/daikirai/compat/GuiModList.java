package xyz.daikirai.compat;

/** Placeholder for Forge's removed mod list screen. */
public final class GuiModList extends NeoRavenScreen {
    private final NeoRavenScreen parent;

    public GuiModList(NeoRavenScreen parent) {
        this.parent = parent;
    }

    @Override
    public void onGuiClosed() {
        if (parent != null) mc.gui.setScreen(parent);
    }
}
