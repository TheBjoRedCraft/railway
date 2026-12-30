package dev.thebjoredcraft.railway.test.redis

import dev.thebjoredcraft.railway.redis.annotations.*
import dev.thebjoredcraft.railway.redis.api.*
import kotlinx.serialization.Contextual
import kotlinx.serialization.Serializable
import java.util.*

@Serializable
data class RailwayRedisTestUser(
    val uuid: @Contextual UUID,
    val username: String
)

@RedisRepository("railway-test")
interface RailwayRedisTestRepository {
    @RedisBucketKey("user:{uuid}")
    fun user(uuid: UUID): RedisValue<RailwayRedisTestUser>

    @RedisMapKey("users")
    fun users(): RedisMap<UUID, RailwayRedisTestUser>

    @RedisSetKey("names")
    fun names(): RedisSet<String>

    @RedisSortedSetKey("scores")
    fun scores(): RedisSortedSet<String>

    @RedisQueueKey("queue")
    fun queue(): RedisQueue<List<Int>>

    @RedisDequeKey("deque")
    fun deque(): RedisDeque<String>

    @RedisStreamKey("stream")
    fun stream(): RedisStream<RailwayRedisTestUser>
}
