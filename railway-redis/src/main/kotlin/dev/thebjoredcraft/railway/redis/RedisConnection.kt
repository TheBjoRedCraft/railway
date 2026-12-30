package dev.thebjoredcraft.railway.redis

import dev.thebjoredcraft.railway.config.RailwayConfig
import dev.thebjoredcraft.railway.config.RailwayConfigFormat
import dev.thebjoredcraft.railway.config.manager.ConfigManager
import dev.thebjoredcraft.railway.redis.config.RailwayRedisConfig
import dev.thebjoredcraft.railway.redis.event.RedisEventBus
import io.netty.util.concurrent.FastThreadLocalThread
import org.redisson.Redisson
import org.redisson.api.RedissonClient
import org.redisson.api.RedissonReactiveClient
import org.redisson.config.Config
import java.nio.file.Path
import kotlin.concurrent.thread

object RedisConnection {
    private lateinit var configHolder: RailwayConfig<RailwayRedisConfig>
    var redisClient: RedissonClient? = null

    fun create(
        host: String,
        port: Int,
        password: String
    ) = create(
        RailwayRedisConfig(
            host = host,
            port = port,
            password = password
        )
    )

    fun create(path: Path) = create(
        ConfigManager.create(
            path = path.resolve("railway-redis.yml"),
            format = RailwayConfigFormat.YAML,
            default = RailwayRedisConfig()
        ).also {
            configHolder = it
        }.load()
    )

    fun create(config: RailwayRedisConfig) {
        val redisConfig = Config()

        redisConfig.useSingleServer().setAddress("redis://${config.host}:${config.port}")
        redisConfig.password = config.password

        runCatching {
            redisClient = Redisson.create(redisConfig).also { RedisEventBus.subscribeAll(it) }
        }.onFailure {
            error("Failed to connect to the redis: ${it.message}")
        }
    }

    inline fun <reified T> getRepository(): T {
        val client = redisClient ?: error("Redis is not connected.")
        val repoName = T::class.java.name
        val implClass = Class.forName("${repoName}Impl")
        val constructor = implClass.getDeclaredConstructor(RedissonReactiveClient::class.java)
        return constructor.newInstance(client.reactive()) as T
    }

    fun reconnect(config: RailwayRedisConfig = configHolder.reload()) {
        disconnect()
        create(config)
    }

    fun disconnect() {
        val client = redisClient ?: return

        // redisson waits for its own threads, so shutting down on one of them would deadlock
        if (Thread.currentThread() is FastThreadLocalThread) {
            thread { client.shutdown() }
        } else {
            client.shutdown()
        }

        redisClient = null
    }
}