package dev.thebjoredcraft.railway.redis.api

import kotlinx.coroutines.flow.Flow

interface RedisSortedSet<T> {
    suspend fun add(score: Double, value: T): Boolean
    suspend fun remove(value: T): Boolean
    suspend fun score(value: T): Double?
    fun members(): Flow<T>
    suspend fun size(): Int
}
