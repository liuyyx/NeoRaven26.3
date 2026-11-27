package xyz.daikirai.compat;

public final class ThreadQuickExitException extends RuntimeException {
    public ThreadQuickExitException() {
        super("quick exit");
    }
}
