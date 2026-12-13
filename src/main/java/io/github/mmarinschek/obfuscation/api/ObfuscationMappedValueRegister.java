package io.github.mmarinschek.obfuscation.api;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class ObfuscationMappedValueRegister {

    Map<String, ObfuscationMappedValues> mappedValues = new HashMap<>();

    public void register(String nameOfRegister, Object key, Object value) {
        ObfuscationMappedValues obfuscationMappedValues = mappedValues.computeIfAbsent(nameOfRegister,
            k -> new ObfuscationMappedValues(nameOfRegister));
        obfuscationMappedValues.register(key, value);
    }

    public Object getRegisteredValue(String nameOfRegister, Object key) {
        return getMappedValues(nameOfRegister).getRegisteredValue(key);
    }

    public ObfuscationMappedValues getMappedValues(String nameOfRegister) {
        return Objects.requireNonNull(mappedValues.get(nameOfRegister), "No registry found for : "+nameOfRegister);
    }

    public boolean isRegistered(String nameOfRegister, Object key) {
        return mappedValues.containsKey(nameOfRegister) && mappedValues.get(nameOfRegister).containsKey(key);
    }
}
