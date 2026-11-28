package dev.thebjoredcraft.railway.database.table.auditable

import dev.thebjoredcraft.railway.database.table.MariaDBUpdateHook
import dev.thebjoredcraft.railway.database.table.PostgreSQLUpdateHook
import dev.thebjoredcraft.railway.database.table.column.time.CurrentOffsetDateTime
import dev.thebjoredcraft.railway.database.table.column.time.offsetDateTime
import org.jetbrains.exposed.v1.core.dao.id.ULongIdTable
import org.jetbrains.exposed.v1.core.vendors.MysqlDialect
import org.jetbrains.exposed.v1.core.vendors.PostgreSQLDialect
import org.jetbrains.exposed.v1.core.vendors.currentDialect

open class AuditableULongIdTable(name: String) : ULongIdTable(name) {
    val createdAt = offsetDateTime("created_at")
        .defaultExpression(CurrentOffsetDateTime.WithoutUpdate)
    val updatedAt = offsetDateTime("updated_at")
        .defaultExpression(CurrentOffsetDateTime.WithUpdate)

    override fun createStatement(): List<String> {
        val statements = super.createStatement()

        return when (currentDialect) {
            is PostgreSQLDialect -> PostgreSQLUpdateHook.modifyStatements(
                statements, this, updatedAt, tableName
            )

            is MysqlDialect -> MariaDBUpdateHook.modifyStatements(
                statements, this, updatedAt, tableName
            )

            else -> statements
        }
    }
}
