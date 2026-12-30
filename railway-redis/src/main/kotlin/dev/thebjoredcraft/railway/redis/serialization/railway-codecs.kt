package dev.thebjoredcraft.railway.redis.serialization

import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.contextual
import kotlinx.serialization.serializer
import org.redisson.client.codec.StringCodec
import org.redisson.codec.CompositeCodec

@PublishedApi
internal val railwayJson = Json {
    ignoreUnknownKeys = true
    serializersModule = SerializersModule {
        contextual(UuidSerializer)
    }
}

inline fun <reified T> railwayCodec() =
    RailwayCodec<T>(railwayJson.serializersModule.serializer(), railwayJson)

inline fun <reified K, reified V> railwayMapCodec() =
    CompositeCodec(railwayCodec<K>(), railwayCodec<V>())

inline fun <reified T> railwayStreamCodec() =
    CompositeCodec(StringCodec.INSTANCE, railwayCodec<T>())
