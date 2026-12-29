package dev.jwall64.mdcfg.sqlv2;

import java.util.Map;
import java.util.Optional;

import dev.jwall64.mdcfg.ConfigSection;
import dev.jwall64.mdcfg.serializer.Serializer;

public class PresetRegistry {

    private final Map<String, ConfigSection> presets;

    public PresetRegistry(Map<String, ConfigSection> presets) {
        this.presets = presets;
    }

    public Optional<SqlConnectionManager> create(String preset) {

        ConfigSection cfg = presets.get(preset);
        if(cfg == null) return Optional.empty();

        return SqlConnectionManager.create(cfg);
    }

    public Optional<SqlConnectionManager> create(String preset, ConfigSection overrides) {

        ConfigSection cfg = presets.get(preset);
        if(cfg == null) return Optional.empty();

        cfg = cfg.copy();
        cfg.fillOverwrite(overrides);
        return SqlConnectionManager.create(cfg);
    }

    public Optional<SqlConnectionManager> create(ConfigSection config) {
        Optional<String> preset = config.getOptional("preset", Serializer.STRING);
        if(preset.isPresent()) {
            return create(preset.get(), config);
        } else {
            return SqlConnectionManager.create(config);
        }
    }

    public static final Serializer<PresetRegistry> SERIALIZER = ConfigSection.SERIALIZER.mapOf().<PresetRegistry>flatMap(pr -> pr.presets, PresetRegistry::new);
}
