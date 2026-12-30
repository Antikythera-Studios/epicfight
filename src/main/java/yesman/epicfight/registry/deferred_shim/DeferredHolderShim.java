package yesman.epicfight.registry.deferred_shim;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/// Registration handle. Pass its native registry reference to Minecraft's holder APIs.
public class DeferredHolderShim<T, I extends T> implements Supplier<I> {
    private static final Logger LOGGER = LoggerFactory.getLogger("epicfight");
    private final ResourceKey<T> key;
    private final Supplier<I> supplier;
    private I value;
    private Holder.Reference<T> holder;

    @SuppressWarnings("unchecked")
    public DeferredHolderShim(Object registryKey, Identifier location, Supplier<I> supplier) {
        this.key = ResourceKey.create((ResourceKey<Registry<T>>) registryKey, location);
        this.supplier = supplier;
    }

    public static <T> DeferredHolderShim<T, T> lookup(Registry<T> registry, Identifier location) {
        Holder.Reference<T> reference = registry.get(location).orElse(null);
        if (reference == null || !reference.isBound()) {
            return null;
        }
        T value = reference.value();
        DeferredHolderShim<T, T> result = new DeferredHolderShim<>(registry.key(), location, () -> value);
        result.value = value;
        result.holder = reference;
        return result;
    }

    void bind(Registry<T> registry) {
        if (this.holder != null) {
            return;
        }
        I supplied = this.supplier.get();
        Holder.Reference<T> reference = Registry.registerForHolder(registry, this.key, supplied);
        this.value = supplied;
        this.holder = reference;
    }

    @Override
    public I get() {
        if (this.value == null) {
            LOGGER.warn("Accessed before registration: {}", this.key);
        }
        return this.value;
    }

    public I value() {
        return this.get();
    }

    public boolean isPresent() {
        return this.value != null;
    }

    public ResourceKey<T> getKey() {
        return this.key;
    }

    public Identifier getId() {
        return this.key.identifier();
    }

    public Optional<Holder<T>> getHolder() {
        return Optional.ofNullable(this.holder);
    }

    public Holder<T> asHolder() {
        if (this.holder == null) {
            throw new IllegalStateException("Unregistered entry " + this.key);
        }
        return this.holder;
    }

    @Override
    public String toString() {
        return "DeferredHolderShim[" + this.key.identifier() + "]";
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof DeferredHolderShim<?, ?> handle && Objects.equals(this.key, handle.key);
    }

    @Override
    public int hashCode() {
        return this.key.hashCode();
    }
}
