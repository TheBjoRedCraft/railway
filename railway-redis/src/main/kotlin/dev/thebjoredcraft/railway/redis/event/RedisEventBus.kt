package dev.thebjoredcraft.railway.redis.event

import dev.thebjoredcraft.railway.redis.RedisConnection
import dev.thebjoredcraft.railway.redis.serialization.RailwayCodec
import dev.thebjoredcraft.railway.redis.serialization.railwayCodec
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.reactor.awaitSingle
import org.redisson.api.RTopicReactive

object RedisEventBus {
    /**
     * Publishes the event to all listening instances, including this one.
     *
     * @return the amount of instances which received the event
     */
    suspend inline fun <reified T : RedisEvent> publish(event: T): Long =
        publish(T::class.java, railwayCodec(), event)

    /**
     * Listens to the event as long as the returned flow is collected.
     * Has to be collected again after a reconnect.
     */
    inline fun <reified T : RedisEvent> listen(): Flow<T> =
        listen(T::class.java, railwayCodec())

    @PublishedApi
    internal suspend fun <T : RedisEvent> publish(
        type: Class<T>,
        codec: RailwayCodec<T>,
        event: T
    ): Long = topic(type, codec).publish(event).awaitSingle()

    @PublishedApi
    internal fun <T : RedisEvent> listen(type: Class<T>, codec: RailwayCodec<T>): Flow<T> =
        callbackFlow {
            val topic = topic(type, codec)
            val listenerId = topic.addListener(type) { _, event -> trySend(event) }.awaitSingle()

            awaitClose { topic.removeListener(listenerId).subscribe() }
        }.buffer(Channel.UNLIMITED)

    private fun topic(type: Class<*>, codec: RailwayCodec<*>): RTopicReactive {
        val client = RedisConnection.redisClient ?: error("Redis is not connected.")
        return client.reactive().getTopic("railway:event:${type.name}", codec)
    }
}
