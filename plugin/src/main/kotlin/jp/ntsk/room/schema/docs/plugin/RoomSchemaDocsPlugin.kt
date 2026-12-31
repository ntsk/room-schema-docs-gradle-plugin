package jp.ntsk.room.schema.docs.plugin

import jp.ntsk.room.schema.docs.plugin.serializer.SchemaSerializer
import jp.ntsk.room.schema.docs.plugin.writer.MermaidSyntaxSchemaWriter
import org.gradle.api.Plugin
import org.gradle.api.Project
import java.io.File

class RoomSchemaDocsPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val extension =
            project.extensions.create("roomSchemaDocs", RoomSchemaDocsExtension::class.java)
        val projectDir = project.projectDir

        project.tasks.register("generateRoomSchemaDocs") { task ->
            task.group = "documentation"
            task.description = "Generate Mermaid ER diagrams from Room schema JSON files."

            task.doLast {
                val schemaDir = projectDir.resolve(extension.resolveSchemaDir())
                val outputDir = projectDir.resolve(extension.resolveOutputDir())

                if (!schemaDir.exists()) {
                    throw IllegalArgumentException("Schema directory does not exist: ${schemaDir.absolutePath}")
                }

                if (!outputDir.exists()) {
                    outputDir.mkdirs()
                }

                val serializer = SchemaSerializer()
                val writer = MermaidSyntaxSchemaWriter()

                val jsonFiles = schemaDir.walkTopDown()
                    .filter { it.isFile && it.extension == "json" }
                    .toList()

                if (jsonFiles.isEmpty()) {
                    throw IllegalArgumentException("No schema files found in directory or subdirectories: ${schemaDir.absolutePath}")
                }

                jsonFiles
                    .forEach { file ->
                        task.logger.lifecycle(file.toPath().toString())

                        val relativePath = schemaDir.toPath().relativize(file.toPath()).toString()
                        val outputFile = File(outputDir, relativePath.replace(".json", ".md"))
                        outputFile.parentFile?.mkdirs()

                        val roomSchema = serializer.serialize(file)
                        val erDiagram = writer.write(roomSchema)

                        outputFile.writeText(erDiagram)
                        task.logger.lifecycle("Generated ER diagram: ${outputFile.absolutePath}")
                    }
            }
        }
    }
}

open class RoomSchemaDocsExtension {
    private var schemaDirectoryValue: String = "schemas"
    private var outputDirectoryValue: String = "docs"

    fun schemaDirectory(path: String) {
        schemaDirectoryValue = path
    }

    fun outputDirectory(path: String) {
        outputDirectoryValue = path
    }

    internal fun resolveSchemaDir(): String {
        return schemaDirectoryValue
    }

    internal fun resolveOutputDir(): String {
        return outputDirectoryValue
    }
}