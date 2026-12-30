package dev.thebjoredcraft.railway.redis.api

import kotlinx.coroutines.flow.Flow

interface RedisStream<T> {
    suspend fun add(value: T): String
    suspend fun remove(id: String): Boolean
    fun entries(afterId: String? = null): Flow<Pair<String, T>>
    suspend fun size(): Long
}
