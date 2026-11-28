package dev.thebjoredcraft.railway.database.table.column.time

import dev.thebjoredcraft.railway.database.DatabaseConnection
import dev.thebjoredcraft.railway.database.type.DatabaseType
import org.jetbrains.exposed.v1.core.ColumnType
import org.jetbrains.exposed.v1.core.ExpressionWithColumnType
import org.jetbrains.exposed.v1.core.QueryBuilder
import java.time.OffsetDateTime

class CurrentOffsetDateTime : ExpressionWithColumnType<OffsetDateTime>() {
    override fun toQueryBuilder(queryBuilder: QueryBuilder) {
        queryBuilder.append("CURRENT_TIMESTAMP")
    }

    override val columnType: ColumnType<OffsetDateTime> =
        if (DatabaseConnection.type == DatabaseType.POSTGRESQL) {
            PostgresOffsetDateTimeColumnType()
        } else {
            MariaDbOffsetDateTimeColumnType()
        }

    companion object {
        val WithUpdate = CurrentOffsetDateTime()
        val WithoutUpdate = CurrentOffsetDateTime()
    }
}