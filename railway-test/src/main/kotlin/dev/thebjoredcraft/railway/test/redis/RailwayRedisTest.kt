package dev.thebjoredcraft.railway.test.redis

import dev.thebjoredcraft.railway.redis.RedisConnection
import dev.thebjoredcraft.railway.redis.config.RailwayRedisConfig
import dev.thebjoredcraft.railway.redis.event.RedisEventBus
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import java.time.Duration
import java.util.*

suspend fun main() {
    RedisConnection.create(RailwayRedisConfig())
    println("Connected to redis.")

    val repository = RedisConnection.getRepository<RailwayRedisTestRepository>()
    val user = RailwayRedisTestUser(UUID.randomUUID(), "testuser")

    repository.user(user.uuid).apply {
        set(user, Duration.ofMinutes(1))
        check(get() == user)
        check(ttl() != null)
        set(user)
        check(ttl() == null)
        check(delete())
        check(get() == null)
    }
    println("Tested bucket.")

    repository.users().apply {
        put(user.uuid, user)
        check(get(user.uuid) == user)
        check(containsKey(user.uuid))
        check(entries().toList() == listOf(user.uuid to user))
        check(expire(Duration.ofMinutes(1)))
        check(remove(user.uuid) == user)
        check(size() == 0)
    }
    println("Tested map.")

    repository.names().apply {
        add("a", "b")
        check(contains("a"))
        check(members().toList().sorted() == listOf("a", "b"))
        check(remove("a", "b"))
        check(size() == 0L)
    }
    println("Tested set.")

    repository.scores().apply {
        add(2.0, "second")
        add(1.0, "first")
        check(score("second") == 2.0)
        check(members().toList() == listOf("first", "second"))
        check(remove("first") && remove("second"))
        check(size() == 0)
    }
    println("Tested sorted set.")

    repository.queue().apply {
        add(listOf(1, 2))
        check(peek() == listOf(1, 2))
        check(poll() == listOf(1, 2))
        check(poll() == null)
    }
    println("Tested queue.")

    repository.deque().apply {
        addLast("last")
        addFirst("first")
        check(size() == 2)
        check(pollLast() == "last")
        check(pollFirst() == "first")
        check(pollFirst() == null)
    }
    println("Tested deque.")

    repository.stream().apply {
        val first = add(user)
        val second = add(user)
        check(entries().toList() == listOf(first to user, second to user))
        check(entries(first).toList() == listOf(second to user))
        check(remove(first) && remove(second))
        check(size() == 0L)
    }
    println("Tested stream.")

    coroutineScope {
        val events = async { RedisEventBus.listen<RailwayRedisTestEvent>().take(1000).toList() }

        // number 0 is only sent until the listener is registered
        while (RedisEventBus.publish(RailwayRedisTestEvent(user, 0)) == 0L) delay(10)
        repeat(999) { RedisEventBus.publish(RailwayRedisTestEvent(user, it + 1)) }

        check(events.await() == List(1000) { RailwayRedisTestEvent(user, it) })
    }
    println("Tested events.")

    RedisConnection.disconnect()
    println("Disconnected from redis.")
}
