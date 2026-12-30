package dev.thebjoredcraft.railway.test.redis

import dev.thebjoredcraft.railway.redis.event.RedisListener
import kotlinx.coroutines.channels.Channel

class RailwayRedisTestListener : RedisListener<RailwayRedisTestEvent> {
    val received = Channel<RailwayRedisTestEvent>(Channel.UNLIMITED)

    override suspend fun onEvent(event: RailwayRedisTestEvent) {
        check(event.number >= 0) { "Expected test failure" }
        received.send(event)
    }
}
