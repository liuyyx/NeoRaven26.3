package xyz.daikirai.compat;

public interface Cancellable {
    boolean isCanceled();

    void setCanceled(boolean canceled);
}
