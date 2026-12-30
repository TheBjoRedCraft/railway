package dev.thebjoredcraft.railway.redis.event

import dev.thebjoredcraft.railway.redis.serialization.RailwayCodec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import org.redisson.api.RTopic
import org.redisson.api.RedissonClient
import org.slf4j.LoggerFactory

internal class RedisListenerRegistration<T : RedisEvent>(
    private val listener: RedisListener<T>,
    private val type: Class<T>,
    private val codec: RailwayCodec<T>,
    scope: CoroutineScope
) {
    private val logger = LoggerFactory.getLogger(listener::class.java)
    private val events = Channel<T>(Channel.UNLIMITED)
    private var topic: RTopic? = null
    private var listenerId = 0

    // one coroutine per listener, so the events are handled in order
    private val job = scope.launch {
        for (event in events) {
            try {
                listener.onEvent(event)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.error("Failed to handle redis event ${type.name}", e)
            }
        }
    }

    fun subscribe(client: RedissonClient) {
        topic = client.getTopic(RedisEventBus.channelName(type), codec).also {
            listenerId = it.addListener(type) { _, event -> events.trySend(event) }
        }
    }

    fun unsubscribe(connected: Boolean) {
        if (connected) topic?.removeListener(listenerId)
        job.cancel()
    }
}
