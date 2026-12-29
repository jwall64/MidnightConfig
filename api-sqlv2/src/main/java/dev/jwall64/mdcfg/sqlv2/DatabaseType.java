package dev.jwall64.mdcfg.sqlv2;

import dev.jwall64.mdcfg.registry.Registry;
import dev.jwall64.mdcfg.serializer.SerializeContext;
import dev.jwall64.mdcfg.serializer.SerializeResult;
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

    static <T, DT extends DatabaseType<T>> DT register(String id, DT type) {
        TYPES.register(id, type);
        return type;
    }

    static <T, O> SerializeResult<O> serializePrefab(SerializeContext<O> context, Prefab<T> value) {
        if(value.type() == null || value.type().configSerializer() == null) {
            return SerializeResult.failure("Unable to serialize prefab with invalid database type!");
        }
        SerializeResult<O> configResult = value.type().prefabSerializer().serialize(context, value);
        if(!configResult.isComplete()) return SerializeResult.failure(
                "Unable to serialize config for " + value.type() + "!", configResult.getError());

        SerializeResult<O> typeResult = SERIALIZER.serialize(context, value.type());
        if(!typeResult.isComplete()) return SerializeResult.failure(
                "Unable to serialize type for " + value.type() + "!", typeResult.getError());

        O out = context.set("type", typeResult.getOrNull(), configResult.getOrNull());
        if(context.isNull(out)) return SerializeResult.failure("Unable to serialize prefab config as a map!");
        return SerializeResult.success(out);
    }

    static Registry<String, DatabaseType<?>> TYPES = Registry.createStringRegistry();
    static Serializer<DatabaseType<?>> SERIALIZER = TYPES.byIdSerializer();
    static Serializer<Prefab<?>> PREFAB_SERIALIZER = TYPES.byIdSerializer().fieldOf("type").dispatch((ctx, type) -> type.prefabSerializer(), (ctx, prefab) -> prefab.type());

    // new Serializer<>() {
    //
    //     @Override
    //     public <O> SerializeResult<O> serialize(SerializeContext<O> context, Prefab<?> value) {
    //         return serializePrefab(context, value);
    //     }
    //
    //     @Override
    //     public <O> SerializeResult<Prefab<?>> deserialize(SerializeContext<O> context, O value) {
    //         if(context.isNull(value) || !context.isMap(value)) {
    //             return SerializeResult.failure("Unable to deserialize prefab: expected a config map!");
    //         }
    //         return SERIALIZER.deserialize(context, context.get("type", value))
    //                 .map(type -> type.prefabSerializer().deserialize(context, value));
    //     }
    // };

}
