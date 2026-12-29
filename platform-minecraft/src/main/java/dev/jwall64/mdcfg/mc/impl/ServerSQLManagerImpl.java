package dev.jwall64.mdcfg.mc.impl;

import net.minecraft.server.MinecraftServer;
import dev.jwall64.mdcfg.sqlv2.PresetRegistry;

public class ServerSQLManagerImpl {

    public static dev.jwall64.mdcfg.sql.PresetRegistry getPresetRegistry(MinecraftServer server) {
        return ((ServerExtension) server).getPresetRegistry();
    }

    public static PresetRegistry getPresetRegistryV2(MinecraftServer server) {
        return ((ServerExtension) server).getPresetRegistryV2();
    }

}
