package jp.ntsk.room.schema.docs.plugin.writer

import jp.ntsk.room.schema.docs.plugin.entity.RoomSchema

class MermaidSyntaxSchemaWriter : SchemaWriter {
    override fun write(schema: RoomSchema): String {
        // Generate table definitions
        val tables = schema.database.entities.joinToString("\n\n") { entity ->
            val primaryKeys = entity.primaryKey.columnNames.toSet()
            val foreignKeyColumns = entity.foreignKeys.flatMap { it.columns }.toSet()

            val fields = entity.fields.joinToString("\n") { field ->
                val constraints = mutableListOf<String>()
                if (field.columnName in primaryKeys) constraints.add("PK")
                if (field.columnName in foreignKeyColumns) constraints.add("FK")
                "  ${field.columnName} ${field.affinity} ${constraints.joinToString(",")}".trimEnd()
            }
            "${entity.tableName} {\n$fields\n}"
        }

        // Generate relations
        val relations = schema.database.entities.flatMap { entity ->
            entity.foreignKeys.map { foreignKey ->
                val relationLabel =
                    foreignKey.columns.joinToString(", ") { column -> "FK($column)" }

                val uniqueColumnSets = entity.indices.filter { it.unique }.map { it.columnNames } +
                        listOf(entity.primaryKey.columnNames)
                val isUnique = uniqueColumnSets.any { columns ->
                    columns.isNotEmpty() && foreignKey.columns.containsAll(columns)
                }
                val isNullable = foreignKey.columns.any { column ->
                    val field = entity.fields.find { it.columnName == column }
                    field?.notNull == false
                }
                val parentCardinality = if (isNullable) ZERO_OR_ONE_PARENT else EXACTLY_ONE_PARENT
                val childCardinality = if (isUnique) ZERO_OR_ONE_CHILD else ZERO_OR_MORE_CHILDREN
                val relationSyntax = "$parentCardinality--$childCardinality"
                "${foreignKey.table} $relationSyntax ${entity.tableName} : \"$relationLabel\""
            }
        }.joinToString("\n")

        return buildString {
            append(CODE_SYNTAX_START)
            append("\n")
            append(ER_DIAGRAM)

            if (tables.isNotEmpty()) {
                append("\n")
                append(tables)
                append("\n")
            }
            if (relations.isNotEmpty()) {
                append("\n")
                append(relations)
                append("\n")
            }

            append(CODE_SYNTAX_END)
        }
    }

    companion object {
        private const val CODE_SYNTAX_START = "```mermaid"
        private const val CODE_SYNTAX_END = "```"
        private const val ER_DIAGRAM = "erDiagram"
        private const val EXACTLY_ONE_PARENT = "||"
        private const val ZERO_OR_ONE_PARENT = "|o"
        private const val ZERO_OR_ONE_CHILD = "o|"
        private const val ZERO_OR_MORE_CHILDREN = "o{"
    }
}