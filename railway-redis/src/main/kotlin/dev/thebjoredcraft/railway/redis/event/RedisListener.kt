package dev.thebjoredcraft.railway.redis.event

interface RedisListener<T : RedisEvent> {
    suspend fun onEvent(event: T)
}
