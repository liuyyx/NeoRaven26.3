package xyz.daikirai.compat;

public abstract class Event implements Cancellable {
    private final boolean cancellable;
    private boolean canceled;

    protected Event() {
        this(false);
    }

    protected Event(boolean cancellable) {
        this.cancellable = cancellable;
    }

    public final boolean isCancellable() {
        return cancellable;
    }

    @Override
    public boolean isCanceled() {
        return canceled;
    }

    @Override
    public void setCanceled(boolean canceled) {
        if (canceled && !cancellable) {
            throw new UnsupportedOperationException(getClass().getName() + " is not cancellable");
        }
        this.canceled = canceled;
    }
}
