package dev.jwall64.mdcfg.mc.mixin;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.*;
import dev.jwall64.mdcfg.mc.impl.ServerExtension;
import dev.jwall64.mdcfg.mc.impl.ServerConfigFoldersImpl;
import dev.jwall64.mdcfg.sqlv2.PresetRegistry;

import java.nio.file.Path;

@Mixin(MinecraftServer.class)
@Implements(@Interface(iface = ServerExtension.class, prefix = "mdcfg$"))
public abstract class MixinMinecraftServer {

    @Shadow public abstract boolean isDedicatedServer();

    @Shadow @Final protected LevelStorageSource.LevelStorageAccess storageSource;

    @Unique private dev.jwall64.mdcfg.sql.PresetRegistry mdcfg$presetRegistryV1;
    @Unique private PresetRegistry mdcfg$presetRegistry;

    public Path mdcfg$getConfigFolder() {

        if(isDedicatedServer()) {
            return ServerConfigFoldersImpl.getGlobalConfigFolder();
        }

        return storageSource.getLevelPath(ServerConfigFoldersImpl.CONFIG_DIR);
    }

    public void mdcfg$setPresetRegistry(dev.jwall64.mdcfg.sql.PresetRegistry presetRegistry) {
        this.mdcfg$presetRegistryV1 = presetRegistry;
    }

    public dev.jwall64.mdcfg.sql.PresetRegistry mdcfg$getPresetRegistry() {
        return mdcfg$presetRegistryV1;
    }

    public void mdcfg$setPresetRegistryV2(PresetRegistry presetRegistry) {
        this.mdcfg$presetRegistry = presetRegistry;
    }

    public PresetRegistry mdcfg$getPresetRegistryV2() {
        return mdcfg$presetRegistry;
    }

}
