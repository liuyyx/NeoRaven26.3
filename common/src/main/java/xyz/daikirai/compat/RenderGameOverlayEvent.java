package xyz.daikirai.compat;

public abstract class RenderGameOverlayEvent extends Event {
    public final ElementType type;
    public final float partialTicks;

    protected RenderGameOverlayEvent(ElementType type, float partialTicks, boolean cancellable) {
        super(cancellable);
        this.type = type;
        this.partialTicks = partialTicks;
    }

    public static final class Pre extends RenderGameOverlayEvent {
        public Pre(ElementType type, float partialTicks) {
            super(type, partialTicks, true);
        }
    }

    public enum ElementType {
        ALL,
        HELMET,
        PORTAL,
        CROSSHAIRS,
        BOSSHEALTH,
        BOSSINFO,
        ARMOR,
        HEALTH,
        FOOD,
        AIR,
        HOTBAR,
        EXPERIENCE,
        TEXT,
        HEALTHMOUNT,
        JUMPBAR,
        CHAT,
        PLAYER_LIST,
        DEBUG,
        POTION_ICONS,
        SUBTITLES,
        FPS_GRAPH,
        VIGNETTE
    }
}
