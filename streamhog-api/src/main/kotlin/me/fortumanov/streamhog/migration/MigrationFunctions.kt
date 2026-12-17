package me.fortumanov.streamhog.migration

import java.sql.Connection

/**
 * Functions for SQL migrations, registered in the database with `create alias`.
 * Static methods instead of H2 source aliases, because those need a JDK to compile.
 *
 * Aliases stay in the database: keep the names and signatures, a renamed method breaks old migrations.
 */
object MigrationFunctions {

    /**
     * Quoted name of the [constraintType] constraint, e.g. `UNIQUE` or `FOREIGN KEY`, of [table] that includes
     * [column]. H2 generates the names of constraints declared without one, so migrations that drop them look them up:
     *
     * ```
     * execute immediate 'alter table media_items drop constraint '
     *     || column_constraint('media_items', 'library_id', 'UNIQUE');
     * ```
     */
    @JvmStatic
    fun columnConstraint(connection: Connection, table: String, column: String, constraintType: String): String {
        val names = connection.prepareStatement(
            """
            select distinct tc.constraint_name
            from information_schema.table_constraints tc
                     join information_schema.key_column_usage kcu
                          on kcu.constraint_schema = tc.constraint_schema
                              and kcu.constraint_name = tc.constraint_name
            where tc.table_schema = current_schema
              and tc.table_name = ?
              and tc.constraint_type = ?
              and kcu.column_name = ?
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, table.uppercase())
            statement.setString(2, constraintType.uppercase())
            statement.setString(3, column.uppercase())
            statement.executeQuery().use { result ->
                generateSequence { if (result.next()) result.getString(1) else null }.toList()
            }
        }

        val name = names.singleOrNull() ?: error(
            "Expected one [$constraintType] constraint of [$table] including [$column], found $names"
        )
        return "\"${name.replace("\"", "\"\"")}\""
    }
}
