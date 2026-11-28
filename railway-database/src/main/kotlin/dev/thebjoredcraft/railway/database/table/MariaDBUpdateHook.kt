package dev.thebjoredcraft.railway.database.table

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.vendors.MysqlDialect
import org.jetbrains.exposed.v1.core.vendors.currentDialect
import org.jetbrains.exposed.v1.r2dbc.transactions.TransactionManager

internal object MariaDBUpdateHook {
    fun modifyStatements(
        statements: List<String>,
        table: Table,
        updatedAt: Column<*>,
        tableName: String
    ): List<String> {
        if (currentDialect !is MysqlDialect) return statements

        val tr = TransactionManager.current()
        val tableIdentity = tr.identity(table)
        val updatedAtColumn = tr.identity(updatedAt)
        val triggerName = tr.db.identifierManager.cutIfNecessaryAndQuote(
            "${tableName.substringAfterLast('.')}_set_updated_at"
        )

        val dropTrigger = "DROP TRIGGER IF EXISTS $triggerName"

        val createTrigger = """
            CREATE TRIGGER $triggerName
            BEFORE UPDATE ON $tableIdentity
            FOR EACH ROW
            SET NEW.$updatedAtColumn = CURRENT_TIMESTAMP
        """.trimIndent()

        return buildList {
            addAll(statements)
            add(dropTrigger)
            add(createTrigger)
        }
    }
}