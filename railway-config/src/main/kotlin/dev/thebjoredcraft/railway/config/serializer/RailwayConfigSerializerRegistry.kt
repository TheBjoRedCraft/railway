package dev.thebjoredcraft.railway.config.serializer

import org.spongepowered.configurate.kotlin.dataClassFieldDiscoverer
import org.spongepowered.configurate.objectmapping.FieldDiscoverer
import org.spongepowered.configurate.objectmapping.ObjectMapper
import org.spongepowered.configurate.serialize.TypeSerializer
import org.spongepowered.configurate.serialize.TypeSerializerCollection

object RailwayConfigSerializerRegistry {
    private val serializerBuilder = TypeSerializerCollection.builder()
        .registerAll(TypeSerializerCollection.defaults())
        .register(EnumValueSerializer)
        .register(FileSerializer)
        .register(PathSerializer)
        .register(PatternSerializer)
        .register(UriSerializer)
        .register(UrlSerializer)
        .register(UuidSerializer)

    private val mapperDiscoverers = mutableListOf(
        dataClassFieldDiscoverer()
    )

    fun <T : Any> register(type: Class<T>, serializer: TypeSerializer<in T>) {
        serializerBuilder.register(type, serializer)
    }

    fun register(discoverer: FieldDiscoverer<*>) {
        mapperDiscoverers.add(discoverer)
    }

    internal fun buildSerializers(): TypeSerializerCollection =
        serializerBuilder.build()

    internal fun buildMapperFactory(): ObjectMapper.Factory =
        ObjectMapper.factoryBuilder()
            .apply {
                mapperDiscoverers.forEach(::addDiscoverer)
            }
            .build()
}