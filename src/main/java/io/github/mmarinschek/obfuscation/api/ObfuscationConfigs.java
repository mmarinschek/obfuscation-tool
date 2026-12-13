package io.github.mmarinschek.obfuscation.api;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class ObfuscationConfigs {

    private final Map<String, ObfuscationConfig> fileConfigMap;
    private final String hashSeed;
    private boolean assertTypeFits = true;
    private List<Country> countries = Country.ALL;
    private CsvSettings csvSettings = new CsvSettings();

    @JsonCreator
    public ObfuscationConfigs(@JsonProperty("hashSeed") String hashSeed, @JsonProperty("fileConfigs") List<ObfuscationConfig> fileConfigs) {
        Objects.requireNonNull(fileConfigs, "fileConfigs");
        this.hashSeed = requireSeed(hashSeed);
        this.fileConfigMap = new LinkedHashMap<>();

        for(ObfuscationConfig config : fileConfigs) {
            this.fileConfigMap.put(config.getFileName(), config);
        }
    }

    public ObfuscationConfigs(@JsonProperty("hashSeed") String hashSeed) {
        this.hashSeed = requireSeed(hashSeed);
        this.fileConfigMap = new LinkedHashMap<>();
    }

    private static String requireSeed(String hashSeed) {
        if (hashSeed == null || hashSeed.isEmpty()) {
            throw new IllegalArgumentException("the hash seed must not be null or empty");
        }
        return hashSeed;
    }

    public ObfuscationConfig getConfigForFile(String fileName) {
        return Objects.requireNonNull(fileConfigMap.get(fileName), "config for file : "+fileName+" not found");
    }

    public Collection<String> getAllConfiguredFiles() {
        return fileConfigMap.keySet();
    }

    public String getHashSeed() {
        return hashSeed;
    }

    @SuppressWarnings("unused")
    public ObfuscationConfigs withAssertTypeFits(boolean assertTypeFits) {
        this.assertTypeFits = assertTypeFits;
        return this;
    }

    public ObfuscationConfigs withCountries(Country... countries) {
        this.countries = Country.listOf(countries);
        return this;
    }

    public List<Country> getCountries() {
        return countries;
    }

    public ObfuscationConfigs withCsvSettings(CsvSettings csvSettings) {
        this.csvSettings = Objects.requireNonNull(csvSettings, "csvSettings");
        return this;
    }

    public CsvSettings getCsvSettings() {
        return csvSettings;
    }

    public boolean isAssertTypeFits() {
        return assertTypeFits;
    }

    public ObfuscationConfigs addFileConfig(ObfuscationConfig config) {
        this.fileConfigMap.put(config.getFileName(), config);
        return this;
    }
}
