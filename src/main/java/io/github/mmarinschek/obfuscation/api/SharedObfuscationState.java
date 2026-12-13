package io.github.mmarinschek.obfuscation.api;

import java.util.HashMap;
import java.util.Map;

/**
 * Holds max length state that must be shared across all files during obfuscation.
 * This ensures consistent obfuscation regardless of file processing order.
 * <br/>
 * Separate from ObfuscationContext which holds per-file state.
 */
public class SharedObfuscationState {

    private final Map<MaxLengthKey, Integer> maxLengths = new HashMap<>();

    public void updateMaxLength(MaxLengthKey.ByFieldName key, int length) {
        maxLengths.merge(key, length, Math::max);
    }

    public void updateMaxLength(MaxLengthKey.ByContentGroup key, int length) {
        maxLengths.merge(key, length, Math::max);
    }

    public int getMaxLength(MaxLengthKey key) {
        return maxLengths.getOrDefault(key, Integer.MAX_VALUE);
    }
}
