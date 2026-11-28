package dev.thebjoredcraft.railway.database.table.column.time

import org.jetbrains.exposed.v1.core.ColumnType
import java.sql.Date
import java.sql.Timestamp
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset

class MariaDbOffsetDateTimeColumnType : ColumnType<OffsetDateTime>() {
    override fun sqlType(): String = "TIMESTAMP"

    override fun valueFromDB(value: Any): OffsetDateTime? = when (value) {
        is OffsetDateTime -> value
        is Instant -> value.atOffset(ZoneOffset.UTC)
        is LocalDateTime -> value.atOffset(ZoneOffset.UTC)
        is Timestamp -> value.toInstant().atOffset(ZoneOffset.UTC)
        is Date -> value.toLocalDate().atStartOfDay().atOffset(ZoneOffset.UTC)
        is String -> runCatching {
            OffsetDateTime.parse(value)
        }.getOrElse {
            LocalDateTime.parse(value).atOffset(ZoneOffset.UTC)
        }

        else -> error("Unexpected value of type OffsetDateTime: $value of ${value::class.qualifiedName}")
    }

    override fun notNullValueToDB(value: OffsetDateTime): Any =
        Timestamp.from(value.toInstant())
}