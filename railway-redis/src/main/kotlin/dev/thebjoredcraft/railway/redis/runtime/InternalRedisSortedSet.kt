package dev.thebjoredcraft.railway.redis.runtime

import dev.thebjoredcraft.railway.redis.api.RedisSortedSet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.reactor.awaitSingle
import kotlinx.coroutines.reactor.awaitSingleOrNull
import org.redisson.api.RScoredSortedSetReactive

class InternalRedisSortedSet<T>(
    private val sortedSet: RScoredSortedSetReactive<T>
) : RedisSortedSet<T> {
    override suspend fun add(score: Double, value: T): Boolean =
        sortedSet.add(score, value).awaitSingle()

    override suspend fun remove(value: T): Boolean = sortedSet.remove(value).awaitSingle()
    override suspend fun score(value: T): Double? = sortedSet.getScore(value).awaitSingleOrNull()
    override fun members(): Flow<T> = flow {
        emitAll(sortedSet.valueRange(0, -1).awaitSingle().asFlow())
    }

    override suspend fun size(): Int = sortedSet.size().awaitSingle()
}
