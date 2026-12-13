package io.github.mmarinschek.obfuscation.api;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class ObfuscationMappedValues {
    private final Map<Object, Object> values = new HashMap<>();
    private final String registerName;

    public ObfuscationMappedValues(String registerName) {
        this.registerName = Objects.requireNonNull(registerName, "registerName");
    }

    public void register(Object key, Object value) {
        this.values.put(key, value);
    }

    public Object getRegisteredValue(Object key) {
        return Objects.requireNonNull(this.values.get(key), "No value found for key : "+key+" in register : "+registerName);
    }

    public boolean containsKey(Object key) {
        return this.values.containsKey(key);
    }
}
