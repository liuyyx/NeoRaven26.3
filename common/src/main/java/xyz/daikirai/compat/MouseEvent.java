package xyz.daikirai.compat;

public final class MouseEvent extends Event {
    public final int button;
    public final boolean buttonstate;
    public final int dx;
    public final int dy;
    public final int dwheel;
    public final int x;
    public final int y;

    public MouseEvent(int button, boolean buttonstate, int dx, int dy, int dwheel, int x, int y) {
        super(true);
        this.button = button;
        this.buttonstate = buttonstate;
        this.dx = dx;
        this.dy = dy;
        this.dwheel = dwheel;
        this.x = x;
        this.y = y;
    }

    public MouseEvent() {
        this(-1, false, 0, 0, 0, 0, 0);
    }

    public MouseEvent(int button, boolean buttonstate) {
        this(button, buttonstate, 0, 0, 0, 0, 0);
    }
}
