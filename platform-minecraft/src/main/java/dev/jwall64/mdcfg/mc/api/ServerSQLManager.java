package dev.jwall64.mdcfg.mc.api;

import net.minecraft.server.MinecraftServer;
import dev.jwall64.mdcfg.mc.impl.ServerSQLManagerImpl;
import dev.jwall64.mdcfg.sqlv2.PresetRegistry;

public interface ServerSQLManager {

    @Deprecated
    static dev.jwall64.mdcfg.sql.PresetRegistry getPresetRegistry(MinecraftServer server) {
        return ServerSQLManagerImpl.getPresetRegistry(server);
    }

    static PresetRegistry getPresetRegistryV2(MinecraftServer server) {
        return ServerSQLManagerImpl.getPresetRegistryV2(server);
    }

}
