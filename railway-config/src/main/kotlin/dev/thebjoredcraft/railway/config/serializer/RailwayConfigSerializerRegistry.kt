package dev.thebjoredcraft.railway.config.serializer

import org.spongepowered.configurate.kotlin.dataClassFieldDiscoverer
import org.spongepowered.configurate.objectmapping.FieldDiscoverer
import org.spongepowered.configurate.objectmapping.ObjectMapper
import org.spongepowered.configurate.serialize.TypeSerializer
import org.spongepowered.configurate.serialize.TypeSerializerCollection
import java.util.concurrent.CopyOnWriteArrayList

object RailwayConfigSerializerRegistry {
    private class Registration<T : Any>(
        val type: Class<T>,
        val serializer: TypeSerializer<in T>
    ) {
        fun applyTo(builder: TypeSerializerCollection.Builder) {
            builder.register(type, serializer)
        }
    }

    private val customSerializers = CopyOnWriteArrayList<Registration<*>>()
    private val customDiscoverers = CopyOnWriteArrayList<FieldDiscoverer<*>>()

    fun <T : Any> register(type: Class<T>, serializer: TypeSerializer<in T>) {
        customSerializers.removeIf { it.type == type }
        customSerializers.add(Registration(type, serializer))
    }

    fun register(discoverer: FieldDiscoverer<*>) {
        customDiscoverers.add(discoverer)
    }

    internal fun buildMapperFactory(): ObjectMapper.Factory =
        ObjectMapper.factoryBuilder()
            .apply { customDiscoverers.forEach(::addDiscoverer) }
            .addDiscoverer(dataClassFieldDiscoverer())
            .build()

    internal fun buildSerializers(): TypeSerializerCollection {
        val builder = TypeSerializerCollection.builder()
            .registerAll(TypeSerializerCollection.defaults())
            .registerAnnotatedObjects(buildMapperFactory())
            .register(EnumValueSerializer)
            .register(FileSerializer)
            .register(PathSerializer)
            .register(PatternSerializer)
            .register(UriSerializer)
            .register(UrlSerializer)
            .register(UuidSerializer)

        customSerializers.forEach { it.applyTo(builder) }
        return builder.build()
    }
}