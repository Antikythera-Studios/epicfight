package yesman.epicfight.compat.kubejs;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import dev.latvian.mods.kubejs.script.ConsoleJS;

public class CallbackUtils {
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    public static <T> boolean safeCallback(Consumer<T> consumer, T value, String errorMessage) {
        try {
            consumer.accept(value);
        } catch (Throwable e) {
            report(errorMessage, e);
            return false;
        }
        return true;
    }

    public static <T, U> boolean biSafeCallback(BiConsumer<T, U> consumer, T value, U otherValue, String errorMessage) {
        try {
            consumer.accept(value, otherValue);
        } catch (Throwable e) {
            report(errorMessage, e);
            return false;
        }
        return true;
    }

    /// Returns the result of a script function, or the fallback when the script fails or returns nothing.
    public static <R> R safeGet(Supplier<R> supplier, R fallback, String errorMessage) {
        try {
            R result = supplier.get();
            return result == null ? fallback : result;
        } catch (Throwable e) {
            report(errorMessage, e);
            return fallback;
        }
    }

    /// Logs each script error once, since most callbacks run every tick or every frame.
    private static void report(String errorMessage, Throwable error) {
        if (REPORTED.add(errorMessage + error)) {
            ConsoleJS.STARTUP.error(errorMessage, error);
        }
    }
}
