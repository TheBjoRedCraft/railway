package dev.thebjoredcraft.railway.redis.runtime

import dev.thebjoredcraft.railway.redis.api.RedisStream
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.reactor.awaitSingle
import org.redisson.api.RStreamReactive
import org.redisson.api.stream.StreamAddArgs
import org.redisson.api.stream.StreamMessageId

class InternalRedisStream<T>(
    private val stream: RStreamReactive<String, T>
) : RedisStream<T> {
    override suspend fun add(value: T): String =
        stream.add(StreamAddArgs.entry(VALUE_FIELD, value)).awaitSingle().toString()

    override suspend fun remove(id: String): Boolean =
        stream.remove(id.toMessageId()).awaitSingle() > 0

    override fun entries(afterId: String?): Flow<Pair<String, T>> = flow {
        // exclusive ranges require redis 6.2, so just start at the next possible id
        val start = afterId?.toMessageId()?.let { StreamMessageId(it.id0, it.id1 + 1) }
            ?: StreamMessageId.MIN

        stream.range(start, StreamMessageId.MAX).awaitSingle().forEach { (id, fields) ->
            emit(id.toString() to fields.getValue(VALUE_FIELD))
        }
    }

    override suspend fun size(): Long = stream.size().awaitSingle()

    private fun String.toMessageId(): StreamMessageId {
        val (time, sequence) = split("-")
        return StreamMessageId(time.toLong(), sequence.toLong())
    }

    private companion object {
        const val VALUE_FIELD = "value"
    }
}
