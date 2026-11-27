package xyz.daikirai.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class ReflectionHelper {
    private ReflectionHelper() {
    }

    public static Field findField(Class<?> owner, String... names) {
        for (String name : names) {
            for (Class<?> type = owner; type != null; type = type.getSuperclass()) {
                try {
                    Field field = type.getDeclaredField(name);
                    field.setAccessible(true);
                    return field;
                } catch (NoSuchFieldException ignored) {
                }
            }
        }
        throw new IllegalArgumentException("Cannot find field in " + owner.getName() + ": " + String.join(", ", names));
    }

    public static Method findMethod(Class<?> owner, String... names) {
        for (String name : names) {
            for (Method method : owner.getDeclaredMethods()) {
                if (method.getName().equals(name)) {
                    method.setAccessible(true);
                    return method;
                }
            }
            for (Class<?> type = owner.getSuperclass(); type != null; type = type.getSuperclass()) {
                for (Method method : type.getDeclaredMethods()) {
                    if (method.getName().equals(name)) {
                        method.setAccessible(true);
                        return method;
                    }
                }
            }
        }
        throw new IllegalArgumentException("Cannot find method in " + owner.getName() + ": " + String.join(", ", names));
    }

    public static Method findMethod(Class<?> owner, Object instance, String[] names, Class<?>... parameterTypes) {
        for (String name : names) {
            for (Class<?> type = owner; type != null; type = type.getSuperclass()) {
                try {
                    Method method = type.getDeclaredMethod(name, parameterTypes);
                    method.setAccessible(true);
                    return method;
                } catch (NoSuchMethodException ignored) {
                }
            }
        }
        return findMethod(owner, names);
    }

    @SuppressWarnings("unchecked")
    public static <T, E> T getPrivateValue(Class<? super E> owner, E instance, String... names) {
        try {
            return (T) findField(owner, names).get(instance);
        } catch (IllegalAccessException failure) {
            throw new IllegalStateException(failure);
        }
    }

    public static <T, E> void setPrivateValue(Class<? super T> owner, T instance, E value, String... names) {
        try {
            findField(owner, names).set(instance, value);
        } catch (IllegalAccessException failure) {
            throw new IllegalStateException(failure);
        }
    }
}
