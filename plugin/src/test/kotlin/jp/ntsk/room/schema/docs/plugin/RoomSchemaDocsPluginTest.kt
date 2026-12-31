package jp.ntsk.room.schema.docs.plugin

import org.gradle.testfixtures.ProjectBuilder
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue

class RoomSchemaDocsPluginTest {
    private lateinit var projectDir: File

    @BeforeTest
    fun setUp() {
        projectDir = createTempDirectory("room-schema-docs").toFile()
    }

    @AfterTest
    fun tearDown() {
        projectDir.deleteRecursively()
    }

    private fun putSchema(relativePath: String) {
        val target = File(projectDir, relativePath)
        target.parentFile.mkdirs()
        javaClass.classLoader.getResourceAsStream("schemas/single_entity.json")!!.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
    }

    private fun runTask(configure: RoomSchemaDocsExtension.() -> Unit = {}) {
        val project = ProjectBuilder.builder().withProjectDir(projectDir).build()
        project.pluginManager.apply(RoomSchemaDocsPlugin::class.java)
        project.extensions.getByType(RoomSchemaDocsExtension::class.java).configure()
        val task = project.tasks.getByName("generateRoomSchemaDocs")
        task.actions.forEach { it.execute(task) }
    }

    @Test
    fun `default directories are resolved against project directory`() {
        putSchema("schemas/com.example.AppDatabase/1.json")

        runTask()

        assertTrue(File(projectDir, "docs/com.example.AppDatabase/1.md").isFile)
    }

    @Test
    fun `relative directories are resolved against project directory`() {
        putSchema("db/schemas/com.example.AppDatabase/1.json")

        runTask {
            schemaDirectory("db/schemas")
            outputDirectory("db/docs")
        }

        assertTrue(File(projectDir, "db/docs/com.example.AppDatabase/1.md").isFile)
    }

    @Test
    fun `absolute directories are used as is`() {
        putSchema("schemas/com.example.AppDatabase/1.json")
        val outputDir = File(projectDir, "out")

        runTask {
            schemaDirectory(File(projectDir, "schemas").absolutePath)
            outputDirectory(outputDir.absolutePath)
        }

        assertTrue(File(outputDir, "com.example.AppDatabase/1.md").isFile)
    }

    @Test
    fun `only file extension is replaced in output path`() {
        putSchema("schemas/com.example.json.AppDatabase/1.json")

        runTask()

        assertTrue(File(projectDir, "docs/com.example.json.AppDatabase/1.md").isFile)
    }
}
