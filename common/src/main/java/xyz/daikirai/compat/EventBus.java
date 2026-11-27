package xyz.daikirai.compat;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

/** Forge-style reflection event bus used by the common, loader-independent source tree. */
public final class EventBus {
    private static final boolean DEBUG_EVENTS = Boolean.getBoolean("neoraven.debugEvents");

    private final Map<Class<?>, CopyOnWriteArrayList<Listener>> listeners = new ConcurrentHashMap<>();
    private final Set<Object> registered = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Class<?>, AtomicLong> eventCounts = DEBUG_EVENTS ? new ConcurrentHashMap<>() : Map.of();
    private long registrationOrder;

    public synchronized void register(Object subscriber) {
        if (subscriber == null || !registered.add(subscriber)) {
            return;
        }
        boolean found = false;
        try {
            for (Class<?> type = subscriber.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
                for (Method method : type.getDeclaredMethods()) {
                    SubscribeEvent annotation = method.getAnnotation(SubscribeEvent.class);
                    if (annotation == null) {
                        continue;
                    }
                    if (method.getParameterCount() != 1 || method.getReturnType() != Void.TYPE) {
                        throw new IllegalArgumentException("Invalid event subscriber: " + method);
                    }
                    method.setAccessible(true);
                    Listener listener = new Listener(subscriber, method, annotation,
                            registrationOrder++);
                    var entries = listeners.computeIfAbsent(method.getParameterTypes()[0],
                            key -> new CopyOnWriteArrayList<>());
                    int position = Collections.binarySearch(entries, listener, Listener.ORDER);
                    entries.add(position < 0 ? -position - 1 : position, listener);
                    found = true;
                }
            }
        } catch (RuntimeException | Error failure) {
            unregister(subscriber);
            throw failure;
        }
        if (!found) {
            registered.remove(subscriber);
        }
    }

    public synchronized void unregister(Object subscriber) {
        if (subscriber == null) {
            return;
        }
        registered.remove(subscriber);
        listeners.values().forEach(entries -> entries.removeIf(listener -> listener.owner == subscriber));
    }

    public <T> T post(T event) {
        if (event == null) {
            return null;
        }
        if (DEBUG_EVENTS) {
            eventCounts.computeIfAbsent(event.getClass(), key -> new AtomicLong()).incrementAndGet();
        }
        for (Class<?> type = event.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            List<Listener> entries = listeners.get(type);
            if (entries == null) {
                continue;
            }
            for (Listener listener : entries) {
                if (event instanceof Cancellable cancellable && cancellable.isCanceled()
                        && !listener.annotation.receiveCanceled()) {
                    continue;
                }
                listener.invoke(event);
            }
        }
        return event;
    }

    public Map<Class<?>, Long> debugEventCounts() {
        if (!DEBUG_EVENTS) {
            return Map.of();
        }
        Map<Class<?>, Long> snapshot = new java.util.HashMap<>();
        eventCounts.forEach((type, count) -> snapshot.put(type, count.get()));
        return Collections.unmodifiableMap(snapshot);
    }

    private record Listener(Object owner, Method method, SubscribeEvent annotation, long order) {
        private static final java.util.Comparator<Listener> ORDER = java.util.Comparator
                .comparing((Listener listener) -> listener.annotation.priority())
                .thenComparingLong(Listener::order);

        private void invoke(Object event) {
            try {
                method.invoke(owner, event);
            } catch (IllegalAccessException failure) {
                throw new IllegalStateException("Cannot access event subscriber " + method, failure);
            } catch (InvocationTargetException failure) {
                Throwable cause = failure.getCause();
                if (cause instanceof RuntimeException runtime) {
                    throw runtime;
                }
                if (cause instanceof Error error) {
                    throw error;
                }
                throw new IllegalStateException("Event subscriber failed: " + method, cause);
            }
        }
    }
}
