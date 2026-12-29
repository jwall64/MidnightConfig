package dev.jwall64.mdcfg.mc.impl;

import dev.jwall64.mdcfg.sqlv2.PresetRegistry;

import java.nio.file.Path;

public interface ServerExtension {

    Path getConfigFolder();

    dev.jwall64.mdcfg.sql.PresetRegistry getPresetRegistry();
    PresetRegistry getPresetRegistryV2();

    void setPresetRegistry(dev.jwall64.mdcfg.sql.PresetRegistry presetRegistry);
    void setPresetRegistryV2(PresetRegistry presetRegistry);

}
