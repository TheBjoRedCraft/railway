package dev.thebjoredcraft.railway.database.table.column.time

import dev.thebjoredcraft.railway.database.DatabaseConnection
import dev.thebjoredcraft.railway.database.type.DatabaseType
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table
import java.time.OffsetDateTime

fun Table.offsetDateTime(name: String): Column<OffsetDateTime> =
    registerColumn(
        name,
        when (DatabaseConnection.type) {
            DatabaseType.POSTGRESQL -> PostgresOffsetDateTimeColumnType()
            DatabaseType.MARIADB -> MariaDbOffsetDateTimeColumnType()
        }
    )