package dev.thebjoredcraft.railway.test.redis

import dev.thebjoredcraft.railway.redis.event.RedisEvent
import kotlinx.serialization.Serializable

@Serializable
data class RailwayRedisTestEvent(
    val user: RailwayRedisTestUser,
    val number: Int
) : RedisEvent
