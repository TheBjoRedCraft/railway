package dev.thebjoredcraft.railway.redis.event

import dev.thebjoredcraft.railway.redis.RedisConnection
import dev.thebjoredcraft.railway.redis.serialization.RailwayCodec
import dev.thebjoredcraft.railway.redis.serialization.railwayCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.reactor.awaitSingle
import org.redisson.api.RedissonClient
import org.slf4j.LoggerFactory

object RedisEventBus {
    private val logger = LoggerFactory.getLogger("RailwayRedis")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val registrations = mutableMapOf<RedisListener<*>, RedisListenerRegistration<*>>()

    /**
     * Publishes the event to all listening instances, including this one.
     *
     * @return the amount of instances which received the event
     */
    suspend inline fun <reified T : RedisEvent> publish(event: T): Long =
        publish(T::class.java, railwayCodec(), event)

    /**
     * Publishes the event without waiting for the result, failures are only logged.
     */
    inline fun <reified T : RedisEvent> fireAndForget(event: T) =
        fireAndForget(T::class.java, railwayCodec(), event)

    /**
     * Registers the listener until it is unregistered, it also survives reconnects.
     * Can be called before the connection is created.
     */
    inline fun <reified T : RedisEvent> register(listener: RedisListener<T>) =
        register(listener, T::class.java, railwayCodec())

    @Synchronized
    fun unregister(listener: RedisListener<*>) {
        registrations.remove(listener)?.unsubscribe(RedisConnection.redisClient != null)
    }

    @PublishedApi
    internal suspend fun <T : RedisEvent> publish(
        type: Class<T>,
        codec: RailwayCodec<T>,
        event: T
    ): Long {
        val client = RedisConnection.redisClient ?: error("Redis is not connected.")
        return client.reactive().getTopic(channelName(type), codec).publish(event).awaitSingle()
    }

    @PublishedApi
    internal fun <T : RedisEvent> fireAndForget(
        type: Class<T>,
        codec: RailwayCodec<T>,
        event: T
    ) {
        runCatching {
            val client = RedisConnection.redisClient ?: error("Redis is not connected.")
            client.getTopic(channelName(type), codec).publishAsync(event).whenComplete { _, e ->
                if (e != null) logFailure(type, e)
            }
        }.onFailure { logFailure(type, it) }
    }

    @PublishedApi
    @Synchronized
    internal fun <T : RedisEvent> register(
        listener: RedisListener<T>,
        type: Class<T>,
        codec: RailwayCodec<T>
    ) {
        check(listener !in registrations) { "Listener is already registered." }

        val registration = RedisListenerRegistration(listener, type, codec, scope)
        RedisConnection.redisClient?.let { registration.subscribe(it) }
        registrations[listener] = registration
    }

    @Synchronized
    internal fun subscribeAll(client: RedissonClient) =
        registrations.values.forEach { it.subscribe(client) }

    private fun logFailure(type: Class<*>, cause: Throwable) =
        logger.error("Failed to publish redis event ${type.name}", cause)

    internal fun channelName(type: Class<*>) = "railway:event:${type.name}"
}
