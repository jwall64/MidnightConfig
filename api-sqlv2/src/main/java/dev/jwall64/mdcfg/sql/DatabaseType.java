package dev.jwall64.mdcfg.sql;

import dev.jwall64.mdcfg.registry.Registry;
import dev.jwall64.mdcfg.serializer.Serializer;

public interface DatabaseType<T> {

    SqlConnectionInfo getConnectionInfo(T config);

    Serializer<T> configSerializer();

    default Serializer<Prefab<T>> prefabSerializer() {
        return configSerializer().flatMap(Prefab<T>::config, t -> new Prefab<T>(this, t));
    }

    default String id() {
        return TYPES.getId(this);
    }

    record Prefab<T>(DatabaseType<T> type, T config) {
        public SqlConnectionInfo getConnectionInfo() {
            return type.getConnectionInfo(config);
        }
    }

    static Registry<String, DatabaseType<?>> TYPES = Registry.createStringRegistry();
    static Serializer<DatabaseType<?>> SERIALIZER = TYPES.byIdSerializer();
    static Serializer<Prefab<?>> PREFAB_SERIALIZER = TYPES.byIdSerializer().dispatch((ctx, type) -> type.prefabSerializer(), (ctx, prefab) -> prefab.type());

}
