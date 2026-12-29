package dev.jwall64.mdcfg.mc.impl;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import dev.jwall64.mdcfg.ConfigObject;
import dev.jwall64.mdcfg.ConfigSection;
import dev.jwall64.mdcfg.codec.FileWrapper;
import dev.jwall64.mdcfg.mc.api.ServerConfigFolders;
import dev.jwall64.mdcfg.serializer.ConfigContext;
import dev.jwall64.mdcfg.serializer.SerializeResult;
import dev.jwall64.mdcfg.sql.DatabasePreset;
import dev.jwall64.mdcfg.sqlv2.PresetRegistry;

import java.nio.file.Path;

public class Init implements ModInitializer {

    private static final Logger log = LoggerFactory.getLogger("MidnightConfig");

    private static final ConfigSection DEFAULTS = new ConfigSection()
            .with("repository", new ConfigSection()
                    .with("type", "maven")
                    .with("folder", "config/MidnightConfig/sql_drivers"))
            .with("presets", new ConfigSection()
                    .with("default",
                            new DatabasePreset("h2", "default", null, null, null, null, new ConfigSection()),
                            DatabasePreset.SERIALIZER
                    )
            )
            .with("db_presets", new ConfigSection());

    @Override
    public void onInitialize() {

        ServerLifecycleEvents.SERVER_STARTING.register(server -> {

            Path configDir = ServerConfigFolders.createConfigFolder(server, "MidnightConfig").orElse(null);
            if(configDir == null) {
                log.error("Could not create config folder for MidnightConfig");
                return;
            }

            FileWrapper<ConfigObject> config = ServerConfigFolders.FILE_CODEC_REGISTRY.findOrCreate(ConfigContext.INSTANCE, "config", configDir, DEFAULTS);
            config.load();


            SerializeResult<dev.jwall64.mdcfg.sql.PresetRegistry> reg = dev.jwall64.mdcfg.sql.PresetRegistry.serializer(configDir).deserialize(ConfigContext.INSTANCE, config.getRoot());
            if(reg.isComplete()) {
                ((ServerExtension) server).setPresetRegistry(reg.getOrThrow());
            } else {
                log.error("Unable to parse preset registry!", reg.getError());
            }


            SerializeResult<PresetRegistry> regv2 = PresetRegistry.SERIALIZER.deserialize(ConfigContext.INSTANCE, config.getRoot());
            if(regv2.isComplete()) {
                ((ServerExtension) server).setPresetRegistryV2(regv2.getOrThrow());
            } else {
                log.error("Unable to parse preset registry v2!", regv2.getError());
            }

        });
    }
}
